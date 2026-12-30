package edu.hitsz.aircraft;

import android.graphics.Bitmap;

public interface EnemyFactory {
    AbstractAircraft createEnemy(float locationX, float locationY, Bitmap enemyBitmap);
}
