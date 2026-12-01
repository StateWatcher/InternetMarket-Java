package com.github.statewatcher.demo;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.warehouse.Warehouse;

import java.math.BigDecimal;

public class WarehouseDemo {
    public static void main(String[] args) {
        runAll();
    }

    public static void runAll() {
        testAddAndIterator();
        testCopy();
        testTransferFrom();
        testMove();
        testSearchAndRemove();
        testProduct();
    }

    private static void testAddAndIterator() {
        System.out.println("1. Добавление и итератор");
        Warehouse warehouse = new Warehouse(150);
        System.out.println("Пустой склад, лимит 150 шт.:");
        ConsolePrinter.printWarehouse(warehouse);

        String[] keys = {"phone", "laptop", "tshirt", "jacket", "milk", "bread"};
        Product last = null;
        for (String key : keys) {
            last = DemoData.create(key);
            warehouse.addProduct(last, DemoData.defaultQuantity(key));
        }
        System.out.println("Склад после добавления (всего шт.: " + warehouse.getTotalQuantity() + "):");
        ConsolePrinter.printWarehouse(warehouse);

        Product kefir = DemoData.create("kefir");
        try {
            warehouse.addProduct(kefir, DemoData.defaultQuantity("kefir"));
        } catch (IllegalStateException e) {
            System.out.println("addProduct(kefir, 20) -> " + e.getMessage());
        }

        warehouse.removeById(last.getId());
        System.out.println("Удалили хлеб, освободилось место");
        warehouse.addProduct(kefir, DemoData.defaultQuantity("kefir"));
        System.out.println("addProduct(kefir) после удаления:");
        ConsolePrinter.printWarehouse(warehouse);

        for (Product product : warehouse) {
            warehouse.changeQuantity(product.getId(), -1);
        }
        System.out.println("После changeQuantity(-1) у всех товаров:");
        ConsolePrinter.printWarehouse(warehouse);
    }

    private static void testCopy() {
        System.out.println();
        System.out.println("2. Копирование склада");
        Warehouse original = new Warehouse(100);
        original.addProduct(DemoData.create("laptop"), 5);
        original.addProduct(DemoData.create("milk"), 40);

        Warehouse copy = new Warehouse(original);
        for (Product product : copy) {
            copy.changeQuantity(product.getId(), -1);
            product.setPrice(product.getPrice().multiply(BigDecimal.valueOf(2)));
        }

        System.out.println("original:");
        ConsolePrinter.printWarehouse(original);
        System.out.println("copy (кол-во -1, цена x2):");
        ConsolePrinter.printWarehouse(copy);
    }

    private static void testTransferFrom() {
        System.out.println();
        System.out.println("3. transferFrom");
        Warehouse source = new Warehouse(100);
        Product jacket = DemoData.create("jacket");
        source.addProduct(jacket, 8);
        source.addProduct(DemoData.create("tshirt"), 50);

        Warehouse target = new Warehouse(100);
        Product bread = DemoData.create("bread");
        target.addProduct(bread, 30);

        System.out.println("source:");
        ConsolePrinter.printWarehouse(source);
        System.out.println("target:");
        ConsolePrinter.printWarehouse(target);

        target.transferFrom(source);

        System.out.println("source после transferFrom:");
        ConsolePrinter.printWarehouse(source);
        System.out.println("target после transferFrom:");
        ConsolePrinter.printWarehouse(target);
        System.out.println("лимит target не изменился: " + target.getMaxSize());

        source.addProduct(DemoData.create("milk"), 10);
        System.out.println("source после addProduct(milk, 10):");
        ConsolePrinter.printWarehouse(source);

        Warehouse small = new Warehouse(15);
        Product phone = DemoData.create("phone");
        small.addProduct(phone, 10);
        try {
            small.transferFrom(target);
        } catch (IllegalStateException e) {
            System.out.println("small.transferFrom(target) -> " + e.getMessage());
        }
        System.out.println("small не изменился:");
        ConsolePrinter.printWarehouse(small);
    }

