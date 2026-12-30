package edu.hitsz.aircraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.supply.AbstractSupply;
import edu.hitsz.supply.BloodSupplyFactory;
import edu.hitsz.supply.BombSupplyFactory;
import edu.hitsz.supply.BulletPlusSupplyFactory;
import edu.hitsz.supply.FireSupplyFactory;
import edu.hitsz.supply.SupplyFactory;

public class BossEnemy extends AbstractAircraft implements Enemy {

    private static final Random RANDOM = new Random();
    private static final int[] SPEED_X_CANDIDATES = {-5, -4, -3, 3, 4, 5};
    private static final SupplyFactory FIRE_SUPPLY_FACTORY = new FireSupplyFactory();
    private static final SupplyFactory BOMB_SUPPLY_FACTORY = new BombSupplyFactory();
    private static final SupplyFactory BLOOD_SUPPLY_FACTORY = new BloodSupplyFactory();
    private static final SupplyFactory BULLET_PLUS_SUPPLY_FACTORY = new BulletPlusSupplyFactory();

    public BossEnemy(float locationX, float locationY, int hp, int width, int height) {
        super(locationX, locationY, SPEED_X_CANDIDATES[RANDOM.nextInt(SPEED_X_CANDIDATES.length)], 0, hp, width, height);
    }

    @Override
    public void forward() {
        locationX += speedX;
        float halfWidth = width / 2.0f;
        float minX = halfWidth;
        float maxX = AbstractFlyingObject.getScreenWidth() - halfWidth;
        if (locationX <= minX) {
            locationX = minX;
            speedX = Math.abs(speedX);
        } else if (locationX >= maxX) {
            locationX = maxX;
            speedX = -Math.abs(speedX);
        }
        // Keep boss hovering near top like original desktop version.
        locationY = Math.max(height / 2.0f, AbstractFlyingObject.getScreenHeight() * 0.16f);
    }

    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> bullets = new ArrayList<>();
        float centerX = locationX;
        float centerY = locationY + height / 2.0f;
        int bulletCount = 16;
        float speed = 8.0f;
        int power = 20;
        for (int i = 0; i < bulletCount; i++) {
            double angle = 2.0 * Math.PI * i / bulletCount;
            float vx = (float) (Math.cos(angle) * speed);
            float vy = (float) (Math.sin(angle) * speed);
            bullets.add(new EnemyBullet(centerX, centerY, vx, vy, power, 20, 40));
        }
        return bullets;
    }

    @Override
    public List<AbstractSupply> onCrash() {
        List<AbstractSupply> supplies = new ArrayList<>();

        double rand = Math.random();
        if (rand < 0.05) {
            return supplies;
        }
        if (rand < 0.25) {
            supplies.add(BLOOD_SUPPLY_FACTORY.createSupply(locationX - 45, locationY));
            supplies.add(FIRE_SUPPLY_FACTORY.createSupply(locationX - 15, locationY));
            supplies.add(BULLET_PLUS_SUPPLY_FACTORY.createSupply(locationX + 15, locationY));
            supplies.add(BOMB_SUPPLY_FACTORY.createSupply(locationX + 45, locationY));
            return supplies;
        }
        if (rand < 0.50) {
            supplies.add(createRandomSupply(locationX, locationY));
            return supplies;
        }

        int firstType = RANDOM.nextInt(4);
        supplies.add(createSupplyByType(firstType, locationX - 15, locationY));

        int secondType = RANDOM.nextInt(3);
        if (secondType >= firstType) {
            secondType++;
        }
        supplies.add(createSupplyByType(secondType, locationX + 15, locationY));
        return supplies;
    }

    private AbstractSupply createRandomSupply(float x, float y) {
        return createSupplyByType(RANDOM.nextInt(4), x, y);
    }

    private AbstractSupply createSupplyByType(int type, float x, float y) {
        if (type == 0) {
            return BLOOD_SUPPLY_FACTORY.createSupply(x, y);
        }
        if (type == 1) {
            return FIRE_SUPPLY_FACTORY.createSupply(x, y);
        }
        if (type == 2) {
            return BULLET_PLUS_SUPPLY_FACTORY.createSupply(x, y);
        }
        return BOMB_SUPPLY_FACTORY.createSupply(x, y);
    }
}
