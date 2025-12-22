package com.keystorm.net;

import java.io.Serializable;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class Packet implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Type {
        REGISTER, // 注册
        LOGIN, // 登录/连接
        MATCH_REQUEST, // 请求匹配
        MATCH_FOUND, // 匹配成功
        GAME_DATA, // 游戏过程中实时数据
        LEADERBOARD_REQ, // 请求排行榜
        LEADERBOARD_RES, // 返回排行榜
        WORD_SPAWN, // 服务端下发新单词
        HISTORY_REQ, // 请求个人战绩历史
        HISTORY_RES, // 返回个人战绩历史
        MATCH_START, // 强制匹配双方同时进入游戏
        MATCH_CANCEL, // 取消匹配
        SURRENDER, // 投降
        READY, // 玩家准备就绪
        ATTACK_EVENT, // 进攻事件通知
        CREATE_ROOM, // 创建房间
        JOIN_ROOM, // 加入房间
        ROOM_CREATED, // 房间创建成功
        JOIN_FAILED // 加入房间失败
    }

    private Type type;
    private String userId;
    private String password; // 新增：用于登录/注册的密码
    private int status; // 0=Online, 1=Ready, 2=Playing, 3=Ended
    private long score;
    private int attackFlag; // 1 = Sending attack
    private String opponentStats; // 新增：对手战绩统计文本 (e.g. "10战 / 5胜")
    private String roomId; // 新增：房间号 4位

    private List<WordDTO> words;
    private int wallHealth;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WordDTO implements Serializable {
        private String text;
        private double x;
        private double y;
    }
}
