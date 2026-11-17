package com.github.statewatcher.order.observer;

public interface IObserver {
    void onOrderEvent(OrderEvent event);
}
