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
    private final java.util.Map<String, ClientHandler> rooms = new java.util.concurrent.ConcurrentHashMap<>();

    public synchronized void createRoom(ClientHandler host) {
        // 若已经在匹配队列或已有房间，先清理
        matchmakingQueue.remove(host);

        String roomId = generateRoomId();
        while (rooms.containsKey(roomId)) {
            roomId = generateRoomId();
        }
        rooms.put(roomId, host);

        System.out.println("玩家 " + host.getUserId() + " 创建了房间: " + roomId);

        Packet p = new Packet();
        p.setType(Packet.Type.ROOM_CREATED);
        p.setRoomId(roomId);
        host.send(p);
    }

    public synchronized void joinRoom(ClientHandler guest, String roomId) {
        ClientHandler host = rooms.get(roomId);
        if (host == null) {
            Packet p = new Packet();
            p.setType(Packet.Type.JOIN_FAILED);
            p.setRoomId("房间不存在");
            guest.send(p);
            return;
        }

        if (host == guest) {
            Packet p = new Packet();
            p.setType(Packet.Type.JOIN_FAILED);
            p.setRoomId("不能加入自己创建的房间");
            guest.send(p);
            return;
        }

        rooms.remove(roomId); // 匹配成功，移除房间
        System.out.println("玩家 " + guest.getUserId() + " 加入了房间 " + roomId + ", 对手: " + host.getUserId());

        // 匹配逻辑复用 tryMatch 里的部分逻辑，抽出 startSession 方法
        startSession(host, guest);
    }

    private void startSession(ClientHandler p1, ClientHandler p2) {
        p1.setOpponent(p2);
        p2.setOpponent(p1);

        Packet res1 = new Packet();
        res1.setType(Packet.Type.MATCH_FOUND);
        res1.setUserId(p2.getUserId());
        p1.send(res1);

        Packet res2 = new Packet();
        res2.setType(Packet.Type.MATCH_FOUND);
        res2.setUserId(p1.getUserId());
        p2.send(res2);

        GameSession session = new GameSession(p1, p2);
        p1.setGameSession(session);
        p2.setGameSession(session);
        activeSessions.add(session);
    }

    private String generateRoomId() {
        // 生成4位大写字母 数字 ID
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder sb = new StringBuilder();
        java.util.Random rnd = new java.util.Random();
        for (int i = 0; i < 4; i++) {
            sb.append(chars.charAt(rnd.nextInt(chars.length())));
        }
        return sb.toString();
    }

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

        // 检查并销毁玩家创建的房间
        String roomIdToRemove = null;
        for (java.util.Map.Entry<String, ClientHandler> entry : rooms.entrySet()) {
            if (entry.getValue() == handler) {
                roomIdToRemove = entry.getKey();
                break;
            }
        }
        if (roomIdToRemove != null) {
            rooms.remove(roomIdToRemove);
            System.out.println("玩家 " + handler.getUserId() + " 销毁了房间 " + roomIdToRemove);
        }
    }

    private void tryMatch() {
        synchronized (matchmakingQueue) {
            while (matchmakingQueue.size() >= 2) {
                ClientHandler p1 = matchmakingQueue.remove(0);
                ClientHandler p2 = matchmakingQueue.remove(0);

                System.out.println("成功匹配: " + p1.getUserId() + " vs " + p2.getUserId());
                startSession(p1, p2);
            }
        }
    }

    public static void main(String[] args) {
        new KeyStormServer().start();
    }
}
