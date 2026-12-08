package com.github.statewatcher;

import com.github.statewatcher.demo.WarehouseDemo;
import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.logging.ILogFormatter;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.logging.formatter.CsvFormatter;
import com.github.statewatcher.logging.formatter.FormatterFactory;
import com.github.statewatcher.logging.formatter.TextFormatter;
import com.github.statewatcher.logging.logger.FileLogger;
import com.github.statewatcher.logging.logger.NullLogger;
import com.github.statewatcher.logging.proxy.LoggingProxy;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderItem;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.delivery.*;
import com.github.statewatcher.order.discount.CashbackDiscount;
import com.github.statewatcher.order.discount.FreeDeliveryDiscount;
import com.github.statewatcher.order.discount.GiftDiscount;
import com.github.statewatcher.order.discount.PercentDiscount;
import com.github.statewatcher.order.io.OrderParser;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.product.Product;
import com.github.statewatcher.shop.chain.CommandProcessor;
import com.github.statewatcher.shop.chain.InvalidCommandArgumentsException;
import com.github.statewatcher.shop.chain.UnknownCommandException;
import com.github.statewatcher.shop.facade.ShopFacade;
import com.github.statewatcher.warehouse.Warehouse;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

public class Main {
    private static final ProductFactory PHONES = new SmartphoneFactory();
    private static final ProductFactory TSHIRTS = new TShirtFactory();
    private static final ProductFactory JACKETS = new JacketFactory();
    private static final ProductFactory MILK = new MilkFactory();

    public static void main(String[] args) {
        title("ЛР1: Демонстрация склада, фабрик, копирования и итератора");
        WarehouseDemo.runAll();

        scenarioCreateOrderAndPercentDiscount();
        scenarioDeliveryAndProxy();
        scenarioStatusAndObserver();
        scenarioSeveralDiscounts();
        scenarioCancelAndLimits();
        scenarioNamedOperationsAndCopy();

        scenarioLab3StockAndReservation();
        scenarioLab3FixedPricePaymentCancel();
        scenarioLab3DeliveryProxyAndErrors();

        scenarioLab4ConsoleTextLogging();
        scenarioLab4FileJsonLogging();
        scenarioLab4ErrorsAndNullLogger();
        scenarioLab4DynamicFormatSwitch();
        scenarioLab4ResourcesEscapingAndCopyIndependence();

        boolean runCli = true;
        for (String arg : args) {
            if ("--no-cli".equalsIgnoreCase(arg)) {
                runCli = false;
                break;
            }
        }
        if (runCli) {
            runInteractiveCli();
        }
    }

    private static void scenarioCreateOrderAndPercentDiscount() {
        title("ЛР2. Сценарий 1. Создание заказа и процентная скидка");
        OrderManager manager = new OrderManager();
        Order order = manager.createOrder("Иван", List.of(phoneItem(1)));
        order.addItem(milkItem(2));
        System.out.println(order);
        check("цена товаров = 79990 + 2 * 99 = 80188", money(order.getItemsPrice(), "80188"));
        check("вес заказа = 0.2 + 2 * 1.0 = 2.2 кг", Math.abs(order.getTotalWeight() - 2.2) < 1e-9);
        check("у менеджера 1 клиент", manager.getCustomerCount() == 1);
        check("у Ивана 1 активный заказ", manager.getActiveOrderCount("Иван") == 1);
        check("findById находит заказ", manager.findById(order.getId()).isPresent());

        BigDecimal newTotal = order.applyDiscount(new PercentDiscount());
        System.out.println("order.applyDiscount(new PercentDiscount()) -> " + newTotal);
        check("скидка 10%: 80188 * 0.9 = 72169.20", money(newTotal, "72169.20"));
        expectThrows("после скидки состав заказа менять нельзя", IllegalStateException.class,
                () -> order.addItem(milkItem(1)));
        expectThrows("getItems() возвращает неизменяемый список", UnsupportedOperationException.class,
                () -> order.getItems().clear());
        expectThrows("менять цену заказа можно только изнутри скидки", IllegalStateException.class,
                () -> order.setItemsPrice(BigDecimal.ZERO));
    }

