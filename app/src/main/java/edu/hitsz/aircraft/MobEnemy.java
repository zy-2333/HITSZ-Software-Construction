package edu.hitsz.aircraft;

import java.util.ArrayList;
import java.util.List;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.bullet.EnemyBullet;
import edu.hitsz.supply.AbstractSupply;

public class MobEnemy extends AbstractAircraft implements Enemy {

    public MobEnemy(float locationX, float locationY, float speedY, int hp, int width, int height) {
        super(locationX, locationY, 0, speedY, hp, width, height);
    }

    @Override
    public List<BaseBullet> shoot() {
        return new ArrayList<>();
    }

    @Override
    public List<AbstractSupply> onCrash() {
        return new ArrayList<>();
    }
}
