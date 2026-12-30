package edu.hitsz.supply;

import edu.hitsz.basic.AbstractFlyingObject;

public abstract class AbstractSupply extends AbstractFlyingObject implements Supply {

    public AbstractSupply(float locationX, float locationY, float speedX, float speedY, int width, int height) {
        super(locationX, locationY, speedX, speedY, width, height);
    }

    @Override
    public void forward() {
        super.forward();
        if (locationY >= getScreenHeight() + height) {
            vanish();
        }
    }
}
