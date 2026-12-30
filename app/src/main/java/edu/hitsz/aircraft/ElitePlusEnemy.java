package edu.hitsz.aircraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.supply.AbstractSupply;
import edu.hitsz.supply.BloodSupplyFactory;
import edu.hitsz.supply.BombSupplyFactory;
import edu.hitsz.supply.BulletPlusSupplyFactory;
import edu.hitsz.supply.FireSupplyFactory;
import edu.hitsz.supply.SupplyFactory;

public class ElitePlusEnemy extends AbstractAircraft implements Enemy {

    private static final Random RANDOM = new Random();
    private static final SupplyFactory FIRE_SUPPLY_FACTORY = new FireSupplyFactory();
    private static final SupplyFactory BOMB_SUPPLY_FACTORY = new BombSupplyFactory();
    private static final SupplyFactory BLOOD_SUPPLY_FACTORY = new BloodSupplyFactory();
    private static final SupplyFactory BULLET_PLUS_SUPPLY_FACTORY = new BulletPlusSupplyFactory();

    public ElitePlusEnemy(float locationX, float locationY, float speedY, int hp, int width, int height) {
        super(locationX, locationY, RANDOM.nextInt(7) - 3, speedY, hp, width, height);
    }

    @Override
    public List<BaseBullet> shoot() {
        List<BaseBullet> bullets = new ArrayList<>();
        float bulletY = locationY + height / 2.0f;
        bullets.add(new EnemyBullet(locationX, bulletY, 0, speedY + 7, 10, 20, 40));
        bullets.add(new EnemyBullet(locationX, bulletY, -4, speedY + 7, 10, 20, 40));
        bullets.add(new EnemyBullet(locationX, bulletY, 4, speedY + 7, 10, 20, 40));
        return bullets;
    }

    @Override
    public List<AbstractSupply> onCrash() {
        List<AbstractSupply> supplies = new ArrayList<>();
        double rand = Math.random();
        if (rand < 0.20) {
            supplies.add(FIRE_SUPPLY_FACTORY.createSupply(locationX, locationY));
        } else if (rand < 0.40) {
            supplies.add(BOMB_SUPPLY_FACTORY.createSupply(locationX, locationY));
        } else if (rand < 0.70) {
            supplies.add(BLOOD_SUPPLY_FACTORY.createSupply(locationX, locationY));
        } else if (rand < 0.90) {
            supplies.add(BULLET_PLUS_SUPPLY_FACTORY.createSupply(locationX, locationY));
        }
        return supplies;
    }
}
