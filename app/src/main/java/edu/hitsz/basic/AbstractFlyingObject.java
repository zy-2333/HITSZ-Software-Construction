package edu.hitsz.basic;

import edu.hitsz.aircraft.AbstractAircraft;

/**
 * Android version of flyable object.
 */
public abstract class AbstractFlyingObject {

    private static int screenWidth = 480;
    private static int screenHeight = 800;

    protected float locationX;
    protected float locationY;
    protected float speedX;
    protected float speedY;

    protected int width;
    protected int height;

    protected boolean isValid = true;

    public AbstractFlyingObject(float locationX, float locationY, float speedX, float speedY, int width, int height) {
        this.locationX = locationX;
        this.locationY = locationY;
        this.speedX = speedX;
        this.speedY = speedY;
        this.width = width;
        this.height = height;
    }

    public void forward() {
        locationX += speedX;
        locationY += speedY;
        if (locationX <= 0 || locationX >= screenWidth) {
            speedX = -speedX;
        }
    }

    public static void updateScreenBounds(int width, int height) {
        if (width > 0) {
            screenWidth = width;
        }
        if (height > 0) {
            screenHeight = height;
        }
    }

    public static int getScreenWidth() {
        return screenWidth;
    }

    public static int getScreenHeight() {
        return screenHeight;
    }

    public boolean crash(AbstractFlyingObject flyingObject) {
        int factor = this instanceof AbstractAircraft ? 2 : 1;
        int fFactor = flyingObject instanceof AbstractAircraft ? 2 : 1;

        float x = flyingObject.getLocationX();
        float y = flyingObject.getLocationY();
        int fWidth = flyingObject.getWidth();
        int fHeight = flyingObject.getHeight();

        return x + (fWidth + this.getWidth()) / 2.0f > locationX
                && x - (fWidth + this.getWidth()) / 2.0f < locationX
                && y + (fHeight / (float) fFactor + this.getHeight() / (float) factor) / 2.0f > locationY
                && y - (fHeight / (float) fFactor + this.getHeight() / (float) factor) / 2.0f < locationY;
    }

    public float getLocationX() {
        return locationX;
    }

    public float getLocationY() {
        return locationY;
    }

    public void setLocation(float locationX, float locationY) {
        this.locationX = locationX;
        this.locationY = locationY;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public boolean notValid() {
        return !this.isValid;
    }

    public void vanish() {
        isValid = false;
    }
}

