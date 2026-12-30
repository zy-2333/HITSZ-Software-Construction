package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.UUID;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.content.ContextCompat;

import edu.hitsz.network.BattleConfig;
import edu.hitsz.network.NetworkBattleClient;
import edu.hitsz.musicmanager.AudioManager;

public class MainActivity extends AppCompatActivity {

    private OnBackPressedCallback backPressedCallback;
    private String difficulty;
    private SwitchCompat onlineModeSwitch;
    private LinearLayout onlineConfigContainer;
    private EditText serverHostInput;
    private EditText serverPortInput;
    private EditText roomIdInput;
    private EditText playerIdInput;
    private TextView matchStatusText;
    private Button cancelMatchButton;
    private View btnEasy;
    private View btnNormal;
    private View btnHard;

    private boolean matching = false;
    private String pendingDifficulty;
    private BattleConfig pendingBattleConfig;
    private NetworkBattleClient pendingNetworkClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        AudioManager.init(this);
        
        // 初始显示难度选择界面
        setContentView(R.layout.activity_difficulty);

        SwitchCompat difficultyMusicSwitch = findViewById(R.id.switch_music);
        difficultyMusicSwitch.setChecked(AudioManager.isSoundEnabled());
        difficultyMusicSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AudioManager.setSoundEnabled(isChecked);
            if (isChecked) {
                AudioManager.playBGM();
            }
        });

        onlineModeSwitch = findViewById(R.id.switch_online_mode);
        onlineConfigContainer = findViewById(R.id.layout_online_config);
        serverHostInput = findViewById(R.id.et_server_host);
        serverPortInput = findViewById(R.id.et_server_port);
        roomIdInput = findViewById(R.id.et_room_id);
        playerIdInput = findViewById(R.id.et_player_id);

        serverHostInput.setText("10.0.2.2");
        serverPortInput.setText("9999");
        roomIdInput.setText("room1");
        playerIdInput.setText("P-" + UUID.randomUUID().toString().substring(0, 8));

        applyOnlineConfigMode(false, false);
        onlineModeSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
            applyOnlineConfigMode(isChecked, true)
        );
        
        matchStatusText = findViewById(R.id.tv_match_status);
        cancelMatchButton = findViewById(R.id.btn_cancel_match);
        btnEasy = findViewById(R.id.btn_easy);
        btnNormal = findViewById(R.id.btn_normal);
        btnHard = findViewById(R.id.btn_hard);

        updateMatchUi("联机未开始", false);
        cancelMatchButton.setOnClickListener(v -> cancelOnlineMatch("已取消匹配"));

        // 设置难度选择按钮的点击事件
        btnEasy.setOnClickListener(v -> startGame(DifficultyActivity.DIFFICULTY_EASY));
        btnNormal.setOnClickListener(v -> startGame(DifficultyActivity.DIFFICULTY_NORMAL));
        btnHard.setOnClickListener(v -> startGame(DifficultyActivity.DIFFICULTY_HARD));

        backPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                finish();
            }
        };
        getOnBackPressedDispatcher().addCallback(this, backPressedCallback);
    }
    
    private void startGame(String difficulty) {
        if (matching) {
            updateMatchUi("正在匹配中，请稍候", true);
            return;
        }

        this.difficulty = difficulty;
        BattleConfig battleConfig = null;
        if (onlineModeSwitch.isChecked()) {
            battleConfig = buildBattleConfig();
            if (battleConfig == null) {
                return;
            }
            startOnlineMatch(difficulty, battleConfig);
            return;
        }

        launchGame(difficulty, battleConfig, null);
    }

    private void launchGame(String difficulty, BattleConfig battleConfig, NetworkBattleClient sharedClient) {
        this.difficulty = difficulty;

        FrameLayout container = new FrameLayout(this);
        container.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        MySurfaceView surfaceView = new MySurfaceView(this, difficulty, battleConfig, sharedClient);
        // 设置游戏结束回调
        surfaceView.setOnGameOverListener((score, diff, networkMode, peerScore, peerPlayerId, networkStatus) -> {
            // 在游戏主线程中启动 GameOverActivity
            runOnUiThread(() -> {
                Intent intent = new Intent(MainActivity.this, GameOverActivity.class);
                intent.putExtra("score", score);
                intent.putExtra("difficulty", diff);
                intent.putExtra("network_mode", networkMode);
                intent.putExtra("peer_score", peerScore);
                intent.putExtra("peer_player_id", peerPlayerId);
                intent.putExtra("network_status", networkStatus);
                startActivity(intent);
            });
        });
        container.addView(surfaceView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
        ));

        SwitchCompat gameMusicSwitch = new SwitchCompat(this);
        gameMusicSwitch.setText("音乐开关");
        gameMusicSwitch.setChecked(AudioManager.isSoundEnabled());
        FrameLayout.LayoutParams switchParams = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
        );
        switchParams.gravity = Gravity.TOP | Gravity.END;
        switchParams.topMargin = 24;
        switchParams.rightMargin = 24;
        container.addView(gameMusicSwitch, switchParams);

        gameMusicSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            AudioManager.setSoundEnabled(isChecked);
            if (isChecked) {
                AudioManager.playBGM();
            }
        });

        setContentView(container);
        AudioManager.playBGM();
    }

    private void startOnlineMatch(String difficulty, BattleConfig config) {
        cancelOnlineMatch(null);

        matching = true;
        pendingDifficulty = difficulty;
        pendingBattleConfig = config;
        setDifficultyButtonsEnabled(false);
        onlineModeSwitch.setEnabled(false);
        setOnlineInputsEnabled(false);
        updateMatchUi("正在连接服务器...", true);

        pendingNetworkClient = new NetworkBattleClient(config, new NetworkBattleClient.Listener() {
            @Override
            public void onConnected() {
                runOnUiThread(() -> updateMatchUi("已连接，等待对手加入...", true));
            }

            @Override
            public void onPeerJoin(String peerPlayerId) {
                runOnUiThread(() -> {
                    if (matching) {
                        updateMatchUi("匹配成功，等待同步开局...", true);
                    }
                });
            }

            @Override
            public void onPeerScore(String peerPlayerId, int score) {
            }

            @Override
            public void onPeerDead(String peerPlayerId, int finalScore) {
            }

            @Override
            public void onPong(long rttMillis) {
            }

            @Override
            public void onStatus(String status) {
                runOnUiThread(() -> {
                    if (!matching || status == null || status.trim().isEmpty()) {
                        return;
                    }
                    if ("WAITING_PEER".equals(status)) {
                        updateMatchUi("已连接，等待对手加入...", true);
                    } else if ("JOIN_OK".equals(status)) {
                        updateMatchUi("已进入房间，等待对手加入...", true);
                    } else if ("MATCH_READY".equals(status)) {
                        updateMatchUi("双方就绪，正在进入对战...", false);
                        setDifficultyButtonsEnabled(true);
                        onlineModeSwitch.setEnabled(true);
                        matching = false;

                        NetworkBattleClient client = pendingNetworkClient;
                        BattleConfig battle = pendingBattleConfig;
                        String matchDiff = pendingDifficulty;

                        pendingNetworkClient = null;
                        pendingBattleConfig = null;
                        pendingDifficulty = null;

                        if (client != null && battle != null && matchDiff != null) {
                            launchGame(matchDiff, battle, client);
                        }
                    } else if ("PEER_LEFT".equals(status)) {
                        cancelOnlineMatch("对手已离开，请重新匹配");
                    }
                });
            }

            @Override
            public void onDisconnected(String reason) {
                runOnUiThread(() -> {
                    if (matching) {
                        cancelOnlineMatch(reason == null ? "连接已断开" : reason);
                    }
                });
            }
        });
        pendingNetworkClient.connect();
    }

    private void cancelOnlineMatch(String tip) {
        if (pendingNetworkClient != null) {
            pendingNetworkClient.close();
            pendingNetworkClient = null;
        }

        matching = false;
        pendingDifficulty = null;
        pendingBattleConfig = null;

        setDifficultyButtonsEnabled(true);
        if (onlineModeSwitch != null) {
            onlineModeSwitch.setEnabled(true);
        }
        setOnlineInputsEnabled(onlineModeSwitch != null && onlineModeSwitch.isChecked());
        if (tip != null && !tip.trim().isEmpty()) {
            updateMatchUi(tip, false);
        } else {
            updateMatchUi("联机未开始", false);
        }
    }

    private void setDifficultyButtonsEnabled(boolean enabled) {
        if (btnEasy != null) {
            btnEasy.setEnabled(enabled);
        }
        if (btnNormal != null) {
            btnNormal.setEnabled(enabled);
        }
        if (btnHard != null) {
            btnHard.setEnabled(enabled);
        }
    }

    private void updateMatchUi(String status, boolean waiting) {
        if (matchStatusText != null) {
            matchStatusText.setText(status);
            matchStatusText.setTextColor(resolveStatusColor(status, waiting));
        }
        if (cancelMatchButton != null) {
            cancelMatchButton.setVisibility(waiting ? View.VISIBLE : View.INVISIBLE);
            cancelMatchButton.setEnabled(waiting);
            cancelMatchButton.setAlpha(waiting ? 1.0f : 0.0f);
        }
    }

    private int resolveStatusColor(String status, boolean waiting) {
        if (status != null) {
            if (status.contains("错误") || status.contains("断开") || status.contains("离开") || status.contains("无效")) {
                return ContextCompat.getColor(this, R.color.color_status_error);
            }
            if (status.contains("就绪") || status.contains("成功")) {
                return ContextCompat.getColor(this, R.color.color_status_ready);
            }
        }
        if (waiting) {
            return ContextCompat.getColor(this, R.color.color_status_waiting);
        }
        return ContextCompat.getColor(this, R.color.color_status_idle);
    }

    private void applyOnlineConfigMode(boolean enabled, boolean animate) {
        if (onlineConfigContainer == null) {
            return;
        }

        float targetAlpha = enabled ? 1.0f : 0.45f;
        float targetTranslationY = enabled ? 0.0f : -8.0f;

        if (animate) {
            onlineConfigContainer.animate()
                    .alpha(targetAlpha)
                    .translationY(targetTranslationY)
                    .setDuration(180)
                    .start();
        } else {
            onlineConfigContainer.setAlpha(targetAlpha);
            onlineConfigContainer.setTranslationY(targetTranslationY);
        }

        setOnlineInputsEnabled(enabled);
    }

    private void setOnlineInputsEnabled(boolean enabled) {
        if (serverHostInput != null) {
            serverHostInput.setEnabled(enabled);
        }
        if (serverPortInput != null) {
            serverPortInput.setEnabled(enabled);
        }
        if (roomIdInput != null) {
            roomIdInput.setEnabled(enabled);
        }
        if (playerIdInput != null) {
            playerIdInput.setEnabled(enabled);
        }
    }

    private BattleConfig buildBattleConfig() {
        serverPortInput.setError(null);

        String host = serverHostInput.getText().toString().trim();
        String portText = serverPortInput.getText().toString().trim();
        String roomId = roomIdInput.getText().toString().trim();
        String playerId = playerIdInput.getText().toString().trim();

        if (TextUtils.isEmpty(host)) {
            host = "10.0.2.2";
        }
        if (TextUtils.isEmpty(roomId)) {
            roomId = "room1";
        }
        if (TextUtils.isEmpty(playerId)) {
            playerId = "P-" + UUID.randomUUID().toString().substring(0, 8);
            playerIdInput.setText(playerId);
        }

        int port;
        try {
            port = Integer.parseInt(portText);
        } catch (NumberFormatException e) {
            serverPortInput.setError("端口格式错误");
            serverPortInput.requestFocus();
            updateMatchUi("端口格式错误", false);
            return null;
        }
        if (port <= 0 || port > 65535) {
            serverPortInput.setError("端口范围应为1-65535");
            serverPortInput.requestFocus();
            updateMatchUi("端口范围应为1-65535", false);
            return null;
        }

        BattleConfig config = new BattleConfig(host, port, roomId, playerId);
        if (!config.isValid()) {
            updateMatchUi("联机参数无效", false);
            return null;
        }
        return config;
    }

    @Override
    protected void onPause() {
        super.onPause();
        AudioManager.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        AudioManager.onResume();
    }

    @Override
    protected void onDestroy() {
        if (pendingNetworkClient != null) {
            pendingNetworkClient.close();
            pendingNetworkClient = null;
        }
        AudioManager.release();
        super.onDestroy();
    }
}