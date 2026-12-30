package edu.hitsz.server;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

// java -cp NetworkServer\bin edu.hitsz.server.SocketBattleServer
public class SocketBattleServer {

    private static final int DEFAULT_PORT = 9999;
    private static final Map<String, BattleRoom> ROOMS = new ConcurrentHashMap<>();

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {
            }
        }

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("SocketBattleServer started on port " + port);
            while (true) {
                Socket socket = serverSocket.accept();
                new Thread(new ClientHandler(socket), "battle-client-handler").start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static final class BattleRoom {
        private ClientHandler playerA;
        private ClientHandler playerB;

        synchronized boolean join(ClientHandler handler) {
            if (playerA == null) {
                playerA = handler;
                return true;
            }
            if (playerB == null) {
                playerB = handler;
                return true;
            }
            return false;
        }

        synchronized void leave(ClientHandler handler) {
            if (playerA == handler) {
                playerA = null;
            } else if (playerB == handler) {
                playerB = null;
            }
        }

        synchronized ClientHandler getPeer(ClientHandler handler) {
            if (playerA == handler) {
                return playerB;
            }
            if (playerB == handler) {
                return playerA;
            }
            return null;
        }

        synchronized boolean isEmpty() {
            return playerA == null && playerB == null;
        }
    }

    private static final class ClientHandler implements Runnable {
        private final Socket socket;
        private BufferedReader reader;
        private PrintWriter writer;

        private String roomId;
        private String playerId;
        private BattleRoom room;

        ClientHandler(Socket socket) {
            this.socket = socket;
        }

        @Override
        public void run() {
            try {
                reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                writer = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)), true);

                String message;
                while ((message = reader.readLine()) != null) {
                    handleMessage(message);
                }
            } catch (IOException ignored) {
            } finally {
                cleanup();
            }
        }

        private void handleMessage(String message) {
            String[] parts = message.split("\\|");
            if (parts.length == 0) {
                return;
            }
            String type = parts[0];
            switch (type) {
                case "JOIN":
                    handleJoin(parts);
                    break;
                case "SCORE":
                    handleScore(parts);
                    break;
                case "DEAD":
                    handleDead(parts);
                    break;
                case "PING":
                    handlePing(parts);
                    break;
                case "QUIT":
                    cleanup();
                    break;
                default:
                    send("ERROR|Unknown message: " + type);
                    break;
            }
        }

        private void handleJoin(String[] parts) {
            if (parts.length < 3) {
                send("ERROR|JOIN format invalid");
                return;
            }

            roomId = parts[1];
            playerId = parts[2];

            room = ROOMS.computeIfAbsent(roomId, k -> new BattleRoom());
            if (!room.join(this)) {
                send("ERROR|Room is full");
                return;
            }

            send("INFO|JOIN_OK");
            ClientHandler peer = room.getPeer(this);
            if (peer != null) {
                send("PEER_JOIN|" + peer.playerId);
                peer.send("PEER_JOIN|" + playerId);
                send("INFO|MATCH_READY");
                peer.send("INFO|MATCH_READY");
            } else {
                send("INFO|WAITING_PEER");
            }
        }

        private void handleScore(String[] parts) {
            if (parts.length < 4 || room == null) {
                return;
            }
            String score = parts[3];
            ClientHandler peer = room.getPeer(this);
            if (peer != null) {
                peer.send("PEER_SCORE|" + playerId + "|" + score);
            }
        }

        private void handleDead(String[] parts) {
            if (parts.length < 4 || room == null) {
                return;
            }
            String finalScore = parts[3];
            ClientHandler peer = room.getPeer(this);
            if (peer != null) {
                peer.send("PEER_DEAD|" + playerId + "|" + finalScore);
            }
        }

        private void handlePing(String[] parts) {
            if (parts.length < 4) {
                return;
            }
            send("PONG|" + parts[3]);
        }

        private synchronized void send(String message) {
            if (writer != null) {
                writer.println(message);
                writer.flush();
            }
        }

        private synchronized void cleanup() {
            if (room != null) {
                ClientHandler peer = room.getPeer(this);
                room.leave(this);
                if (peer != null) {
                    peer.send("INFO|PEER_LEFT");
                }
                if (room.isEmpty() && roomId != null) {
                    ROOMS.remove(roomId);
                }
                room = null;
            }

            try {
                if (reader != null) {
                    reader.close();
                }
            } catch (IOException ignored) {
            }

            if (writer != null) {
                writer.close();
            }

            try {
                if (!socket.isClosed()) {
                    socket.close();
                }
            } catch (IOException ignored) {
            }
        }
    }
}