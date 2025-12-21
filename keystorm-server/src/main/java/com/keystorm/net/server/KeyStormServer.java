package com.keystorm.net.server;

import com.keystorm.net.Packet;
import com.keystorm.db.strategy.MySQLStrategy;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * KeyStorm 中心服务器
 * 负责管理在线玩家、对战匹配和排行榜转发
 */
public class KeyStormServer {
    private static final int PORT = 8888;
    private final List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private final List<ClientHandler> matchmakingQueue = Collections.synchronizedList(new ArrayList<>());
    private final List<GameSession> activeSessions = new CopyOnWriteArrayList<>();

    public void start() {
        com.keystorm.db.DatabaseManager.setStrategy(new MySQLStrategy());
        com.keystorm.db.DatabaseManager.initDatabase(); // 初始化服务端数据库
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            System.out.println("KeyStorm Server 已启动，监听端口: " + PORT);
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("新玩家连接: " + socket.getInetAddress());
                ClientHandler handler = new ClientHandler(socket, this);
                clients.add(handler);
                new Thread(handler).start();
            }
        } catch (IOException e) {
            System.err.println("服务器运行异常: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void broadcast(Packet packet) {
        for (ClientHandler client : clients) {
            client.send(packet);
        }
    }

    public void removeClient(ClientHandler handler) {
        clients.remove(handler);
        matchmakingQueue.remove(handler);
        System.out.println("玩家断开连接，当前在线人数: " + clients.size());
    }

    public synchronized void requestMatch(ClientHandler handler) {
        if (!matchmakingQueue.contains(handler)) {
            matchmakingQueue.add(handler);
            System.out.println("玩家 " + handler.getUserId() + " 加入匹配队列");
            tryMatch();
        }
    }

    public synchronized void cancelMatch(ClientHandler handler) {
        if (matchmakingQueue.contains(handler)) {
            matchmakingQueue.remove(handler);
            System.out.println("玩家 " + handler.getUserId() + " 取消了匹配");
        }
    }

    private void tryMatch() {
        synchronized (matchmakingQueue) {
            while (matchmakingQueue.size() >= 2) {
                ClientHandler p1 = matchmakingQueue.remove(0);
                ClientHandler p2 = matchmakingQueue.remove(0);

                System.out.println("成功匹配: " + p1.getUserId() + " vs " + p2.getUserId());

                // 通知双方匹配成功
                p1.setOpponent(p2);
                p2.setOpponent(p1);

                Packet res1 = new Packet();
                res1.setType(Packet.Type.MATCH_FOUND);
                res1.setUserId(p2.getUserId()); // 发送对手昵称
                p1.send(res1);

                Packet res2 = new Packet();
                res2.setType(Packet.Type.MATCH_FOUND);
                res2.setUserId(p1.getUserId());
                p2.send(res2);

                // 启动新的对战会话
                GameSession session = new GameSession(p1, p2);
                p1.setGameSession(session);
                p2.setGameSession(session);
                activeSessions.add(session);
                // 移除 session.start()，改为等待 Ready 触发
                // session.start();
            }
        }
    }

    public static void main(String[] args) {
        new KeyStormServer().start();
    }
}
