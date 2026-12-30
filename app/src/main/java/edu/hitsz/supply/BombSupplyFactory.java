package edu.hitsz.supply;

public class BombSupplyFactory implements SupplyFactory {

    @Override
    public AbstractSupply createSupply(float locationX, float locationY) {
        return new BombSupply(locationX, locationY, 0, 5, 40, 40);
    }
}
