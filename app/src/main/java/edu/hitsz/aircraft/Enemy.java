package edu.hitsz.aircraft;

import java.util.List;

import edu.hitsz.bullet.BaseBullet;
import edu.hitsz.supply.AbstractSupply;

public interface Enemy {
    void forward();

    List<BaseBullet> shoot();

    boolean notValid();

    void vanish();

    float getLocationX();

    float getLocationY();

    List<AbstractSupply> onCrash();
}
