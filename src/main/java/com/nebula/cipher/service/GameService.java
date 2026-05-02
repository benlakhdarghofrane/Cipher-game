package com.nebula.cipher.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nebula.cipher.dao.PlayerDAO;
import com.nebula.cipher.dao.SavedGameDAO;
import com.nebula.cipher.model.Player;
import com.nebula.cipher.model.SavedGame;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class GameService {

    public static final List<String> SYMBOLS =
        List.of("MOON", "STAR", "PLANET", "COMET", "GALAXY", "UFO");

    public static final Map<String, String> SYMBOL_EMOJI = Map.of(
        "MOON",   "MOON",
        "STAR",   "STAR",
        "PLANET", "PLANET",
        "COMET",  "COMET",
        "GALAXY", "GALAXY",
        "UFO",    "UFO"
    );

    public static final Map<String, String> SYMBOL_NAME = Map.of(
        "MOON",   "Luna",
        "STAR",   "Stella",
        "PLANET", "Orbis",
        "COMET",  "Cometa",
        "GALAXY", "Galaxia",
        "UFO",    "Nexus"
    );

    // [taille code, nb symboles dispo, max tentatives]
    public static final Map<Integer, int[]> LEVEL_CONFIG = Map.of(
        1, new int[]{4, 4, 10},
        2, new int[]{4, 5, 8},
        3, new int[]{5, 6, 7}
    );

    public static final Map<Integer, String> LEVEL_NAMES = Map.of(
        1, "Recrue Spatiale",
        2, "Explorateur Galactique",
        3, "Commandant Nebula"
    );

    @Autowired
    private SavedGameDAO savedGameDAO;

    @Autowired
    private PlayerDAO playerDAO;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public String generateSecretCode(int level) {
        int[] cfg = LEVEL_CONFIG.get(level);
        int size      = cfg[0];
        int available = cfg[1];
        List<String> pool = SYMBOLS.subList(0, available);
        Random rng = new Random();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < size; i++) {
            if (i > 0) sb.append(",");
            sb.append(pool.get(rng.nextInt(pool.size())));
        }
        return sb.toString();
    }

    @Transactional
    public SavedGame newGame(Player player, int level) {
        savedGameDAO.findActiveByPlayer(player).ifPresent(g -> {
            g.setStatus("ABANDONED");
            savedGameDAO.save(g);
        });
        int[] cfg = LEVEL_CONFIG.get(level);
        String secret = generateSecretCode(level);
        SavedGame game = new SavedGame(player, level, secret, cfg[2]);
        return savedGameDAO.save(game);
    }

    public Map<String, Object> analyzeAttempt(List<String> secret, List<String> attempt) {
        int size = secret.size();
        int correctPos = 0, wrongPos = 0;
        boolean[] secretUsed  = new boolean[size];
        boolean[] attemptUsed = new boolean[size];

        for (int i = 0; i < size; i++) {
            if (i < attempt.size() && secret.get(i).equals(attempt.get(i))) {
                correctPos++;
                secretUsed[i] = attemptUsed[i] = true;
            }
        }
        for (int i = 0; i < size && i < attempt.size(); i++) {
            if (!attemptUsed[i]) {
                for (int j = 0; j < size; j++) {
                    if (!secretUsed[j] && attempt.get(i).equals(secret.get(j))) {
                        wrongPos++;
                        secretUsed[j] = true;
                        break;
                    }
                }
            }
        }

        Map<String, Object> fb = new HashMap<>();
        fb.put("correctPosition", correctPos);
        fb.put("wrongPosition",   wrongPos);
        fb.put("isWin", correctPos == size);
        return fb;
    }

    @Transactional
    public Map<String, Object> playAttempt(Long gameId, List<String> attemptKeys, Player player) {
        SavedGame game = savedGameDAO.findById(gameId)
            .orElseThrow(() -> new RuntimeException("Partie introuvable"));

        Map<String, Object> result = new HashMap<>();

        if (!"IN_PROGRESS".equals(game.getStatus())) {
            result.put("error", "La partie est déjà terminée.");
            return result;
        }

        List<String> secretKeys = Arrays.asList(game.getSecretCode().split(","));
        Map<String, Object> feedback = analyzeAttempt(secretKeys, attemptKeys);
        boolean isWin = (boolean) feedback.get("isWin");

        try {
            List<Map<String, Object>> history = objectMapper.readValue(
                game.getAttemptsHistory(),
                new TypeReference<List<Map<String, Object>>>() {});
            Map<String, Object> entry = new HashMap<>();
            entry.put("attempt",         attemptKeys);
            entry.put("attemptEmojis",   keysToEmojis(attemptKeys));
            entry.put("correctPosition", feedback.get("correctPosition"));
            entry.put("wrongPosition",   feedback.get("wrongPosition"));
            entry.put("attemptNumber",   game.getAttemptsUsed() + 1);
            history.add(entry);
            game.setAttemptsHistory(objectMapper.writeValueAsString(history));
        } catch (Exception ignored) {
            game.setAttemptsHistory("[]");
        }

        game.setAttemptsUsed(game.getAttemptsUsed() + 1);

        if (isWin) {
            game.setStatus("WON");
            int score = calculateScore(game.getLevel(), game.getAttemptsUsed(), game.getMaxAttempts());
            game.setCurrentScore(score);
            player.setTotalScore(player.getTotalScore() + score);
            player.setGamesWon(player.getGamesWon() + 1);
            player.setGamesPlayed(player.getGamesPlayed() + 1);
            if (game.getLevel() == player.getMaxLevelUnlocked() && player.getMaxLevelUnlocked() < 3) {
                player.setMaxLevelUnlocked(player.getMaxLevelUnlocked() + 1);
            }
            playerDAO.save(player);
            result.put("won",   true);
            result.put("score", score);
        } else if (game.getAttemptsUsed() >= game.getMaxAttempts()) {
            game.setStatus("LOST");
            player.setGamesPlayed(player.getGamesPlayed() + 1);
            playerDAO.save(player);
            result.put("lost", true);
            result.put("secretEmojis", keysToEmojis(secretKeys));
        }

        game.setSavedAt(LocalDateTime.now());
        savedGameDAO.save(game);

        result.put("feedback",     feedback);
        result.put("attemptsUsed", game.getAttemptsUsed());
        result.put("attemptsLeft", game.getMaxAttempts() - game.getAttemptsUsed());
        result.put("status",       game.getStatus());
        return result;
    }

    public int calculateScore(int level, int attemptsUsed, int maxAttempts) {
        int base  = level * 1000;
        int bonus = (maxAttempts - attemptsUsed) * 150;
        return Math.max(base + bonus, level * 200);
    }

    @Transactional
    public void saveGame(Long gameId) {
        savedGameDAO.findById(gameId).ifPresent(g -> {
            g.setSavedAt(LocalDateTime.now());
            savedGameDAO.save(g);
        });
    }

    public Optional<SavedGame> getActiveGame(Player player) {
        return savedGameDAO.findActiveByPlayer(player);
    }

    public List<Map<String, Object>> getAttemptsHistory(SavedGame game) {
        try {
            return objectMapper.readValue(
                game.getAttemptsHistory(),
                new TypeReference<List<Map<String, Object>>>() {});
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    public List<String> getAvailableSymbolKeys(int level) {
        int available = LEVEL_CONFIG.get(level)[1];
        return SYMBOLS.subList(0, available);
    }

    public List<String> keysToEmojis(List<String> keys) {
        List<String> result = new ArrayList<>();
        for (String k : keys) {
            result.add(SYMBOL_EMOJI.getOrDefault(k, k));
        }
        return result;
    }

    public List<String> secretToKeys(String secretCode) {
        return Arrays.asList(secretCode.split(","));
    }
}
