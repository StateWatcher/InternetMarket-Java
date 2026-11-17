package com.github.statewatcher.factory.electronics;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.product.Category;

public abstract class ElectronicsFactory extends ProductFactory {
    @Override
    protected Category getCategory() {
        return Category.ELECTRONICS;
    }
}
