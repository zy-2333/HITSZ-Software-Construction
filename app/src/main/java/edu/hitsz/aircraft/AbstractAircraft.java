package edu.hitsz.aircraft;

import java.util.List;

import edu.hitsz.basic.AbstractFlyingObject;
import edu.hitsz.bullet.BaseBullet;

public abstract class AbstractAircraft extends AbstractFlyingObject {

    protected int maxHp;
    protected int hp;

    public AbstractAircraft(float locationX, float locationY, float speedX, float speedY, int hp, int width, int height) {
        super(locationX, locationY, speedX, speedY, width, height);
        this.hp = hp;
        this.maxHp = hp;
    }

    public void decreaseHp(int decrease) {
        hp -= decrease;
        if (hp <= 0) {
            hp = 0;
            vanish();
        }
    }

    public int getHp() {
        return hp;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public void setHp(int hp) {
        this.hp = hp;
        this.maxHp = hp;
    }

    public abstract List<BaseBullet> shoot();
}

