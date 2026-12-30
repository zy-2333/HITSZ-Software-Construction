package edu.hitsz.aircraft;

import android.os.SystemClock;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.HeroBullet;

public class HeroAircraft extends AbstractAircraft {

    private static final long FIRE_ENHANCE_DURATION_MS = 15000L;
    private static final long SUPER_FIRE_ENHANCE_DURATION_MS = 10000L;

    private long fireEnhanceUntilMs = 0L;
    private long superFireEnhanceUntilMs = 0L;

    public HeroAircraft(float locationX, float locationY, int hp, int width, int height) {
        super(locationX, locationY, 0, 0, hp, width, height);
    }

    @Override
    public List<BaseBullet> shoot() {
        long now = SystemClock.uptimeMillis();
        if (now < superFireEnhanceUntilMs) {
            return shootCircle();
        }
        if (now < fireEnhanceUntilMs) {
            return shootScatter();
        }
        return shootDirect();
    }

    public void activateFireEnhancement() {
        long now = SystemClock.uptimeMillis();
        fireEnhanceUntilMs = Math.max(fireEnhanceUntilMs, now) + FIRE_ENHANCE_DURATION_MS;
    }

    public void activateSuperFireEnhancement() {
        long now = SystemClock.uptimeMillis();
        superFireEnhanceUntilMs = Math.max(superFireEnhanceUntilMs, now) + SUPER_FIRE_ENHANCE_DURATION_MS;
    }

    public void increaseHp(int increase) {
        hp = Math.min(maxHp, hp + increase);
    }

    private List<BaseBullet> shootDirect() {
        List<BaseBullet> bullets = new ArrayList<>();
        bullets.add(new HeroBullet(locationX, locationY - height / 2.0f, 0, -20, 30, 20, 40));
        return bullets;
    }

    private List<BaseBullet> shootScatter() {
        List<BaseBullet> bullets = new ArrayList<>();
        float bulletY = locationY - height / 2.0f;
        bullets.add(new HeroBullet(locationX, bulletY, -5, -19, 30, 20, 40));
        bullets.add(new HeroBullet(locationX, bulletY, 0, -20, 30, 20, 40));
        bullets.add(new HeroBullet(locationX, bulletY, 5, -19, 30, 20, 40));
        return bullets;
    }

    private List<BaseBullet> shootCircle() {
        List<BaseBullet> bullets = new ArrayList<>();
        float bulletY = locationY - height / 2.0f;
        int bulletCount = 20;
        float speed = 14.0f;
        for (int i = 0; i < bulletCount; i++) {
            double angle = 2.0 * Math.PI * i / bulletCount;
            float vx = (float) (Math.cos(angle) * speed);
            float vy = (float) (Math.sin(angle) * speed);
            bullets.add(new HeroBullet(locationX, bulletY, vx, vy, 30, 20, 40));
        }
        return bullets;
    }
}

