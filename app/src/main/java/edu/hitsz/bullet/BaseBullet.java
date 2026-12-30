package edu.hitsz.bullet;

import edu.hitsz.basic.AbstractFlyingObject;

public abstract class BaseBullet extends AbstractFlyingObject {

    private final int power;

    public BaseBullet(float locationX, float locationY, float speedX, float speedY, int power, int width, int height) {
        super(locationX, locationY, speedX, speedY, width, height);
        this.power = power;
    }

    @Override
    public void forward() {
        super.forward();
        if (locationX <= 0 || locationX >= edu.hitsz.basic.AbstractFlyingObject.getScreenWidth()) {
            vanish();
        }

        if (speedY > 0 && locationY >= edu.hitsz.basic.AbstractFlyingObject.getScreenHeight()) {
            vanish();
        } else if (locationY <= 0) {
            vanish();
        }
    }

    public int getPower() {
        return power;
    }
}

