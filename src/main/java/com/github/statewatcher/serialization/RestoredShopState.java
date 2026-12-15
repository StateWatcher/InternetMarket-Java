package com.github.statewatcher.serialization;

import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.shop.mediator.OrderMediator;
import com.github.statewatcher.shop.system.ActiveDiscount;
import com.github.statewatcher.shop.system.ShopSettings;
import com.github.statewatcher.warehouse.Warehouse;

import java.util.Map;

public record RestoredShopState(
        Map<String, Warehouse> warehouses,
        Map<String, Delivery> deliveries,
        OrderManager orderManager,
        OrderMediator orderMediator,
        Map<String, ActiveDiscount> activeDiscounts,
        ShopSettings settings) {
}
