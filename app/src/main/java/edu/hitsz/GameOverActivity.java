package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class GameOverActivity extends AppCompatActivity {
    private TextView tvGameOverTitle;
    private TextView tvFinalScore;
    private TextView tvDifficultyLabel;
    private TextView tvOpponentScore;
    private TextView tvBattleResult;
    private Button btnReturnGame;
    private Button btnSaveScore;
    private Button btnViewRanking;
    
    private int finalScore;
    private String difficulty;
    private boolean networkMode;
    private int peerScore;
    private String peerPlayerId;
    private String networkStatus;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game_over);

        Intent intent = getIntent();
        finalScore = intent.getIntExtra("score", 0);
        difficulty = intent.getStringExtra("difficulty");
        networkMode = intent.getBooleanExtra("network_mode", false);
        peerScore = intent.getIntExtra("peer_score", 0);
        peerPlayerId = intent.getStringExtra("peer_player_id");
        networkStatus = intent.getStringExtra("network_status");

        tvGameOverTitle = findViewById(R.id.tv_game_over_title);
        tvFinalScore = findViewById(R.id.tv_final_score);
        tvDifficultyLabel = findViewById(R.id.tv_difficulty_label);
        tvOpponentScore = findViewById(R.id.tv_opponent_score);
        tvBattleResult = findViewById(R.id.tv_battle_result);
        btnReturnGame = findViewById(R.id.btn_return_game);
        btnSaveScore = findViewById(R.id.btn_save_score);
        btnViewRanking = findViewById(R.id.btn_view_ranking);

        tvFinalScore.setText("最终得分：" + finalScore);
        tvDifficultyLabel.setText("难度：" + getDifficultyText(difficulty));

        if (networkMode) {
            tvOpponentScore.setVisibility(View.VISIBLE);
            tvBattleResult.setVisibility(View.VISIBLE);

            String displayPeer = TextUtils.isEmpty(peerPlayerId) ? "对手" : peerPlayerId;
            tvOpponentScore.setText(displayPeer + " 得分：" + peerScore);

            String result;
            if (finalScore > peerScore) {
                result = "对战结果：胜利";
            } else if (finalScore < peerScore) {
                result = "对战结果：失败";
            } else {
                result = "对战结果：平局";
            }
            if (!TextUtils.isEmpty(networkStatus)) {
                result += "（" + networkStatus + "）";
            }
            tvBattleResult.setText(result);
        } else {
            tvOpponentScore.setVisibility(View.GONE);
            tvBattleResult.setVisibility(View.GONE);
        }

        btnReturnGame.setOnClickListener(v -> {
            navigateToHome();
        });

        btnSaveScore.setOnClickListener(v -> {
            Intent inputIntent = new Intent(GameOverActivity.this, InputNameActivity.class);
            inputIntent.putExtra("score", finalScore);
            inputIntent.putExtra("difficulty", difficulty);
            startActivity(inputIntent);
            finish();
        });

        btnViewRanking.setOnClickListener(v -> {
            Intent rankingIntent = new Intent(GameOverActivity.this, RankingActivity.class);
            rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_SCORE, finalScore);
            rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_DIFFICULTY, difficulty);
            rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_SAVED, false);
            startActivity(rankingIntent);
        });
    }

    private String getDifficultyText(String difficulty) {
        if (difficulty == null) {
            return "普通";
        }
        switch (difficulty) {
            case "easy":
                return "简单";
            case "hard":
                return "困难";
            default:
                return "普通";
        }
    }

    private void navigateToHome() {
        Intent homeIntent = new Intent(GameOverActivity.this, MainActivity.class);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(homeIntent);
        finish();
    }
}
