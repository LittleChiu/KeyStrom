package com.keystorm.util;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.util.Enumeration;

public class NetworkUtils {

    public static String getLocalIPAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                if (iface.isLoopback() || !iface.isUp())
                    continue;

                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    if (addr.isSiteLocalAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
            return InetAddress.getLocalHost().getHostAddress();
        } catch (Exception e) {
            return "127.0.0.1";
        }
    }

    public static String generateUserIdFromIP(String ip) {
        // 基于本地 IP 生成简单的标识 ID
        try {
            String[] parts = ip.split("\\.");
            if (parts.length == 4) {
                int lastPart = Integer.parseInt(parts[3]);
                return String.format("%03d", lastPart);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return "000";
    }

    public static String generateRandomUserId() {
        java.util.Random random = new java.util.Random();
        int id = random.nextInt(9000) + 1000; // 生成 1000-9999 之间的随机数字作为临时 ID
        return String.valueOf(id);
    }
}
