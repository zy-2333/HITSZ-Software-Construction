package edu.hitsz.aircraft;

import android.graphics.Bitmap;

public class MobEnemyFactory implements EnemyFactory {

    @Override
    public AbstractAircraft createEnemy(float locationX, float locationY, Bitmap enemyBitmap) {
        return new MobEnemy(locationX, locationY, 6, 30, enemyBitmap.getWidth(), enemyBitmap.getHeight());
    }
}
