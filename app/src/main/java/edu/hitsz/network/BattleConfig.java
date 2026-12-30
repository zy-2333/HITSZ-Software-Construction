package edu.hitsz.network;

public class BattleConfig {

    private final String host;
    private final int port;
    private final String roomId;
    private final String playerId;

    public BattleConfig(String host, int port, String roomId, String playerId) {
        this.host = host;
        this.port = port;
        this.roomId = roomId;
        this.playerId = playerId;
    }

    public String getHost() {
        return host;
    }

    public int getPort() {
        return port;
    }

    public String getRoomId() {
        return roomId;
    }

    public String getPlayerId() {
        return playerId;
    }

    public boolean isValid() {
        return host != null
                && !host.trim().isEmpty()
                && roomId != null
                && !roomId.trim().isEmpty()
                && playerId != null
                && !playerId.trim().isEmpty()
                && port > 0
                && port <= 65535;
    }
}