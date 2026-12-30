package edu.hitsz.model;

public class Score {
    private int id;
    private String playerName;
    private int scoreValue;
    private String difficulty;
    private long timestamp;

    public Score() {
    }

    public Score(String playerName, int scoreValue, String difficulty) {
        this.playerName = playerName;
        this.scoreValue = scoreValue;
        this.difficulty = difficulty;
        this.timestamp = System.currentTimeMillis();
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public int getScoreValue() {
        return scoreValue;
    }

    public void setScoreValue(int scoreValue) {
        this.scoreValue = scoreValue;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public long getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(long timestamp) {
        this.timestamp = timestamp;
    }
}
