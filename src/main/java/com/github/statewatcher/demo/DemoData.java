package com.github.statewatcher.demo;

import com.github.statewatcher.factory.food.BreadFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.electronics.LaptopFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;

public class DemoData {

    public static Product create(String key) {
        return switch (key) {
            case "phone" -> new SmartphoneFactory().createProduct("Смартфон Pixel 9", new BigDecimal("79990"), 0.2);
            case "laptop" -> new LaptopFactory().createProduct("Ноутбук ThinkPad", new BigDecimal("149990"), 1.1);
            case "tshirt" -> new TShirtFactory().createProduct("Футболка базовая", new BigDecimal("1490"), 0.15);
            case "jacket" -> new JacketFactory().createProduct("Зимняя парка", new BigDecimal("12990"), 1.8);
            case "milk" -> new MilkFactory().createProduct("Молоко 3.2%", new BigDecimal("99"), 1.0);
            case "bread" -> new BreadFactory().createProduct("Хлеб ржаной", new BigDecimal("69"), 0.5);
            case "kefir" -> new MilkFactory().createProduct("Кефир 1%", new BigDecimal("89"), 1.0);
            default -> throw new IllegalArgumentException("Нет товара с ключом " + key);
        };
    }

    public static int defaultQuantity(String key) {
        return switch (key) {
            case "phone" -> 10;
            case "laptop" -> 5;
            case "tshirt" -> 50;
            case "jacket" -> 8;
            case "milk" -> 40;
            case "bread" -> 30;
            case "kefir" -> 20;
            default -> throw new IllegalArgumentException("Нет товара с ключом " + key);
        };
    }
}
