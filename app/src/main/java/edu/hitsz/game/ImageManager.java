package edu.hitsz.game;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import edu.hitsz.R;
import edu.hitsz.supply.AbstractSupply;
import edu.hitsz.supply.BloodSupply;
import edu.hitsz.supply.BombSupply;
import edu.hitsz.supply.BulletPlusSupply;
import edu.hitsz.supply.FireSupply;

public class ImageManager {

    public final Bitmap bg;
    public final Bitmap bg2;
    public final Bitmap bg3;
    public final Bitmap hero;
    public final Bitmap mob;
    public final Bitmap elite;
    public final Bitmap elitePlus;
    public final Bitmap boss;
    public final Bitmap heroBullet;
    public final Bitmap enemyBullet;
    public final Bitmap bloodSupply;
    public final Bitmap bombSupply;
    public final Bitmap fireSupply;
    public final Bitmap bulletPlusSupply;

    public ImageManager(Context context) {
        bg = BitmapFactory.decodeResource(context.getResources(), R.drawable.bg);
        bg2 = BitmapFactory.decodeResource(context.getResources(), R.drawable.bg2);
        bg3 = BitmapFactory.decodeResource(context.getResources(), R.drawable.bg3);
        hero = BitmapFactory.decodeResource(context.getResources(), R.drawable.hero);
        mob = BitmapFactory.decodeResource(context.getResources(), R.drawable.mob);
        elite = BitmapFactory.decodeResource(context.getResources(), R.drawable.elite);
        elitePlus = BitmapFactory.decodeResource(context.getResources(), R.drawable.eliteplus);
        boss = BitmapFactory.decodeResource(context.getResources(), R.drawable.boss);
        heroBullet = BitmapFactory.decodeResource(context.getResources(), R.drawable.bullet_hero);
        enemyBullet = BitmapFactory.decodeResource(context.getResources(), R.drawable.bullet_enemy);
        bloodSupply = BitmapFactory.decodeResource(context.getResources(), R.drawable.prop_blood);
        bombSupply = BitmapFactory.decodeResource(context.getResources(), R.drawable.prop_bomb);
        fireSupply = BitmapFactory.decodeResource(context.getResources(), R.drawable.prop_bullet);
        bulletPlusSupply = BitmapFactory.decodeResource(context.getResources(), R.drawable.prop_bulletplus);
    }
    
    /**
     * 根据难度获取对应的背景图片
     * @param difficulty 难度
     * @return 对应的背景图片 Bitmap
     */
    public Bitmap getBackgroundByDifficulty(String difficulty) {
        if (difficulty == null) {
            return bg2; // 默认为普通难度背景
        }
        switch (difficulty) {
            case "easy":
                return bg;  // 简单模式使用 bg.jpg
            case "hard":
                return bg3; // 困难模式使用 bg3.jpg
            case "normal":
            default:
                return bg2; // 普通模式使用 bg2.jpg
        }
    }

    public Bitmap getSupplyBitmap(AbstractSupply supply) {
        if (supply instanceof BloodSupply) {
            return bloodSupply;
        }
        if (supply instanceof BombSupply) {
            return bombSupply;
        }
        if (supply instanceof FireSupply) {
            return fireSupply;
        }
        if (supply instanceof BulletPlusSupply) {
            return bulletPlusSupply;
        }
        return null;
    }
}

