package edu.hitsz.supply;

public class BloodSupply extends AbstractSupply {

    private static final int HEAL_AMOUNT = 50;

    public BloodSupply(float locationX, float locationY, float speedX, float speedY, int width, int height) {
        super(locationX, locationY, speedX, speedY, width, height);
    }

    public int getHealAmount() {
        return HEAL_AMOUNT;
    }
}
