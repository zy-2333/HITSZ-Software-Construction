package edu.hitsz.supply;

public class FireSupplyFactory implements SupplyFactory {

    @Override
    public AbstractSupply createSupply(float locationX, float locationY) {
        return new FireSupply(locationX, locationY, 0, 5, 40, 40);
    }
}
