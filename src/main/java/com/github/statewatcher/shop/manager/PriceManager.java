package com.github.statewatcher.shop.manager;

import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.Objects;

public class PriceManager {
    private final ILogger logger;

    public PriceManager(ILogger logger) {
        this.logger = Objects.requireNonNull(logger, "Logger must not be null");
    }

    public Product changePrice(Product product, BigDecimal newPrice) {
        Objects.requireNonNull(product, "Product must not be null");
        Objects.requireNonNull(newPrice, "New price must not be null");
        BigDecimal oldPrice = product.getPrice();
        product.setPrice(newPrice);
        logger.log(new LogEvent(LogLevel.INFO, LogSource.PRICE, product + ": " + oldPrice
                + " -> " + product.getPrice()));
        return product;
    }
}
