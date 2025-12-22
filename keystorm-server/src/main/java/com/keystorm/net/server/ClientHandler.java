package com.keystorm.net.server;

import com.keystorm.net.Packet;
import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.Socket;
import lombok.Getter;
import lombok.Setter;

/**
 * 处理单个客户端连接的处理器
 */
public class ClientHandler implements Runnable {
    private final Socket socket;
    private final KeyStormServer server;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    @Getter
    private String userId;
    @Setter
    private ClientHandler opponent;
    @Getter
    private boolean isReady;
    @Setter
    private GameSession gameSession;
    @Getter
    private long score;

    public ClientHandler(Socket socket, KeyStormServer server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush(); // Ensure header is sent immediately to prevent deadlock
            in = new ObjectInputStream(socket.getInputStream());

            while (true) {
                Object obj = in.readObject();
                if (obj instanceof Packet) {
                    handlePacket((Packet) obj);
                }
            }
        } catch (Exception e) {
            System.err.println("客户端通讯中断: " + e.getMessage());
        } finally {
            close();
        }
    }

    private void handlePacket(Packet p) {
        if (p.getType() == null)
            return;

        switch (p.getType()) {
            case LOGIN:
                if (com.keystorm.db.UserDao.validateUser(p.getUserId(), p.getPassword())) {
                    this.userId = p.getUserId();
                    Packet res = new Packet();
                    res.setType(Packet.Type.LOGIN);
                    res.setUserId(userId);
                    res.setStatus(0); // 0 = Success
                    // 还可以附带个人战绩
                    String stats = com.keystorm.db.ScoreDao.getUserStats(userId);
                    res.setOpponentStats(stats); // 借用字段回传，或使用专用字段
                    send(res);
                    System.out.println("玩家 " + userId + " 登录成功");
                } else {
                    Packet res = new Packet();
                    res.setType(Packet.Type.LOGIN);
                    res.setStatus(1); // 1 = Fail
                    send(res);
                    System.out.println("玩家 " + p.getUserId() + " 登录失败");
                }
                break;
            case REGISTER:
                if (com.keystorm.db.UserDao.registerUser(p.getUserId(), p.getPassword(),
                        socket.getInetAddress().getHostAddress())) {
                    Packet res = new Packet();
                    res.setType(Packet.Type.REGISTER);
                    res.setStatus(0); // Success
                    send(res);
                    System.out.println("新用户注册: " + p.getUserId());
                } else {
                    Packet res = new Packet();
                    res.setType(Packet.Type.REGISTER);
                    res.setStatus(1); // Fail (exists)
                    send(res);
                }
                break;
            case MATCH_REQUEST:
                server.requestMatch(this);
                break;
            case MATCH_CANCEL:
                server.cancelMatch(this);
                break;
            case CREATE_ROOM:
                server.createRoom(this);
                break;
            case JOIN_ROOM:
                server.joinRoom(this, p.getRoomId());
                break;
            case SURRENDER:
                if (gameSession != null) {
                    gameSession.handleSurrender(this);
                }
                break;
            case GAME_DATA:
                // Cache the latest score for final results
                this.score = p.getScore();

                // 转发玩家实时操作数据给对手
                if (opponent != null) {
                    opponent.send(p);
                }
                // 若状态为已结束(3)，通知 Session 处理（判定胜负并存档）
                if (p.getStatus() == 3 && gameSession != null) {
                    // status 3 意味着该玩家判定自己死亡/结束
                    gameSession.handleGameOver(this, false);
                } else if (gameSession != null) {
                    // [新增] 实时分数更新，用于处理进攻机制
                    gameSession.onPlayerScoreUpdate(this, this.score);
                }
                break;
            case LEADERBOARD_REQ:
                System.out.println("玩家 " + userId + " 请求排行榜");
                String topScores = com.keystorm.db.ScoreDao.getGlobalLeaderboard();
                Packet resL = new Packet();
                resL.setType(Packet.Type.LEADERBOARD_RES);
                resL.setUserId(topScores);
                send(resL);
                break;
            case HISTORY_REQ:
                System.out.println("玩家 " + userId + " 请求个人历史战绩");
                java.util.List<String> historyList = com.keystorm.db.ScoreDao.getHistory(userId);
                String historyText = String.join("\n", historyList);
                Packet resH = new Packet();
                resH.setType(Packet.Type.HISTORY_RES);
                resH.setUserId(historyText); // 借用 userId 传递历史记录文本
                send(resH);
                break;
            case READY:
                this.isReady = true;
                // 转发给对手以便更新 UI 状态
                if (opponent != null) {
                    opponent.send(p);
                }
                // 检查是否双方都准备好
                if (gameSession != null) {
                    gameSession.checkStart();
                }
                break;
            default:
                break;
        }

    }

    public synchronized void send(Packet p) {
        try {
            if (out != null && !socket.isClosed()) {
                out.writeObject(p);
                out.flush();
                out.reset();
            }
        } catch (java.net.SocketException e) {
            // 正常断开连接，无需打印堆栈
            System.out.println("玩家 " + userId + " 连接已关闭，停止发送。");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void close() {
        server.removeClient(this);
        if (gameSession != null) {
            gameSession.handleDisconnect(this);
        }
        try {
            if (socket != null && !socket.isClosed())
                socket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
