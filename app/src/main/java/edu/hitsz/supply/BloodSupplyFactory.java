package edu.hitsz.supply;

public class BloodSupplyFactory implements SupplyFactory {

    @Override
    public AbstractSupply createSupply(float locationX, float locationY) {
        return new BloodSupply(locationX, locationY, 0, 5, 40, 40);
    }
}