    private static void scenarioDeliveryAndProxy() {
        title("ЛР2. Сценарий 2. Доставка и DeliveryProxy (кеш и инвалидация)");
        Order heavy = new Order("Пётр", List.of(milkItem(15)));
        System.out.println("Заказ весом " + heavy.getTotalWeight() + " кг, сравнение стратегий доставки:");
        Delivery[] strategies = {new CourierDelivery(), new PickupDelivery(), new PostDelivery()};
        for (Delivery strategy : strategies) {
            System.out.printf("  %-16s стоимость %-4s срок %-10s доступна: %s%n",
                    strategy.getClass().getSimpleName(), strategy.getCost(heavy),
                    strategy.getEstimatedTime(), strategy.isAvailable(heavy));
        }

        DeliveryProxy post = new DeliveryProxy(new PostDelivery());
        check("почта (до 10 кг) недоступна для 15 кг", !post.isAvailable(heavy));
        expectThrows("прокси не называет цену недоступного способа", IllegalStateException.class,
                () -> post.getCost(heavy));
        expectThrows("post.assignTo(order) для 15 кг отклонён", IllegalStateException.class,
                () -> post.assignTo(heavy));
        check("после отказа у заказа нет доставки", heavy.getDelivery() == null);

        DeliveryProxy courier = new DeliveryProxy(new CourierDelivery());
        courier.assignTo(heavy);
        check("курьер назначен через assignTo", heavy.getDelivery() == courier);
        check("стоимость доставки курьером 500", money(heavy.getDeliveryCost(), "500"));
        check("повторный getCost из кеша даёт ту же сумму", money(courier.getCost(heavy), "500"));
        check("итого = 15 * 99 + 500 = 1985", money(heavy.getTotalPrice(), "1985"));

        heavy.addItem(milkItem(10));
        expectThrows("после роста веса до 25 кг старый кеш не используется, курьер недоступен",
                IllegalStateException.class, () -> courier.getCost(heavy));

        Order veryHeavy = new Order("Пётр", List.of(milkItem(30)));
        Delivery pickup = new DeliveryProxy(new PickupDelivery());
        check("курьер (до 20 кг) недоступен для 30 кг", !courier.isAvailable(veryHeavy));
        pickup.assignTo(veryHeavy);
        check("самовывоз без ограничений по весу, бесплатно", money(veryHeavy.getDeliveryCost(), "0"));
        check("пустой заказ прокси не доставляет", !pickup.isAvailable(new Order("Пётр", List.of())));
    }

    private static void scenarioStatusAndObserver() {
        title("ЛР2. Сценарий 3. Смена статуса, Observer и оборот");
        OrderManager manager = new OrderManager();
        Order first = manager.createOrder("Иван", List.of(tshirtItem(2)));
        Order second = manager.createOrder("Мария", List.of(jacketItem(1)));

        List<String> received = new ArrayList<>();
        IObserver logger = event -> {
            received.add(event.getOldStatus() + " -> " + event.getNewStatus());
            System.out.println("  наблюдатель получил: " + event);
        };
        first.subscribe(logger);

        manager.updateStatus(first.getId(), OrderStatus.PAID);
        check("оборот после оплаты первого заказа = 2980", money(manager.getTurnover(), "2980"));
        check("наблюдатель получил событие PENDING -> PAID", received.equals(List.of("PENDING -> PAID")));

        second.setStatus(OrderStatus.PAID);
        check("оплата напрямую через order.setStatus тоже попала в оборот: 2980 + 12990 = 15970",
                money(manager.getTurnover(), "15970"));

        first.unsubscribe(logger);
        manager.updateStatus(first.getId(), OrderStatus.SHIPPED);
        check("после отписки наблюдатель событий не получает", received.size() == 1);
        check("SHIPPED не меняет оборот", money(manager.getTurnover(), "15970"));

        expectThrows("недопустимый переход SHIPPED -> PENDING", IllegalStateException.class,
                () -> first.setStatus(OrderStatus.PENDING));
        expectThrows("оплаченный заказ нельзя изменить скидкой", IllegalStateException.class,
                () -> second.applyDiscount(new PercentDiscount()));
        expectThrows("неизвестный id заказа", IllegalArgumentException.class,
                () -> manager.updateStatus(999, OrderStatus.PAID));
    }

