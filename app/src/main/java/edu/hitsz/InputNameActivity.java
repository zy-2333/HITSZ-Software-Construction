package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import edu.hitsz.db.ScoreDatabaseHelper;
import edu.hitsz.model.Score;

public class InputNameActivity extends AppCompatActivity {
    private TextView tvInputTitle;
    private TextView tvInputScore;
    private EditText etPlayerName;
    private Button btnSubmitScore;
    
    private int score;
    private String difficulty;
    private ScoreDatabaseHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_input_name);

        Intent intent = getIntent();
        score = intent.getIntExtra("score", 0);
        difficulty = intent.getStringExtra("difficulty");

        tvInputTitle = findViewById(R.id.tv_input_title);
        tvInputScore = findViewById(R.id.tv_input_score);
        etPlayerName = findViewById(R.id.et_player_name);
        btnSubmitScore = findViewById(R.id.btn_submit_score);

        tvInputScore.setText("得分：" + score);

        dbHelper = ScoreDatabaseHelper.getInstance(getApplicationContext());
        dbHelper.getWritableDatabase();

        btnSubmitScore.setOnClickListener(v -> submitScore());

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToMainMenu();
            }
        });
    }

    private void submitScore() {
        String playerName = etPlayerName.getText().toString().trim();
        
        if (TextUtils.isEmpty(playerName)) {
            Toast.makeText(this, "请输入昵称", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (playerName.length() > 20) {
            Toast.makeText(this, "昵称长度不能超过 20 个字符", Toast.LENGTH_SHORT).show();
            return;
        }

        dbHelper.openWriteLink();
        Score newScore = new Score(playerName, score, difficulty);
        dbHelper.insert(newScore);
        dbHelper.closeLink();

        Toast.makeText(this, "记录已保存", Toast.LENGTH_SHORT).show();

        showSaveSuccessDialog();
    }

    private void showSaveSuccessDialog() {
        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_AircraftWar_MaterialAlertDialog)
                .setTitle("保存成功")
                .setMessage("本局成绩已记录，请选择：")
                .setPositiveButton("查看排行榜", (dialog, which) -> {
                    Intent rankingIntent = new Intent(InputNameActivity.this, RankingActivity.class);
                    rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_SCORE, score);
                    rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_DIFFICULTY, difficulty);
                    rankingIntent.putExtra(RankingActivity.EXTRA_PENDING_SAVED, true);
                    startActivity(rankingIntent);
                    finish();
                })
                .setNegativeButton("返回主页", (dialog, which) -> {
                    navigateToMainMenu();
                })
                .setCancelable(false)
                .show();
    }

    private void navigateToMainMenu() {
        Intent homeIntent = new Intent(InputNameActivity.this, MainActivity.class);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(homeIntent);
        finish();
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.closeLink();
        }
    }
}
