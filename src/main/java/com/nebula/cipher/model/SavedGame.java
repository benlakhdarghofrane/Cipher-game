package com.nebula.cipher.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "saved_games")
public class SavedGame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false)
    private int level;

    @Column(nullable = false, length = 60)
    private String secretCode;

    @Column(nullable = false)
    private int attemptsUsed = 0;

    @Column(nullable = false)
    private int maxAttempts;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String attemptsHistory = "[]";

    @Column(nullable = false)
    private int currentScore = 0;

    // IN_PROGRESS | WON | LOST | ABANDONED
    @Column(nullable = false, length = 20)
    private String status = "IN_PROGRESS";

    @Column(nullable = false)
    private LocalDateTime savedAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // ---- Constructeurs ----
    public SavedGame() {}

    public SavedGame(Player player, int level, String secretCode, int maxAttempts) {
        this.player = player;
        this.level = level;
        this.secretCode = secretCode;
        this.maxAttempts = maxAttempts;
        this.status = "IN_PROGRESS";
        this.createdAt = LocalDateTime.now();
        this.savedAt = LocalDateTime.now();
    }

    // ---- Getters / Setters ----
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Player getPlayer() { return player; }
    public void setPlayer(Player player) { this.player = player; }

    public int getLevel() { return level; }
    public void setLevel(int level) { this.level = level; }

    public String getSecretCode() { return secretCode; }
    public void setSecretCode(String secretCode) { this.secretCode = secretCode; }

    public int getAttemptsUsed() { return attemptsUsed; }
    public void setAttemptsUsed(int attemptsUsed) { this.attemptsUsed = attemptsUsed; }

    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }

    public String getAttemptsHistory() { return attemptsHistory; }
    public void setAttemptsHistory(String attemptsHistory) { this.attemptsHistory = attemptsHistory; }

    public int getCurrentScore() { return currentScore; }
    public void setCurrentScore(int currentScore) { this.currentScore = currentScore; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getSavedAt() { return savedAt; }
    public void setSavedAt(LocalDateTime savedAt) { this.savedAt = savedAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
