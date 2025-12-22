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
    private volatile boolean active = true;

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
        // [Modified] 难度控制: 只要有一方分数低于1000，就减少生成数量，避免开局太难
        long maxScore = Math.max(p1.getScore(), p2.getScore());
        int count;
        if (maxScore < 1000) {
            count = 1;
        } else {
            count = 1 + (int) (Math.random() * 3); // 1-3 个词
        }

        Packet p = new Packet();
        p.setType(Packet.Type.WORD_SPAWN);
        List<Packet.WordDTO> wordList = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            // 尝试多次生成，直到不重叠
            for (int attempt = 0; attempt < 10; attempt++) {
                WordEntity word = wordGenerator.generateWord();
                if (word == null)
                    break;

                // 检查与本批次已生成单词的重叠
                boolean overlap = false;
                int w1 = word.getText().length() * 24; // 估算宽度

                for (Packet.WordDTO existing : wordList) {
                    int w2 = existing.getText().length() * 24;
                    // 检查水平重叠 (服务端统一 Y，所以只检查 X)
                    // PADDING 50
                    if (word.getX() < existing.getX() + w2 + 50 && word.getX() + w1 + 50 > existing.getX()) {
                        overlap = true;
                        break;
                    }
                }

                if (!overlap) {
                    wordList.add(new Packet.WordDTO(word.getText(), word.getX(), word.getY()));
                    break; // 成功添加，跳出重试循环，进入下一个单词
                }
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

    public synchronized void handleGameOver(ClientHandler loser, boolean isSurrender) {
        if (!active)
            return;
        stop();

        ClientHandler winner = (loser == p1) ? p2 : p1;

        // 1. 持久化战绩
        com.keystorm.db.ScoreDao.addScore(loser.getUserId(), loser.getScore(), winner.getUserId(), winner.getScore(),
                "失败");
        com.keystorm.db.ScoreDao.addScore(winner.getUserId(), winner.getScore(), loser.getUserId(), loser.getScore(),
                "胜利");

        // 2. 通知双方
        Packet pLose = new Packet();
        // 如果是投降，用 SURRENDER；如果是战败(血量耗尽)，用 GAME_DATA(Status=3)
        if (isSurrender) {
            pLose.setType(Packet.Type.SURRENDER);
            pLose.setUserId(loser.getUserId());
            loser.send(pLose);

            Packet pWin = new Packet();
            pWin.setType(Packet.Type.SURRENDER);
            pWin.setUserId(loser.getUserId());
            winner.send(pWin);
        } else {
            // 正常结束 (血量耗尽)
            Packet pNotify = new Packet();
            pNotify.setType(Packet.Type.GAME_DATA);
            pNotify.setUserId(loser.getUserId());
            pNotify.setStatus(3); // 状态3=Ended
            winner.send(pNotify);

            // 也可以发给 loser 确认为 3
            loser.send(pNotify);
        }
    }

    public synchronized void handleDisconnect(ClientHandler disconnected) {
        if (!active)
            return;
        stop();

        ClientHandler winner = (disconnected == p1) ? p2 : p1;
        // 视为逃跑/投降
        com.keystorm.db.ScoreDao.addScore(disconnected.getUserId(), disconnected.getScore(), winner.getUserId(),
                winner.getScore(), "逃跑");
        com.keystorm.db.ScoreDao.addScore(winner.getUserId(), winner.getScore(), disconnected.getUserId(),
                disconnected.getScore(), "胜利");

        Packet pWin = new Packet();
        pWin.setType(Packet.Type.SURRENDER);
        // Special marker or text to indicate disconnect?
        // For now reused SURRENDER packet, client will show "Opponent Surrendered"
        // Or we can set opponentStatus to disconnected if we add that.
        // Let's just send SURRENDER to winner so they win.
        pWin.setUserId(disconnected.getUserId());
        winner.send(pWin);
    }

    private long p1AttackLevel = 0;
    private long p2AttackLevel = 0;

    public synchronized void onPlayerScoreUpdate(ClientHandler player, long score) {
        if (!active)
            return;

        long currentLevel = score / 100;
        long lastLevel;
        ClientHandler opponent;

        if (player == p1) {
            lastLevel = p1AttackLevel;
            opponent = p2;
        } else {
            lastLevel = p2AttackLevel;
            opponent = p1;
        }

        if (currentLevel > lastLevel) {
            long attacks = currentLevel - lastLevel;
            // 更新等级
            if (player == p1)
                p1AttackLevel = currentLevel;
            else
                p2AttackLevel = currentLevel;

            // 发动进攻：生成攻击单词发给对手
            spawnAttack(player, opponent, (int) attacks);
        }
    }

    private void spawnAttack(ClientHandler attacker, ClientHandler target, int count) {
        // 1. 生成攻击包给目标
        Packet pTarget = new Packet();
        pTarget.setType(Packet.Type.WORD_SPAWN);
        pTarget.setAttackFlag(1); // 标记为进攻
        List<Packet.WordDTO> wordList = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            WordEntity word = wordGenerator.generateWord();
            if (word != null) {
                wordList.add(new Packet.WordDTO(word.getText(), word.getX(), word.getY()));
            }
        }

        if (!wordList.isEmpty()) {
            pTarget.setWords(wordList);
            target.send(pTarget);

            // 2. 通知发起者
            Packet pAttacker = new Packet();
            pAttacker.setType(Packet.Type.ATTACK_EVENT);
            pAttacker.setAttackFlag(1);
            pAttacker.setStatus(wordList.size()); // 借用status传递攻击数量
            attacker.send(pAttacker);
        }
    }

    public void stop() {
        active = false;
        if (spawnTimer != null) {
            spawnTimer.cancel();
        }
    }
}
