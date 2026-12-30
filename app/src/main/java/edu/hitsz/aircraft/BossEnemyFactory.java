package edu.hitsz.aircraft;

import android.graphics.Bitmap;

public class BossEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(float locationX, float locationY, Bitmap enemyBitmap) {
        return new BossEnemy(locationX, locationY, 1000, enemyBitmap.getWidth(), enemyBitmap.getHeight());
    }
}
