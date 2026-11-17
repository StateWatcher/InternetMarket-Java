package com.github.statewatcher.factory.clothing;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.product.Category;

public abstract class ClothingFactory extends ProductFactory {
    @Override
    protected Category getCategory() {
        return Category.CLOTHING;
    }
}
