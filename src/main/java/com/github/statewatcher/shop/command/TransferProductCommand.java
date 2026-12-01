package com.github.statewatcher.shop.command;

import com.github.statewatcher.shop.facade.ShopFacade;

import java.util.Objects;

public class TransferProductCommand implements Command {
    private final ShopFacade facade;
    private final int productId;
    private final String fromWarehouse;
    private final String toWarehouse;
    private final Integer quantity;

    public TransferProductCommand(ShopFacade facade, int productId, String fromWarehouse, String toWarehouse, Integer quantity) {
        this.facade = Objects.requireNonNull(facade, "Facade must not be null");
        this.productId = productId;
        this.fromWarehouse = Objects.requireNonNull(fromWarehouse, "Source warehouse must not be null");
        this.toWarehouse = Objects.requireNonNull(toWarehouse, "Target warehouse must not be null");
        this.quantity = quantity;
    }

    @Override
    public String execute() {
        facade.transferProduct(productId, fromWarehouse, toWarehouse, quantity);
        String amountText = (quantity == null) ? "весь доступный остаток" : quantity + " шт.";
        return "Товар #" + productId + " (" + amountText + ") перенесен со склада "
                + fromWarehouse + " на " + toWarehouse;
    }
}
