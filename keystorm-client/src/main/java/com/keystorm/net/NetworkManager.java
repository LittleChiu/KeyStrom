package com.keystorm.net;

import com.keystorm.core.GameListener; // To update game state? Or separate NetworkListener?
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

public class NetworkManager {
    private static NetworkManager instance;
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;
    private boolean isConnected = false;

    // 线程控制
    private volatile boolean isRunning = false;
    private Thread listenThread;

    // 回调
    private Consumer<Packet> onPacketReceived;
    private Consumer<String> onStatusChanged;

    private NetworkManager() {
    }

    public static synchronized NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

    // 设置回调
    public void setCallbacks(Consumer<Packet> onPacketReceived, Consumer<String> onStatusChanged) {
        this.onPacketReceived = onPacketReceived;
        this.onStatusChanged = onStatusChanged;
    }

    private ServerSocket serverSocket; // Keep reference to close it

    // 中心服务器连接逻辑
    public void connectToServer(String ip, String userId) {
        new Thread(() -> {
            close(); // 确保先清理旧连接和流
            try {
                updateStatus("正在连接到中心服务器 " + ip + "...");
                socket = new Socket(ip, 8888);
                updateStatus("已连接到服务器");
                setupStreams();

                // 连接成功后立即发送登录包
                Packet loginPacket = new Packet();
                loginPacket.setType(Packet.Type.LOGIN);
                loginPacket.setUserId(userId);
                sendPacket(loginPacket);
            } catch (Exception e) {
                updateStatus("连接失败: " + e.getMessage());
            }
        }).start();
    }

    // 移除原有的 startServer 逻辑，改为统一连接模式
    public void startServer() {
        // 客户端不再作为服务器
        updateStatus("客户端模式下不可启动服务器");
    }

    public void stopServer() {
        close();
    }

    // 客户端连接模式相关方法
    public void connectToServer(String ip) {
        new Thread(() -> {
            try {
                updateStatus("正在连接到 " + ip + "...");
                socket = new Socket(ip, 8888);
                updateStatus("已连接到 " + ip);
                setupStreams();
            } catch (Exception e) {
                updateStatus("连接失败: " + e.getMessage());
            }
        }).start();
    }

    private void setupStreams() {
        try {
            out = new ObjectOutputStream(socket.getOutputStream());
            in = new ObjectInputStream(socket.getInputStream());
            isRunning = true;

            // 启动网络消息监听线程
            listenThread = new Thread(this::listenLoop, "NetListener");
            listenThread.start();
        } catch (Exception e) {
            e.printStackTrace();
            updateStatus("网络流初始化失败");
        }
    }

    private void listenLoop() {
        while (isRunning && !socket.isClosed()) {
            try {
                Object obj = in.readObject();
                if (obj instanceof Packet) {
                    if (onPacketReceived != null) {
                        onPacketReceived.accept((Packet) obj);
                    }
                }
            } catch (Exception e) {
                updateStatus("连接已断开");
                close();
                break;
            }
        }
    }

    public synchronized void sendPacket(Packet packet) {
        if (!isRunning || out == null)
            return;
        try {
            out.writeObject(packet);
            out.flush();
            out.reset(); // 清除对象缓存，确保每次发送都是最新数据包内容
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void close() {
        isRunning = false;
        try {
            if (out != null) {
                out.close();
                out = null;
            }
            if (in != null) {
                in.close();
                in = null;
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
                socket = null;
            }
        } catch (Exception e) {
            // 忽略关闭时的异常
        }
        isConnected = false;
    }

    private void updateStatus(String msg) {
        if (onStatusChanged != null) {
            onStatusChanged.accept(msg);
        }
    }

    public boolean isConnected() {
        return isRunning && socket != null && !socket.isClosed();
    }

    public boolean isServerRunning() {
        return serverSocket != null && !serverSocket.isClosed();
    }
}
