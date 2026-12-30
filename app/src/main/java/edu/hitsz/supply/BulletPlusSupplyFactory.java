package edu.hitsz.supply;

public class BulletPlusSupplyFactory implements SupplyFactory {

    @Override
    public AbstractSupply createSupply(float locationX, float locationY) {
        return new BulletPlusSupply(locationX, locationY, 0, 5, 40, 40);
    }
}