    private static void testMove() {
        System.out.println();
        System.out.println("4. Перемещение склада (moveFrom)");
        Warehouse source = new Warehouse(50);
        Product laptop = DemoData.create("laptop");
        source.addProduct(laptop, 5);
        source.addProduct(DemoData.create("bread"), 30);
        System.out.println("source, лимит " + source.getMaxSize() + ":");
        ConsolePrinter.printWarehouse(source);

        Warehouse moved = Warehouse.moveFrom(source);

        System.out.println("moved, лимит " + moved.getMaxSize() + ":");
        ConsolePrinter.printWarehouse(moved);
        System.out.println("source после перемещения:");
        ConsolePrinter.printWarehouse(source);
        System.out.println("тот же объект, а не копия: " + (moved.findById(laptop.getId()).orElse(null) == laptop));
    }

    private static void testSearchAndRemove() {
        System.out.println();
        System.out.println("5. Поиск и удаление");
        Warehouse warehouse = new Warehouse(200);
        Product phone = DemoData.create("phone");
        Product milk = DemoData.create("milk");
        warehouse.addProduct(phone, 10);
        warehouse.addProduct(milk, 40);
        warehouse.addProduct(DemoData.create("bread"), 30);
        warehouse.addProduct(DemoData.create("tshirt"), 50);
        ConsolePrinter.printWarehouse(warehouse);

        System.out.println("findById(" + phone.getId() + "):");
        ConsolePrinter.printProduct(warehouse.findById(phone.getId()).orElse(null));
        System.out.println("findById(999):");
        ConsolePrinter.printProduct(warehouse.findById(999).orElse(null));
        System.out.println("findByCategory(FOOD):");
        ConsolePrinter.printList(warehouse.findByCategory(Category.FOOD));
        System.out.println("findByPrice(1490):");
        ConsolePrinter.printList(warehouse.findByPrice(new BigDecimal("1490")));
        System.out.println("findByPrice(50, 2000):");
        ConsolePrinter.printList(warehouse.findByPrice(new BigDecimal("50"), new BigDecimal("2000")));

        System.out.println("removeById(" + milk.getId() + "): " + warehouse.removeById(milk.getId()));
        System.out.println("removeById(999): " + warehouse.removeById(999));
        System.out.println("После удаления:");
        ConsolePrinter.printWarehouse(warehouse);
    }

    private static void testProduct() {
        System.out.println();
        System.out.println("6. Перенос товара и изменение остатка/цены");
        Warehouse moscow = new Warehouse(100);
        Warehouse kazan = new Warehouse(10);
        Product phone = DemoData.create("phone");
        Product laptop = DemoData.create("laptop");
        moscow.addProduct(phone, 10);
        moscow.addProduct(laptop, 5);

        moscow.transferProductTo(phone.getId(), kazan);
        System.out.println("Москва:");
        ConsolePrinter.printWarehouse(moscow);
        System.out.println("Казань:");
        ConsolePrinter.printWarehouse(kazan);

        try {
            moscow.transferProductTo(laptop.getId(), kazan);
        } catch (IllegalStateException e) {
            System.out.println("transferProductTo(laptop, kazan) -> " + e.getMessage());
        }

        kazan.changeQuantity(phone.getId(), -3);
        try {
            kazan.changeQuantity(phone.getId(), -1000);
        } catch (IllegalArgumentException e) {
            System.out.println("changeQuantity(-1000) -> " + e.getMessage());
        }

        phone.setPrice(new BigDecimal("69990"));
        try {
            phone.setPrice(new BigDecimal("-1"));
        } catch (IllegalArgumentException e) {
            System.out.println("setPrice(-1) -> " + e.getMessage());
        }

        System.out.println("Казань после изменений:");
        ConsolePrinter.printWarehouse(kazan);
    }
}
