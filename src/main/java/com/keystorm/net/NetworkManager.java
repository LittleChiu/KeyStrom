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

    // --- 服务器模式 ---
    public void startServer() {
        close(); // Close existing connections/server first
        new Thread(() -> {
            try {
                serverSocket = new ServerSocket(8888);
                updateStatus("正在等待对手 (端口 8888)...");
                socket = serverSocket.accept();
                updateStatus("对手已连接: " + socket.getInetAddress());
                // Once connected, we can close the server socket if we only want 1 client
                // But keeping it open is also fine, though we only handle one socket here.
                // Let's close it to prevent others from trying to connect if we only support
                // 1v1.
                serverSocket.close();
                setupStreams();
            } catch (Exception e) {
                if (!isRunning) {
                    updateStatus("服务器已停止");
                } else {
                    updateStatus("服务器错误: " + e.getMessage());
                    e.printStackTrace();
                }
            }
        }).start();
    }

    public void stopServer() {
        close();
    }

    // --- Client Mode ---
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

            // Start Listener
            listenThread = new Thread(this::listenLoop, "NetListener");
            listenThread.start();
        } catch (Exception e) {
            e.printStackTrace();
            updateStatus("Stream Setup Error");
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
                updateStatus("Connection Lost");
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
            out.reset(); // Crucial to prevent object caching
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public void close() {
        isRunning = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        isConnected = false;
        serverSocket = null;
        socket = null;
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
