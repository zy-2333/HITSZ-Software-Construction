package edu.hitsz.aircraft;

import android.graphics.Bitmap;

public class ElitePlusEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(float locationX, float locationY, Bitmap enemyBitmap) {
        return new ElitePlusEnemy(locationX, locationY, 5, 90, enemyBitmap.getWidth(), enemyBitmap.getHeight());
    }
}
