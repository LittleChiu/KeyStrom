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
        READY // 玩家准备就绪
    }

    private Type type;
    private String userId;
    private int status; // 0=Online, 1=Ready, 2=Playing, 3=Ended
    private long score;
    private int attackFlag; // 1 = Sending attack
    private String opponentStats; // 新增：对手战绩统计文本 (e.g. "10战 / 5胜")

    private List<WordDTO> words;
    private int wallHealth;

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class WordDTO implements Serializable {
        public String text;
        public double x;
        public double y;
    }
}
