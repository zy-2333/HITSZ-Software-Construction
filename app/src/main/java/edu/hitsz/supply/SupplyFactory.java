package edu.hitsz.supply;

public interface SupplyFactory {
    AbstractSupply createSupply(float locationX, float locationY);
}
