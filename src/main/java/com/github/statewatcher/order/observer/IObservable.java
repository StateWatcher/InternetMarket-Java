package com.github.statewatcher.order.observer;

public interface IObservable {
    void subscribe(IObserver observer);

    void unsubscribe(IObserver observer);

    void notifyObservers(OrderEvent event);
}
