package com.github.statewatcher;

import com.github.statewatcher.factory.ProductFactory;
import com.github.statewatcher.factory.clothing.JacketFactory;
import com.github.statewatcher.factory.clothing.TShirtFactory;
import com.github.statewatcher.factory.electronics.SmartphoneFactory;
import com.github.statewatcher.factory.food.MilkFactory;
import com.github.statewatcher.order.Order;
import com.github.statewatcher.order.OrderStatus;
import com.github.statewatcher.order.delivery.CourierDelivery;
import com.github.statewatcher.order.delivery.Delivery;
import com.github.statewatcher.order.delivery.DeliveryProxy;
import com.github.statewatcher.order.delivery.PickupDelivery;
import com.github.statewatcher.order.delivery.PostDelivery;
import com.github.statewatcher.order.discount.CashbackDiscount;
import com.github.statewatcher.order.discount.FreeDeliveryDiscount;
import com.github.statewatcher.order.discount.GiftDiscount;
import com.github.statewatcher.order.discount.PercentDiscount;
import com.github.statewatcher.order.io.OrderParser;
import com.github.statewatcher.order.manager.OrderManager;
import com.github.statewatcher.order.observer.IObserver;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final ProductFactory PHONES = new SmartphoneFactory();
    private static final ProductFactory TSHIRTS = new TShirtFactory();
    private static final ProductFactory JACKETS = new JacketFactory();
    private static final ProductFactory MILK = new MilkFactory();

    private static int checksPassed = 0;
    private static int checksFailed = 0;

    public static void main(String[] args) {
        scenarioCreateOrderAndPercentDiscount();
        scenarioDeliveryAndProxy();
        scenarioStatusAndObserver();
        scenarioSeveralDiscounts();
        scenarioCancelAndLimits();
        scenarioNamedOperationsAndCopy();
        printSummary();
    }

    private static void scenarioCreateOrderAndPercentDiscount() {
        title("Сценарий 1. Создание заказа и процентная скидка (order + discount)");
        OrderManager manager = new OrderManager();
        Order order = manager.createOrder("Иван", List.of(phone(1)));
        order.addItem(milk(2));
        System.out.println(order);
        check("цена товаров = 79990 + 2 * 99 = 80188", money(order.getItemsPrice(), "80188"));
        check("вес заказа = 0.2 + 2 * 1.0 = 2.2 кг", Math.abs(order.getTotalWeight() - 2.2) < 1e-9);
        check("у менеджера 1 клиент", manager.getCustomerCount() == 1);
        check("у Ивана 1 активный заказ", manager.getActiveOrderCount("Иван") == 1);

        BigDecimal newTotal = order.applyDiscount(new PercentDiscount());
        System.out.println("order.applyDiscount(new PercentDiscount()) -> " + newTotal);
        check("скидка 10%: 80188 * 0.9 = 72169.20", money(newTotal, "72169.20"));
        expectThrows("после скидки состав заказа менять нельзя", IllegalStateException.class,
                () -> order.addItem(milk(1)));
        expectThrows("getItems() возвращает неизменяемый список", UnsupportedOperationException.class,
                () -> order.getItems().clear());
        expectThrows("менять цену заказа можно только изнутри скидки", IllegalStateException.class,
                () -> order.setItemsPrice(BigDecimal.ZERO));
    }

    private static void scenarioDeliveryAndProxy() {
        title("Сценарий 2. Выбор доставки (delivery << order) через DeliveryProxy");
        Order heavy = new Order("Пётр", List.of(milk(15)));
        System.out.println("Заказ весом " + heavy.getTotalWeight() + " кг, сравнение стратегий доставки:");
        Delivery[] strategies = {new CourierDelivery(), new PickupDelivery(), new PostDelivery()};
        for (Delivery strategy : strategies) {
            System.out.printf("  %-16s стоимость %-4s срок %-10s доступна: %s%n",
                    strategy.getClass().getSimpleName(), strategy.getCost(heavy),
                    strategy.getEstimatedTime(), strategy.isAvailable(heavy));
        }

        Delivery post = new DeliveryProxy(new PostDelivery());
        check("почта (до 10 кг) недоступна для 15 кг", !post.isAvailable(heavy));
        expectThrows("прокси не называет цену недоступного способа", IllegalStateException.class,
                () -> post.getCost(heavy));
        expectThrows("post.assignTo(order) для 15 кг отклонён", IllegalStateException.class,
                () -> post.assignTo(heavy));
        check("после отказа у заказа нет доставки", heavy.getDelivery() == null);

        Delivery courier = new DeliveryProxy(new CourierDelivery());
        courier.assignTo(heavy);
        check("курьер назначен через assignTo", heavy.getDelivery() == courier);
        check("стоимость доставки курьером 500", money(heavy.getDeliveryCost(), "500"));
        check("повторный getCost из кеша даёт ту же сумму", money(courier.getCost(heavy), "500"));
        check("итого = 15 * 99 + 500 = 1985", money(heavy.getTotalPrice(), "1985"));

        Order veryHeavy = new Order("Пётр", List.of(milk(30)));
        Delivery pickup = new DeliveryProxy(new PickupDelivery());
        check("курьер (до 20 кг) недоступен для 30 кг", !courier.isAvailable(veryHeavy));
        pickup.assignTo(veryHeavy);
        check("самовывоз без ограничений по весу, бесплатно", money(veryHeavy.getDeliveryCost(), "0"));
        check("пустой заказ прокси не доставляет", !pickup.isAvailable(new Order("Пётр", List.of())));
    }

    private static void scenarioStatusAndObserver() {
        title("Сценарий 3. Смена статуса, уведомление OrderManager (Наблюдатель), оборот");
        OrderManager manager = new OrderManager();
        Order first = manager.createOrder("Иван", List.of(tshirt(2)));
        Order second = manager.createOrder("Мария", List.of(jacket(1)));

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
        title("Сценарий 4. Несколько скидок на один заказ");
        Order order = new Order("Ольга", List.of(tshirt(2), jacket(1)));
        new DeliveryProxy(new CourierDelivery()).assignTo(order);
        System.out.println("До скидок:");
        System.out.println(order);
        check("до скидок: 2 * 1490 + 12990 + 500 = 16470", money(order.getTotalPrice(), "16470"));

        GiftDiscount gift = new GiftDiscount(TSHIRTS.createProduct("Футболка-подарок", new BigDecimal("990"), 1, 0.15));
        order.applyDiscount(new PercentDiscount());
        order.applyDiscount(new FreeDeliveryDiscount());
        order.applyDiscount(gift);
        CashbackDiscount cashback = new CashbackDiscount();
        order.applyDiscount(cashback);
        System.out.println("После скидок 10%, бесплатной доставки, подарка и кэшбэка 5%:");
        System.out.println(order);

        check("товары: 15970 * 0.9 = 14373.00", money(order.getItemsPrice(), "14373.00"));
        check("доставка обнулена", money(order.getDeliveryCost(), "0"));
        check("подарок добавлен бесплатно: товаров 3, последний стоит 0",
                order.getItems().size() == 3 && money(order.getItems().get(2).getPrice(), "0"));
        check("кэшбэк 5% от 14373.00 = 718.65", money(order.getBonusAmount(), "718.65"));
        check("итого = 14373.00", money(order.getTotalPrice(), "14373.00"));
        check("в истории 4 скидки", order.getDiscounts().size() == 4);
        expectThrows("ту же скидку нельзя применить дважды", IllegalStateException.class,
                () -> order.applyDiscount(cashback));

        Order another = new Order("Ольга", List.of(tshirt(1)));
        another.applyDiscount(gift);
        check("один GiftDiscount кладёт в разные заказы разные объекты",
                another.getItems().get(1) != order.getItems().get(2));
    }

    private static void scenarioCancelAndLimits() {
        title("Сценарий 5. Отмена заказа, лимит активных заказов, статистика клиентов");
        OrderManager manager = new OrderManager(2);
        Order first = manager.createOrder("Анна", List.of(tshirt(1)));
        Order second = manager.createOrder("Анна", List.of(milk(1)));
        manager.createOrder("Борис", List.of(milk(1)));
        System.out.println("Лимит 2 активных заказа на клиента; у Анны " + manager.getActiveOrderCount("Анна"));
        expectThrows("третий активный заказ Анны отклонён", IllegalStateException.class,
                () -> manager.createOrder("Анна", List.of(milk(1))));

        manager.updateStatus(second.getId(), OrderStatus.CANCELLED);
        check("после отмены у Анны 1 активный заказ", manager.getActiveOrderCount("Анна") == 1);
        check("отмена неоплаченного заказа не трогает оборот", money(manager.getTurnover(), "0"));
        Order third = manager.createOrder("Анна", List.of(milk(1)));
        check("освободившийся слот позволил создать новый заказ", third.getStatus() == OrderStatus.PENDING);

        manager.updateStatus(first.getId(), OrderStatus.PAID);
        expectThrows("оплаченный заказ отменить нельзя", IllegalStateException.class,
                () -> manager.updateStatus(first.getId(), OrderStatus.CANCELLED));
        manager.updateStatus(first.getId(), OrderStatus.SHIPPED);
        manager.updateStatus(first.getId(), OrderStatus.DELIVERED);
        check("доставка тоже освобождает слот: у Анны 1 активный заказ", manager.getActiveOrderCount("Анна") == 1);
        check("оборот = 1490", money(manager.getTurnover(), "1490"));
        check("уникальных клиентов 2, даже когда активных заказов мало", manager.getCustomerCount() == 2);
    }

    private static void scenarioNamedOperationsAndCopy() {
        title("Сценарий 6. Операции-эквиваленты (+, <<, ==), копирование и парсер");
        Order a = OrderParser.parse("Иван;smartphone,Смартфон Pixel 9,79990,1,0.2;milk,Молоко 3.2%,99,2,1.0");
        System.out.println("OrderParser.parse(...):");
        System.out.println(a);
        check("парсер прочитал 2 товара на 80188", a.getItems().size() == 2 && money(a.getItemsPrice(), "80188"));
        expectThrows("парсер отвергает неизвестный тип товара", IllegalArgumentException.class,
                () -> OrderParser.parse("Иван;tv,Телевизор,1000,1,5"));

        Order b = a;
        check("Order b = a: та же ссылка (a == b)", a == b);
        check("a.equals(b) (эквивалент ==)", a.equals(b));

        Order copy = a.deepCopy();
        check("deepCopy() даёт другой объект", copy != a);
        check("копия - другой заказ с новым id, equals = false", !copy.equals(a));
        check("товары в копии - новые объекты", copy.getItems().get(0) != a.getItems().get(0));
        copy.getItems().get(0).setPrice(BigDecimal.ONE);
        check("изменение товара в копии не меняет оригинал", money(a.getItems().get(0).getPrice(), "79990"));

        new DeliveryProxy(new PickupDelivery()).assignTo(a);
        check("delivery.assignTo(a) (эквивалент <<) виден и через b", b.getDelivery() != null);
        check("a.applyDiscount(...) (эквивалент +) возвращает новую цену",
                money(a.applyDiscount(new PercentDiscount()), "72169.20"));
    }

    private static Product phone(int quantity) {
        return PHONES.createProduct("Смартфон Pixel 9", new BigDecimal("79990"), quantity, 0.2);
    }

    private static Product tshirt(int quantity) {
        return TSHIRTS.createProduct("Футболка базовая", new BigDecimal("1490"), quantity, 0.15);
    }

    private static Product jacket(int quantity) {
        return JACKETS.createProduct("Зимняя парка", new BigDecimal("12990"), quantity, 1.8);
    }

    private static Product milk(int quantity) {
        return MILK.createProduct("Молоко 3.2%", new BigDecimal("99"), quantity, 1.0);
    }

    private static boolean money(BigDecimal actual, String expected) {
        return actual.compareTo(new BigDecimal(expected)) == 0;
    }

    private static void title(String text) {
        System.out.println();
        System.out.println("=== " + text + " ===");
    }

    private static void check(String description, boolean condition) {
        if (condition) {
            checksPassed++;
            System.out.println("  [OK]   " + description);
        } else {
            checksFailed++;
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

    private static void printSummary() {
        System.out.println();
        System.out.println("Проверок пройдено: " + checksPassed + ", провалено: " + checksFailed);
    }
}
