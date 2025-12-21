package com.keystorm.net.server;

import com.keystorm.net.Packet;
import com.keystorm.core.WordGenerator;
import com.keystorm.core.model.WordEntity;
import java.util.ArrayList;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * 管理一场双方对战的会话
 * 负责同步生成单词并下发
 */
public class GameSession {
    private final ClientHandler p1;
    private final ClientHandler p2;
    private final WordGenerator wordGenerator;
    private Timer spawnTimer;
    private boolean active = true;

    public GameSession(ClientHandler p1, ClientHandler p2) {
        this.p1 = p1;
        this.p2 = p2;
        this.wordGenerator = new WordGenerator(); // 服务端单词生成器

        // [新增] 在会话建立时，立即交换双方战绩信息，以便在准备阶段显示
        sendInitialStats(p1, p2);
        sendInitialStats(p2, p1);
    }

    private void sendInitialStats(ClientHandler target, ClientHandler opponent) {
        String stats = com.keystorm.db.ScoreDao.getUserStats(opponent.getUserId());
        Packet p = new Packet();
        p.setType(Packet.Type.GAME_DATA);
        p.setUserId(opponent.getUserId());
        p.setStatus(0); // 刚进来还是0状态
        p.setOpponentStats(stats);
        target.send(p);
    }

    public void checkStart() {
        if (p1.isReady() && p2.isReady()) {
            start();
        }
    }

    private void start() {
        // [核心修复] 发送强制开场包，确保双方 UI 同步跳转
        Packet startP = new Packet();
        startP.setType(Packet.Type.MATCH_START);
        p1.send(startP);
        p2.send(startP);

        spawnTimer = new Timer(true);
        spawnTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (!active) {
                    cancel();
                    return;
                }
                spawnWords();
            }
        }, 2000, 2000); // 2秒后开始，每2秒生成一次
    }

    private void spawnWords() {
        int count = 1 + (int) (Math.random() * 3); // 1-3 个词

        Packet p = new Packet();
        p.setType(Packet.Type.WORD_SPAWN);
        List<Packet.WordDTO> wordList = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            WordEntity word = wordGenerator.generateWord();
            if (word != null) {
                wordList.add(new Packet.WordDTO(word.getText(), word.getX(), word.getY()));
            }
        }

        if (wordList.isEmpty())
            return;

        p.setWords(wordList);

        p1.send(p);
        p2.send(p);
    }

    public void handleSurrender(ClientHandler loser) {
        handleGameOver(loser, true);
    }

    public void handleGameOver(ClientHandler loser, boolean sHandler) {
        if (!active)
            return;
        stop();

        ClientHandler winner = (loser == p1) ? p2 : p1;

        // 1. 持久化战绩
        // 假设分数已经通过最后一次 GAME_DATA 同步到 Server 对象中（或者 ClientHandler 暂存了）
        // 这里简化：投降者记0分或当前分? 服务端其实很难精确知道最后一刻分数，除非 ClientHandler 缓存了
        // 暂时只记录结果，分数存0或-1表示
        com.keystorm.db.ScoreDao.addScore(loser.getUserId(), 0, winner.getUserId(), "失败");
        com.keystorm.db.ScoreDao.addScore(winner.getUserId(), 100, loser.getUserId(), "胜利");

        // 2. 通知双方
        Packet pLose = new Packet();
        pLose.setType(Packet.Type.SURRENDER);
        pLose.setUserId(loser.getUserId());
        loser.send(pLose);

        Packet pWin = new Packet();
        pWin.setType(Packet.Type.SURRENDER);
        pWin.setUserId(loser.getUserId());
        winner.send(pWin);
    }

    public void stop() {
        active = false;
        if (spawnTimer != null) {
            spawnTimer.cancel();
        }
    }
}
