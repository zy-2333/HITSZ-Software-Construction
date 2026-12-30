package edu.hitsz.network;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class NetworkBattleClient {

    public interface Listener {
        void onConnected();

        void onPeerJoin(String peerPlayerId);

        void onPeerScore(String peerPlayerId, int score);

        void onPeerDead(String peerPlayerId, int finalScore);

        void onPong(long rttMillis);

        void onStatus(String status);

        void onDisconnected(String reason);
    }

    private final BattleConfig config;
    private volatile Listener listener;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private final AtomicBoolean connected = new AtomicBoolean(false);
    private final Object writerLock = new Object();
    private final ExecutorService sender = Executors.newSingleThreadExecutor(r -> new Thread(r, "battle-network-sender"));

    private Socket socket;
    private BufferedReader reader;
    private PrintWriter writer;
    private Thread receiverThread;

    public NetworkBattleClient(BattleConfig config, Listener listener) {
        this.config = config;
        this.listener = listener;
    }

    public void setListener(Listener listener) {
        this.listener = listener;
    }

    public boolean isConnected() {
        return connected.get() && socket != null && socket.isConnected() && !socket.isClosed();
    }

    public void connect() {
        if (!running.compareAndSet(false, true)) {
            return;
        }
        receiverThread = new Thread(this::runReceiverLoop, "battle-network-receiver");
        receiverThread.start();
    }

    public void sendScore(int score) {
        sendAsync("SCORE|" + config.getRoomId() + "|" + config.getPlayerId() + "|" + score);
    }

    public void sendDead(int finalScore) {
        sendAsync("DEAD|" + config.getRoomId() + "|" + config.getPlayerId() + "|" + finalScore);
    }

    public void sendPing(long timestamp) {
        sendAsync("PING|" + config.getRoomId() + "|" + config.getPlayerId() + "|" + timestamp);
    }

    public void close() {
        if (!running.getAndSet(false)) {
            return;
        }
        connected.set(false);

        // Avoid doing any network I/O on caller thread (often UI thread).
        Thread closeThread = new Thread(() -> {
            try {
                sendSync("QUIT|" + config.getRoomId() + "|" + config.getPlayerId());
            } finally {
                closeResources();
                sender.shutdownNow();
            }
        }, "battle-network-close");
        closeThread.start();
    }

    private void runReceiverLoop() {
        try {
            socket = new Socket();
            socket.connect(new InetSocketAddress(config.getHost(), config.getPort()), 5000);
            socket.setKeepAlive(true);

            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new PrintWriter(new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8)), true);
            connected.set(true);

            if (listener != null) {
                listener.onConnected();
            }

            sendSync("JOIN|" + config.getRoomId() + "|" + config.getPlayerId());

            String line;
            while (running.get() && (line = reader.readLine()) != null) {
                handleIncomingMessage(line);
            }

            if (running.get() && listener != null) {
                listener.onDisconnected("连接已关闭");
            }
        } catch (IOException e) {
            if (running.get() && listener != null) {
                listener.onDisconnected("连接异常: " + e.getMessage());
            }
        } finally {
            running.set(false);
            connected.set(false);
            closeResources();
            sender.shutdownNow();
        }
    }

    private void handleIncomingMessage(String message) {
        String[] parts = message.split("\\|");
        if (parts.length == 0) {
            return;
        }
        String type = parts[0];
        switch (type) {
            case "PEER_JOIN":
                if (listener != null && parts.length >= 2) {
                    listener.onPeerJoin(parts[1]);
                }
                break;
            case "PEER_SCORE":
                if (listener != null && parts.length >= 3) {
                    listener.onPeerScore(parts[1], parseInt(parts[2], 0));
                }
                break;
            case "PEER_DEAD":
                if (listener != null && parts.length >= 3) {
                    listener.onPeerDead(parts[1], parseInt(parts[2], 0));
                }
                break;
            case "PONG":
                if (listener != null && parts.length >= 2) {
                    long sentTs = parseLong(parts[1], -1L);
                    if (sentTs > 0) {
                        long rtt = Math.max(0L, System.currentTimeMillis() - sentTs);
                        listener.onPong(rtt);
                    }
                }
                break;
            case "INFO":
            case "ERROR":
                if (listener != null && parts.length >= 2) {
                    listener.onStatus(parts[1]);
                }
                break;
            default:
                if (listener != null) {
                    listener.onStatus("未知消息: " + message);
                }
                break;
        }
    }

    private void sendAsync(String message) {
        if (!running.get()) {
            return;
        }
        try {
            sender.execute(() -> sendSync(message));
        } catch (RejectedExecutionException ignored) {
        }
    }

    private void sendSync(String message) {
        synchronized (writerLock) {
            if (writer == null) {
                return;
            }
            writer.println(message);
            writer.flush();
        }
    }

    private int parseInt(String value, int defaultValue) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private long parseLong(String value, long defaultValue) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private void closeResources() {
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
            if (socket != null && !socket.isClosed()) {
                socket.close();
            }
        } catch (IOException ignored) {
        }
    }
}