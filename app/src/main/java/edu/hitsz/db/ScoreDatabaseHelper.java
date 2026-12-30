package edu.hitsz.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Log;

import java.util.ArrayList;

import edu.hitsz.model.Score;

public class ScoreDatabaseHelper extends SQLiteOpenHelper {
    private static final String TAG = "ScoreDatabaseHelper";
    private static final String DB_NAME = "score.db";
    private static final int DB_VERSION = 2;
    private static ScoreDatabaseHelper mHelper = null;
    private SQLiteDatabase mDB = null;
    private static final String TABLE_NAME = "score_info";

    private ScoreDatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    public static synchronized ScoreDatabaseHelper getInstance(Context context) {
        if (mHelper == null) {
            mHelper = new ScoreDatabaseHelper(context);
        }
        return mHelper;
    }

    public void openWriteLink() {
        mDB = this.getWritableDatabase();
    }

    public void openReadLink() {
        mDB = this.getReadableDatabase();
    }

    public void closeLink() {
        if (mDB != null && mDB.isOpen()) {
            mDB.close();
        }
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        Log.d(TAG, "onCreate");
        String drop_sql = "DROP TABLE IF EXISTS " + TABLE_NAME + ";";
        Log.d(TAG, "drop_sql:" + drop_sql);
        db.execSQL(drop_sql);
        
        String create_sql = "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " ("
                + "s_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,"
                + "s_player_name VARCHAR NOT NULL,"
                + "s_score_value INTEGER NOT NULL,"
                + "s_difficulty VARCHAR NOT NULL,"
                + "s_timestamp LONG NOT NULL"
                + ");";
        Log.d(TAG, "create_sql:" + create_sql);
        db.execSQL(create_sql);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        Log.d(TAG, "onUpgrade from " + oldVersion + " to " + newVersion);
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_NAME + " ADD COLUMN s_difficulty VARCHAR NOT NULL DEFAULT '普通';");
        }
    }

    public int delete(String whereClause, String[] whereArgs) {
        int count = mDB.delete(TABLE_NAME, whereClause, whereArgs);
        return count;
    }

    public long insert(Score score) {
        ContentValues cv = new ContentValues();
        cv.put("s_player_name", score.getPlayerName());
        cv.put("s_score_value", score.getScoreValue());
        cv.put("s_difficulty", score.getDifficulty());
        cv.put("s_timestamp", score.getTimestamp());
        long result = mDB.insert(TABLE_NAME, "", cv);
        return result;
    }

    public ArrayList<Score> queryAllScores() {
        String sql = String.format(
                "select s_id,s_player_name,s_score_value,s_difficulty,s_timestamp from %s order by s_score_value DESC;",
                TABLE_NAME);
        Log.d(TAG, "query sql: " + sql);
        ArrayList<Score> scoreArray = new ArrayList<>();
        Cursor cursor = mDB.rawQuery(sql, null);
        if (cursor.moveToFirst()) {
            for (; ; cursor.moveToNext()) {
                Score score = new Score();
                score.setId(cursor.getInt(0));
                score.setPlayerName(cursor.getString(1));
                score.setScoreValue(cursor.getInt(2));
                score.setDifficulty(cursor.getString(3));
                score.setTimestamp(cursor.getLong(4));
                scoreArray.add(score);
                if (cursor.isLast()) {
                    break;
                }
            }
        }
        cursor.close();
        return scoreArray;
    }

    public int clearAll() {
        return mDB.delete(TABLE_NAME, null, null);
    }
}
