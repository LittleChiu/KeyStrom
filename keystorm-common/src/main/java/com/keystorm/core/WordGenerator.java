package com.keystorm.core;

import com.keystorm.core.model.WordEntity;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

public class WordGenerator {
    private List<String> dictionary;
    private Random random;

    public WordGenerator() {
        this.dictionary = new ArrayList<>();
        this.random = new Random();
        loadDictionary();
    }

    private void loadDictionary() {
        try (InputStream is = getClass().getResourceAsStream("/words.txt");
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(is, java.nio.charset.StandardCharsets.UTF_8))) {
            if (is == null) {
                System.err.println("Dictionary file not found!");
                // Fallback
                dictionary.add("default");
                dictionary.add("game");
                return;
            }
            dictionary = reader.lines()
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());
        } catch (Exception e) {
            e.printStackTrace();
            dictionary.add("error");
        }
    }

    public WordEntity generateWord() {
        if (dictionary.isEmpty())
            return null;

        String text = dictionary.get(random.nextInt(dictionary.size()));

        // Random X position within screen bounds (leaving padding)
        int padding = 50;
        int maxX = GameConfig.SCREEN_WIDTH - 150; // Approximating word width
        double x = padding + random.nextInt(maxX - padding);

        double speed = GameConfig.calculateBaseSpeed();

        return new WordEntity(text, x, GameConfig.SPAWN_Y, speed);
    }
}
