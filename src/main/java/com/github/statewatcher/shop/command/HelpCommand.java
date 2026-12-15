package com.github.statewatcher.shop.command;

public class HelpCommand implements Command {
    @Override
    public String execute() {
        return """
                Команды (цена в рублях, вес в кг; названия с пробелами пишите в кавычках):
                
                Товары:
                  add <тип> <название> <цена> <вес> <кол-во>
                    типы: smartphone, laptop, tshirt, jacket, milk, bread
                  price <id> <цена>
                  qty <id> <дельта>
                  transfer <id> <откуда> <куда> [кол-во] (склады: main, secondary)
                  remove <id>
                
                Заказы:
                  order <клиент> <id:кол-во,...> <доставка> [скидки]
                    доставка: courier (500 руб., до 20 кг), pickup (0 руб.), post (200 руб., до 10 кг)
                    скидки через запятую: percent, cashback, free_delivery, gift
                  pay <id>
                  ship <id>
                  deliver <id>
                  cancel <id>
                
                Просмотр:
                  products (или warehouse)
                  orders
                  stats (или status)
                  help
                  exit
                
                Логирование:
                  set_logger <console|null>
                  set_logger file <путь_к_файлу>
                  set_format <text|json|csv>
                
                Акции, настройки и сохранение:
                  activate_discount <тип> [процент] [validUntil] (или activate discount ...)
                  deactivate_discount <тип> (или deactivate discount <тип>)
                  set_setting <ключ> <значение>
                    ключи: max_active_orders, warehouse_load_limit, default_delivery, region, vat_rate
                  save <путь_к_файлу>
                  load <путь_к_файлу>
                
                Неизвестная команда и неверные аргументы выводятся как разные ошибки.""";
    }
}
