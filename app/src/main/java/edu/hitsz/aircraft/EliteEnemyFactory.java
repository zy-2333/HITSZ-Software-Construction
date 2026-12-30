package edu.hitsz.aircraft;

import android.graphics.Bitmap;

public class EliteEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(float locationX, float locationY, Bitmap enemyBitmap) {
        return new EliteEnemy(locationX, locationY, 5, 60, enemyBitmap.getWidth(), enemyBitmap.getHeight());
    }
}
