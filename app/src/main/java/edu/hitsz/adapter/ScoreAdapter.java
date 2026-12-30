package edu.hitsz.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

import edu.hitsz.R;
import edu.hitsz.db.ScoreDatabaseHelper;
import edu.hitsz.model.Score;

public class ScoreAdapter extends BaseAdapter {
    private LayoutInflater mInflater;
    private ArrayList<Score> scoreList;
    private ScoreDatabaseHelper dbHelper;
    private Context context;

    public ScoreAdapter(Context context, ArrayList<Score> scoreList) {
        this.context = context;
        this.mInflater = LayoutInflater.from(context);
        this.scoreList = scoreList;
        this.dbHelper = ScoreDatabaseHelper.getInstance(context);
    }

    @Override
    public int getCount() {
        return scoreList != null ? scoreList.size() : 0;
    }

    @Override
    public Object getItem(int position) {
        return scoreList != null ? scoreList.get(position) : null;
    }

    @Override
    public long getItemId(int position) {
        return scoreList != null && scoreList.get(position) != null 
                ? scoreList.get(position).getId() : 0;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;

        if (convertView == null) {
            convertView = mInflater.inflate(R.layout.item_score, null);
            holder = new ViewHolder();
            holder.tvRankNumber = convertView.findViewById(R.id.tv_rank_number);
            holder.tvPlayerName = convertView.findViewById(R.id.tv_player_name);
            holder.tvScoreValue = convertView.findViewById(R.id.tv_score_value);
            holder.tvDifficulty = convertView.findViewById(R.id.tv_difficulty);
            holder.tvTimestamp = convertView.findViewById(R.id.tv_timestamp);
            holder.btnDelete = convertView.findViewById(R.id.btn_delete);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        Score score = scoreList.get(position);
        
        // 设置排名号码，前三名特殊显示
        if (position == 0) {
            holder.tvRankNumber.setText("No.1");
            holder.tvRankNumber.setTextColor(0xFFFFD700); // 金色
            holder.tvRankNumber.setTextSize(22);
        } else if (position == 1) {
            holder.tvRankNumber.setText("No.2");
            holder.tvRankNumber.setTextColor(0xFFC0C0C0); // 银色
            holder.tvRankNumber.setTextSize(22);
        } else if (position == 2) {
            holder.tvRankNumber.setText("No.3");
            holder.tvRankNumber.setTextColor(0xFFFFCD7F); // 铜色
            holder.tvRankNumber.setTextSize(22);
        } else {
            holder.tvRankNumber.setText(String.valueOf(position + 1));
            holder.tvRankNumber.setTextColor(0xFFFF5722); // 普通橙红色
            holder.tvRankNumber.setTextSize(20);
        }
        
        holder.tvPlayerName.setText("玩家：" + score.getPlayerName());
        holder.tvScoreValue.setText("得分：" + score.getScoreValue());
        holder.tvDifficulty.setText("难度：" + getDifficultyText(score.getDifficulty()));
        
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String timeStr = sdf.format(new Date(score.getTimestamp()));
        holder.tvTimestamp.setText("时间：" + timeStr);

        holder.btnDelete.setFocusable(false);
        holder.btnDelete.setOnClickListener(v -> {
            dbHelper.openWriteLink();
            String[] whereArgs = {String.valueOf(score.getId())};
            int deleteCount = dbHelper.delete("s_id=?", whereArgs);
            if (deleteCount > 0) {
                Toast.makeText(context, "删除成功", Toast.LENGTH_SHORT).show();
                scoreList.remove(position);
                notifyDataSetChanged();
            } else {
                Toast.makeText(context, "删除失败", Toast.LENGTH_SHORT).show();
            }
        });

        return convertView;
    }

    private static class ViewHolder {
        TextView tvRankNumber;
        TextView tvPlayerName;
        TextView tvScoreValue;
        TextView tvDifficulty;
        TextView tvTimestamp;
        Button btnDelete;
    }

    public void updateData(ArrayList<Score> newScoreList) {
        this.scoreList = newScoreList;
        notifyDataSetChanged();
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
}