    private static void scenarioSeveralDiscounts() {
        title("ЛР2. Сценарий 4. Несколько скидок на один заказ");
        Order order = new Order("Ольга", List.of(tshirtItem(2), jacketItem(1)));
        new DeliveryProxy(new CourierDelivery()).assignTo(order);
        System.out.println("До скидок:");
        System.out.println(order);
        check("до скидок: 2 * 1490 + 12990 + 500 = 16470", money(order.getTotalPrice(), "16470"));

        GiftDiscount gift = new GiftDiscount();
        order.applyDiscount(new PercentDiscount());
        order.applyDiscount(new FreeDeliveryDiscount());
        order.applyDiscount(gift);
        CashbackDiscount cashback = new CashbackDiscount();
        order.applyDiscount(cashback);
        System.out.println("После скидок 10%, бесплатной доставки, подарка и кэшбэка 5%:");
        System.out.println(order);

        check("товары: 15970 * 0.9 = 14373.00", money(order.getItemsPrice(), "14373.00"));
        check("доставка обнулена", money(order.getDeliveryCost(), "0"));
        check("подарок добавлен бесплатно: позиций 3, последняя стоит 0",
                order.getItems().size() == 3 && money(order.getItems().get(2).unitPrice().getValue(), "0"));
        check("кэшбэк 5% от 14373.00 = 718.65", money(order.getBonusAmount(), "718.65"));
        check("итого = 14373.00", money(order.getTotalPrice(), "14373.00"));
        check("в истории 4 скидки", order.getDiscounts().size() == 4);
        expectThrows("ту же скидку нельзя применить дважды", IllegalStateException.class,
                () -> order.applyDiscount(cashback));
    }

    private static void scenarioCancelAndLimits() {
        title("ЛР2. Сценарий 5. Отмена заказа, лимит активных заказов, статистика клиентов");
        OrderManager manager = new OrderManager(2);
        Order first = manager.createOrder("Анна", List.of(tshirtItem(1)));
        Order second = manager.createOrder("Анна", List.of(milkItem(1)));
        manager.createOrder("Борис", List.of(milkItem(1)));
        expectThrows("третий активный заказ Анны отклонён", IllegalStateException.class,
                () -> manager.createOrder("Анна", List.of(milkItem(1))));

        manager.updateStatus(second.getId(), OrderStatus.CANCELLED);
        check("после отмены у Анны 1 активный заказ", manager.getActiveOrderCount("Анна") == 1);
        check("отмена неоплаченного заказа не трогает оборот", money(manager.getTurnover(), "0"));
        Order third = manager.createOrder("Анна", List.of(milkItem(1)));
        check("освободившийся слот позволил создать новый заказ", third.getStatus() == OrderStatus.PENDING);

        manager.updateStatus(first.getId(), OrderStatus.PAID);
        manager.updateStatus(first.getId(), OrderStatus.SHIPPED);
        expectThrows("отправленный заказ отменить нельзя", IllegalStateException.class,
                () -> manager.updateStatus(first.getId(), OrderStatus.CANCELLED));
        manager.updateStatus(first.getId(), OrderStatus.DELIVERED);
        check("доставка тоже освобождает слот: у Анны 1 активный заказ", manager.getActiveOrderCount("Анна") == 1);
        check("оборот = 1490", money(manager.getTurnover(), "1490"));
        check("уникальных клиентов 2", manager.getCustomerCount() == 2);
    }

