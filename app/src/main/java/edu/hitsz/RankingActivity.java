package edu.hitsz;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;

import edu.hitsz.adapter.ScoreAdapter;
import edu.hitsz.db.ScoreDatabaseHelper;
import edu.hitsz.model.Score;

public class RankingActivity extends AppCompatActivity {
    public static final String EXTRA_PENDING_SCORE = "pending_score";
    public static final String EXTRA_PENDING_DIFFICULTY = "pending_difficulty";
    public static final String EXTRA_PENDING_SAVED = "pending_saved";

    private ListView listviewRanking;
    private TextView tvRankingTitle;
    private TextView tvRankingEmpty;
    private Button btnSaveRecord;
    private Button btnRankingReturn;
    private ScoreAdapter scoreAdapter;
    private ArrayList<Score> scoreList;
    private ScoreDatabaseHelper dbHelper;
    private int pendingScore = -1;
    private String pendingDifficulty;
    private boolean pendingRecordSaved;
    public static Handler sHandler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_ranking);

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToMainMenu();
            }
        });

        try {
            // 初始化视图
            tvRankingTitle = findViewById(R.id.tv_ranking_title);
            tvRankingEmpty = findViewById(R.id.tv_ranking_empty);
            listviewRanking = findViewById(R.id.listview_ranking);
            btnSaveRecord = findViewById(R.id.btn_save_record);
            btnRankingReturn = findViewById(R.id.btn_ranking_return);

            Intent sourceIntent = getIntent();
            pendingScore = sourceIntent.getIntExtra(EXTRA_PENDING_SCORE, -1);
            pendingDifficulty = sourceIntent.getStringExtra(EXTRA_PENDING_DIFFICULTY);
            pendingRecordSaved = sourceIntent.getBooleanExtra(EXTRA_PENDING_SAVED, false);

            // 初始化数据库助手
            dbHelper = ScoreDatabaseHelper.getInstance(this);
            // 确保数据库已创建
            dbHelper.getWritableDatabase();
            dbHelper.openReadLink();

            // 读取排行榜数据
            scoreList = loadScores();
            listviewRanking.setEmptyView(tvRankingEmpty);

            // 创建并绑定 Adapter
            scoreAdapter = new ScoreAdapter(this, scoreList);
            listviewRanking.setAdapter(scoreAdapter);

            refreshRankingTitle();
            refreshSaveButtonState();

            btnSaveRecord.setOnClickListener(v -> trySavePendingRecord());

            // 设置返回按钮监听器
            btnRankingReturn.setOnClickListener(v -> {
                navigateToMainMenu();
            });
        } catch (Exception e) {
            Toast.makeText(this, "加载排行榜失败：" + e.getMessage(), Toast.LENGTH_LONG).show();
            e.printStackTrace();
            scoreList = new ArrayList<>();
            if (listviewRanking != null) {
                scoreAdapter = new ScoreAdapter(this, scoreList);
                listviewRanking.setAdapter(scoreAdapter);
                if (tvRankingEmpty != null) {
                    listviewRanking.setEmptyView(tvRankingEmpty);
                }
            }
            refreshRankingTitle();
            refreshSaveButtonState();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 刷新数据
        if (dbHelper != null) {
            dbHelper.openReadLink();
            ArrayList<Score> newScoreList = loadScores();
            if (scoreAdapter == null) {
                scoreAdapter = new ScoreAdapter(this, newScoreList);
                listviewRanking.setAdapter(scoreAdapter);
            } else {
                scoreAdapter.updateData(newScoreList);
            }
            scoreList = newScoreList;
            refreshRankingTitle();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.closeLink();
        }
    }

    private ArrayList<Score> loadScores() {
        if (dbHelper == null) {
            Toast.makeText(this, "数据库连接为空", Toast.LENGTH_SHORT).show();
            return new ArrayList<>();
        }
        ArrayList<Score> loadedScores = dbHelper.queryAllScores();
        return loadedScores != null ? loadedScores : new ArrayList<>();
    }

    private void refreshRankingTitle() {
        if (tvRankingTitle == null) {
            return;
        }
        int count = scoreList == null ? 0 : scoreList.size();
        if (count <= 0) {
            tvRankingTitle.setText("排行榜（暂无数据）");
            return;
        }
        tvRankingTitle.setText("排行榜");
    }

    private boolean hasPendingRecord() {
        return pendingScore >= 0 && !TextUtils.isEmpty(pendingDifficulty);
    }

    private void refreshSaveButtonState() {
        if (btnSaveRecord == null) {
            return;
        }
        if (pendingRecordSaved) {
            btnSaveRecord.setText("已保存");
            btnSaveRecord.setEnabled(false);
            btnSaveRecord.setAlpha(0.65f);
            return;
        }
        btnSaveRecord.setText("保存记录");
        btnSaveRecord.setEnabled(true);
        btnSaveRecord.setAlpha(1f);
    }

    private void trySavePendingRecord() {
        if (pendingRecordSaved) {
            Toast.makeText(this, "记录已保存", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!hasPendingRecord()) {
            Toast.makeText(this, "当前没有可保存的记录", Toast.LENGTH_SHORT).show();
            return;
        }

        final EditText inputName = new EditText(this);
        inputName.setHint("请输入昵称");
        inputName.setSingleLine(true);

        new MaterialAlertDialogBuilder(this, R.style.ThemeOverlay_AircraftWar_MaterialAlertDialog)
                .setTitle("保存记录")
                .setMessage("请输入本局昵称后保存")
                .setView(inputName)
                .setPositiveButton("保存", (dialog, which) -> {
                    String playerName = inputName.getText().toString().trim();
                    if (TextUtils.isEmpty(playerName)) {
                        Toast.makeText(this, "请输入昵称", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    if (playerName.length() > 20) {
                        Toast.makeText(this, "昵称长度不能超过 20 个字符", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    dbHelper.openWriteLink();
                    long insertId = dbHelper.insert(new Score(playerName, pendingScore, pendingDifficulty));
                    if (insertId <= 0) {
                        Toast.makeText(this, "保存失败，请重试", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    pendingRecordSaved = true;
                    refreshSaveButtonState();
                    dbHelper.openReadLink();
                    scoreList = loadScores();
                    scoreAdapter.updateData(scoreList);
                    refreshRankingTitle();
                    Toast.makeText(this, "记录保存成功", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void navigateToMainMenu() {
        Intent homeIntent = new Intent(RankingActivity.this, MainActivity.class);
        homeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(homeIntent);
        finish();
    }

    /**
     * 保存分数到排行榜
     * @param score 分数值
     */
    public static void saveScore(int score) {
        if (sHandler != null) {
            Message msg = Message.obtain();
            msg.what = 1;
            msg.arg1 = score;
            sHandler.sendMessage(msg);
        }
    }
}