    private static void scenarioNamedOperationsAndCopy() {
        title("ЛР2. Сценарий 6. Парсер, копирование и фиксация цены строки заказа");
        Order a = OrderParser.parse("Иван;smartphone,Смартфон Pixel 9,79990,1,0.2;milk,Молоко 3.2%,99,2,1.0");
        check("парсер прочитал 2 позиции на 80188", a.getItems().size() == 2 && money(a.getItemsPrice(), "80188"));
        expectThrows("парсер отвергает неизвестный тип товара", IllegalArgumentException.class,
                () -> OrderParser.parse("Иван;tv,Телевизор,1000,1,5"));

        Order copy = a.deepCopy();
        check("deepCopy() даёт новый заказ с другим id", copy != a && !copy.equals(a));
        a.getItems().get(0).product().setPrice(BigDecimal.ONE);
        check("смена цены в карточке Product не меняет зафиксированную цену в OrderItem",
                money(a.getItems().get(0).unitPrice().getValue(), "79990"));
    }

    private static void scenarioLab3StockAndReservation() {
        title("ЛР3. Сценарий 1. Управление складом, резерв и защита остатков через Команды/Цепочку/Фасад/Посредник");
        try (ShopFacade facade = silentShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);

            System.out.println(processor.process("add smartphone \"Учебный телефон\" 1000.00 0.2 3"));
            System.out.println(processor.process("add milk \"Молоко 3.2%\" 100.00 1.0 10"));
            Product phone = facade.getMainWarehouse().iterator().next();
            int phoneId = phone.getId();

            System.out.println(processor.process("products"));

            System.out.println(processor.process("order \"Покупатель 1\" " + phoneId + ":2 courier percent"));
            check("доступный остаток телефона стал 1 (всего 3, резерв 2)",
                    facade.getMainWarehouse().getQuantityOf(phoneId) == 3
                            && facade.getMainWarehouse().getReservedQuantity(phoneId) == 2
                            && facade.getMainWarehouse().getAvailableQuantity(phoneId) == 1);

            Order firstOrder = facade.getOrders().get(0);
            check("создание заказа оставляет его в PENDING (не оплачивает и не отправляет)",
                    firstOrder.getStatus() == OrderStatus.PENDING);

            expectThrows("второй заказ на 2 телефона отклонён (доступно только 1)", IllegalStateException.class,
                    () -> processor.process("order \"Покупатель 2\" " + phoneId + ":2 pickup"));
            check("после отказа остатки и резерв первого заказа не испорчены",
                    facade.getMainWarehouse().getReservedQuantity(phoneId) == 2
                            && facade.getOrders().size() == 1);

            expectThrows("нельзя удалить товар с активным резервом", IllegalStateException.class,
                    () -> processor.process("remove " + phoneId));
            expectThrows("нельзя уменьшить остаток ниже резерва", IllegalStateException.class,
                    () -> processor.process("qty " + phoneId + " -2"));

            System.out.println(processor.process("transfer " + phoneId + " main secondary 1"));
            check("перенесена 1 доступная штука на secondary, резерв 2 остался на main",
                    facade.getMainWarehouse().getQuantityOf(phoneId) == 2
                            && facade.getWarehouse(ShopFacade.SECONDARY_WAREHOUSE).getQuantityOf(phoneId) == 1);
        }
    }

    private static void scenarioLab3FixedPricePaymentCancel() {
        title("ЛР3. Сценарий 2. Фиксация цены, повтор оплаты и однократная отмена до отправки");
        try (ShopFacade facade = silentShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);

            processor.process("add laptop Ноутбук 50000.00 1.5 5");
            int laptopId = facade.getMainWarehouse().iterator().next().getId();

            processor.process("order Иван " + laptopId + ":2 courier");
            Order order1 = facade.getOrders().get(0);
            BigDecimal totalBeforePriceChange = order1.getTotalPrice();

            System.out.println(processor.process("price " + laptopId + " 65000.00"));
            check("изменение цены в каталоге не меняет сумму уже созданного заказа",
                    order1.getTotalPrice().compareTo(totalBeforePriceChange) == 0);

            System.out.println(processor.process("pay " + order1.getId()));
            BigDecimal turnoverAfterFirstPay = facade.getOrderManager().getTurnover();
            check("оборот после оплаты = 100500.00", money(turnoverAfterFirstPay, "100500.00"));

            expectThrows("повторная оплата отклонена", IllegalStateException.class,
                    () -> processor.process("pay " + order1.getId()));
            check("повторная оплата не удваивает оборот и не меняет доступный остаток",
                    facade.getOrderManager().getTurnover().compareTo(turnoverAfterFirstPay) == 0
                            && facade.getMainWarehouse().getAvailableQuantity(laptopId) == 3);

            System.out.println(processor.process("ship " + order1.getId()));
            check("после отправки списано со склада: физический остаток 3, резерв 0",
                    facade.getMainWarehouse().getQuantityOf(laptopId) == 3
                            && facade.getMainWarehouse().getReservedQuantity(laptopId) == 0);
            System.out.println(processor.process("deliver " + order1.getId()));

            processor.process("order Мария " + laptopId + ":1 pickup");
            Order order2 = facade.getOrders().get(1);
            processor.process("pay " + order2.getId());
            check("перед отменой оплаченного заказа доступно 2, оборот 165500",
                    facade.getMainWarehouse().getAvailableQuantity(laptopId) == 2
                            && money(facade.getOrderManager().getTurnover(), "165500.00"));

            System.out.println(processor.process("cancel " + order2.getId()));
            check("отмена оплаченного заказа возвращает доступность и вычитает возврат из оборота",
                    facade.getMainWarehouse().getAvailableQuantity(laptopId) == 3
                            && money(facade.getOrderManager().getTurnover(), "100500.00"));
            expectThrows("повторная отмена не меняет остаток второй раз", IllegalStateException.class,
                    () -> processor.process("cancel " + order2.getId()));
            check("после повторной отмены доступность осталась 3",
                    facade.getMainWarehouse().getAvailableQuantity(laptopId) == 3);

            System.out.println(processor.process("stats"));
        }
    }

    private static void scenarioLab3DeliveryProxyAndErrors() {
        title("ЛР3. Сценарий 3. DeliveryProxy, ошибки ввода и откат многопозиционного заказа");
        try (ShopFacade facade = silentShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);

            processor.process("add milk Молоко 100.00 1.0 20");
            processor.process("add bread Хлеб 50.00 0.5 2");
            List<Product> products = new ArrayList<>();
            facade.getMainWarehouse().forEach(products::add);
            int milkId = products.get(0).getId();
            int breadId = products.get(1).getId();

            expectThrows("почта (до 10 кг) недоступна для 15 кг молока", IllegalStateException.class,
                    () -> processor.process("order Пётр " + milkId + ":15 post"));
            check("отказ доставки не оставил резерв на складе и не создал заказ",
                    facade.getMainWarehouse().getReservedQuantity(milkId) == 0 && facade.getOrders().isEmpty());

            expectThrows("неизвестная команда распознана отдельно", UnknownCommandException.class,
                    () -> processor.process("fly to mars"));
            expectThrows("неверные аргументы известной команды распознаны отдельно", InvalidCommandArgumentsException.class,
                    () -> processor.process("price abc 100"));
            expectThrows("отсутствующий ID товара даёт понятную ошибку", IllegalArgumentException.class,
                    () -> processor.process("price 9999 100"));

            expectThrows("ошибка во второй позиции многопозиционного заказа (хлеба нужно 5, а есть 2)",
                    IllegalStateException.class,
                    () -> processor.process("order Ольга " + milkId + ":3," + breadId + ":5 courier"));
            check("после ошибки во второй позиции первая позиция (молоко) не осталась в резерве",
                    facade.getMainWarehouse().getReservedQuantity(milkId) == 0
                            && facade.getMainWarehouse().getReservedQuantity(breadId) == 0
                            && facade.getOrders().isEmpty());
        }
    }

    private static void scenarioLab4ConsoleTextLogging() {
        title("ЛР4. Сценарий 1. Логирование в консоль в текстовом формате");
        try (ShopFacade facade = new ShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);
            System.out.println(processor.process("set_logger console"));
            System.out.println(processor.process("set_format text"));
            processor.process("add smartphone Smartphone 100.00 0.2 2");
            int phoneId = facade.getMainWarehouse().iterator().next().getId();
            processor.process("order Иван " + phoneId + ":1 pickup");
            check("создан товар и заказ с логированием в консоль (text)",
                    facade.getOrders().size() == 1
                            && facade.getLoggingProxy().getCurrentFormatter() instanceof TextFormatter);
        }
    }

    private static void scenarioLab4FileJsonLogging() {
        title("ЛР4. Сценарий 2. Логирование в файл в формате JSON и закрытие старого FileLogger");
        Path logFile = Path.of("logs", "demo-logs.json");
        try {
            Files.deleteIfExists(logFile);
            FileLogger fileLoggerRef;
            try (ShopFacade facade = silentShopFacade()) {
                CommandProcessor processor = new CommandProcessor(facade);
                processor.process("add laptop Laptop 999.99 1.5 3");
                int laptopId = facade.getMainWarehouse().iterator().next().getId();

                System.out.println(processor.process("set_logger file " + logFile));
                System.out.println(processor.process("set_format json"));
                fileLoggerRef = (FileLogger) facade.getLoggingProxy().getCurrentLogger();

                processor.process("price " + laptopId + " 850.00");
                processor.process("set_logger console");

                check("при переключении на console старый FileLogger закрыт", fileLoggerRef.isClosed());
                expectThrows("после закрытия запись в старый FileLogger запрещена",
                        IllegalStateException.class,
                        () -> fileLoggerRef.log(new LogEvent(LogLevel.INFO, LogSource.USER, "after close")));
            }

            List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
            System.out.println("  Содержимое " + logFile + ":");
            for (String line : lines) {
                System.out.println("    " + line);
            }
            check("в файл записаны 2 JSON-строки (USER и PRICE)", lines.size() == 2);
            JsonObject first = JsonParser.parseString(lines.get(0)).getAsJsonObject();
            JsonObject second = JsonParser.parseString(lines.get(1)).getAsJsonObject();
            check("первая JSON-запись — USER с командой price",
                    "USER".equals(first.get("source").getAsString())
                            && "INFO".equals(first.get("level").getAsString()));
            check("вторая JSON-запись — PRICE со старой и новой ценой",
                    "PRICE".equals(second.get("source").getAsString())
                            && second.get("message").getAsString().contains("999.99 -> 850.00"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void scenarioLab4ErrorsAndNullLogger() {
        title("ЛР4. Сценарий 3. Логирование ошибки и отключение логирования (NullLogger)");
        try (ShopFacade facade = new ShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);
            processor.process("set_logger console");
            processor.process("set_format text");
            processor.process("add smartphone Smartphone 500.00 0.2 3");
            int phoneId = facade.getMainWarehouse().iterator().next().getId();
            processor.process("order Анна " + phoneId + ":1 courier");
            int orderId = facade.getOrders().get(0).getId();

            expectThrows("отгрузка неоплаченного заказа логирует ERROR", IllegalStateException.class,
                    () -> processor.process("ship " + orderId));

            System.out.println(processor.process("set_logger null"));
            check("текущий логгер переключён на NullLogger",
                    facade.getLoggingProxy().getCurrentLogger() instanceof NullLogger);
            System.out.println(processor.process("cancel " + orderId));
            check("при NullLogger заказ всё равно успешно отменён",
                    facade.getOrders().get(0).getStatus() == OrderStatus.CANCELLED);

            System.out.println(processor.process("set_logger console"));
            System.out.println(processor.process("status"));
        }
    }

    private static void scenarioLab4DynamicFormatSwitch() {
        title("ЛР4. Сценарий 4. Переключение форматов на лету через LoggingProxy (CSV -> Text)");
        try (ShopFacade facade = new ShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);
            processor.process("set_logger null");
            processor.process("add smartphone Smartphone 100.00 0.2 1");
            processor.process("add milk Milk 99.00 1.0 10");
            processor.process("add tshirt TShirt 1490.00 0.15 25");

            processor.process("set_logger console");
            System.out.println(processor.process("set_format csv"));
            check("формат переключён на CsvFormatter",
                    facade.getLoggingProxy().getCurrentFormatter() instanceof CsvFormatter);
            processor.process("warehouse");

            System.out.println(processor.process("set_format text"));
            check("формат переключён обратно на TextFormatter",
                    facade.getLoggingProxy().getCurrentFormatter() instanceof TextFormatter);
            processor.process("warehouse");
        }
    }

    private static void scenarioLab4ResourcesEscapingAndCopyIndependence() {
        title("ЛР4. Сценарий 5. Экранирование, ошибка записи, try-with-resources, toString и глубокое копирование");

        LogEvent tricky = new LogEvent(LogLevel.WARNING, LogSource.USER, "price; \"Laptop\" -> 850\nnext\\line");
        ILogFormatter jsonFmt = FormatterFactory.createFormatter("json");
        ILogFormatter csvFmt = FormatterFactory.createFormatter("csv");

        String jsonOut = jsonFmt.format(tricky);
        JsonObject parsed = JsonParser.parseString(jsonOut).getAsJsonObject();
        check("JsonFormatter корректно экранирует спецсимволы и сохраняет '->'",
                tricky.message().equals(parsed.get("message").getAsString())
                        && jsonOut.contains("->") && !jsonOut.contains("\\u003e"));

        String csvOut = csvFmt.format(tricky);
        check("CsvFormatter заменяет ';' и переводы строк на пробелы (ровно 4 колонки, 1 строка)",
                !csvOut.contains("\n") && !csvOut.contains("\r") && csvOut.split(";", -1).length == 4);

        expectThrows("FormatterFactory отвергает неизвестный формат", IllegalArgumentException.class,
                () -> FormatterFactory.createFormatter("xml"));

        Path invalidDir = Path.of("logs");
        expectThrows("FileLogger бросает UncheckedIOException при попытке открыть директорию как файл",
                UncheckedIOException.class,
                () -> {
                    try (FileLogger ignored = new FileLogger(invalidDir, new TextFormatter())) {
                        ignored.log(new LogEvent(LogLevel.INFO, LogSource.ERROR, "unreachable"));
                    }
                });

        Path tempAutoClose = Path.of("logs", "autoclose-check.log");
        FileLogger[] holder = new FileLogger[1];
        try {
            try (FileLogger logger = new FileLogger(tempAutoClose, new TextFormatter())) {
                holder[0] = logger;
                logger.log(new LogEvent(LogLevel.INFO, LogSource.WAREHOUSE, "before exception"));
                throw new RuntimeException("simulated failure");
            }
        } catch (RuntimeException ignored) {
        }
        check("try-with-resources гарантированно закрыл FileLogger даже при исключении",
                holder[0] != null && holder[0].isClosed());

        Warehouse original = new Warehouse(100);
        Product phone = PHONES.createProduct("Pixel 9", new BigDecimal("79990.00"), 0.2);
        original.addProduct(phone, 5);
        check("toString() для Product и Warehouse информативны",
                phone.toString().contains("Pixel 9") && original.toString().contains("Pixel 9=5"));

        Warehouse referenceCopy = original;
        Warehouse deepCopy = new Warehouse(original);
        Product copiedPhone = deepCopy.iterator().next();
        copiedPhone.setPrice(new BigDecimal("1.00"));
        check("после глубокого копирования изменение вложенного Product в копии не меняет оригинал",
                money(original.iterator().next().getPrice(), "79990.00")
                        && money(copiedPhone.getPrice(), "1.00"));
        referenceCopy.changeQuantity(phone.getId(), -1);
        check("копирование ссылки (referenceCopy) делит изменяемое состояние с оригиналом",
                original.getQuantityOf(phone.getId()) == 4);
    }

    private static ShopFacade silentShopFacade() {
        return new ShopFacade(
                new Warehouse(1000),
                new Warehouse(1000),
                new OrderManager(),
                new LoggingProxy(new NullLogger(), new TextFormatter()));
    }

    private static void runInteractiveCli() {
        try (ShopFacade facade = new ShopFacade()) {
            CommandProcessor processor = new CommandProcessor(facade);
            processor.process("set_logger null");
            processor.process("add smartphone \"Pixel 9\" 79990.00 0.2 5");
            processor.process("add milk \"Молоко 3.2%\" 99.00 1.0 20");
            processor.process("set_logger console");
            System.out.println();
            System.out.println("Консоль магазина. Введите help для списка команд или exit для выхода.");

            Scanner scanner = new Scanner(System.in);
            while (true) {
                System.out.print("> ");
                if (!scanner.hasNextLine()) {
                    break;
                }
                String line = scanner.nextLine().trim();
                if (line.isEmpty()) {
                    continue;
                }
                if ("exit".equalsIgnoreCase(line)) {
                    System.out.println("Работа завершена.");
                    break;
                }
                try {
                    System.out.println(processor.process(line));
                } catch (UnknownCommandException e) {
                    System.out.println("Unknown command: " + e.getMessage());
                } catch (InvalidCommandArgumentsException e) {
                    System.out.println("Invalid arguments: " + e.getMessage());
                } catch (RuntimeException e) {
                    System.out.println("Error: " + e.getMessage());
                }
            }
        }
    }

    private static OrderItem phoneItem(int quantity) {
        return new OrderItem(PHONES.createProduct("Смартфон Pixel 9", new BigDecimal("79990"), 0.2), quantity);
    }

    private static OrderItem tshirtItem(int quantity) {
        return new OrderItem(TSHIRTS.createProduct("Футболка базовая", new BigDecimal("1490"), 0.15), quantity);
    }

    private static OrderItem jacketItem(int quantity) {
        return new OrderItem(JACKETS.createProduct("Зимняя парка", new BigDecimal("12990"), 1.8), quantity);
    }

    private static OrderItem milkItem(int quantity) {
        return new OrderItem(MILK.createProduct("Молоко 3.2%", new BigDecimal("99"), 1.0), quantity);
    }

    private static boolean money(BigDecimal actual, String expected) {
        return actual.compareTo(new BigDecimal(expected)) == 0;
    }

    private static void title(String text) {
        System.out.println();
        System.out.println(text);
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            System.out.println("  [OK]   " + description);
        } else {
            System.out.println("  [FAIL] " + description);
        }
    }

    private static void expectThrows(String description, Class<? extends Exception> expected, Runnable action) {
        try {
            action.run();
            check(description + " (исключение не выброшено)", false);
        } catch (Exception e) {
            boolean matches = expected.isInstance(e);
            check(description + " -> " + e.getClass().getSimpleName() + ": " + e.getMessage(), matches);
        }
    }
}
