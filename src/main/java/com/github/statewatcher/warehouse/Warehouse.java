package com.github.statewatcher.warehouse;

import com.github.statewatcher.attribute.Quantity;
import com.github.statewatcher.logging.ILogger;
import com.github.statewatcher.logging.LogEvent;
import com.github.statewatcher.logging.LogLevel;
import com.github.statewatcher.logging.LogSource;
import com.github.statewatcher.logging.logger.NullLogger;
import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.*;

public class Warehouse implements Iterable<Product> {
    private Map<Product, Quantity> products = new LinkedHashMap<>();
    private final Map<Product, Integer> reserved = new HashMap<>();
    private int maxSize;
    private ILogger logger = new NullLogger();

    public Warehouse(int maxSize) {
        if (maxSize <= 0) {
            throw new IllegalArgumentException("Max size must be positive: " + maxSize);
        }
        this.maxSize = maxSize;
    }

    public Warehouse(Warehouse other) {
        this.maxSize = other.maxSize;
        this.products = new LinkedHashMap<>();
        for (Product otherProduct : other.products.keySet()) {
            Product copy = otherProduct.clone();
            Quantity copyQuantity = new Quantity(other.products.get(otherProduct));
            this.products.put(copy, copyQuantity);
        }
    }

    public void setLogger(ILogger logger) {
        this.logger = Objects.requireNonNull(logger,
                "Logger must not be null");
    }

    public int getMaxSize() {
        return this.maxSize;
    }

    public void setMaxSize(int maxSize) {
        if (maxSize <= 0) {
            throw new IllegalArgumentException("Max size must be positive: " + maxSize);
        }
        int currentTotal = getTotalQuantity();
        if (maxSize < currentTotal) {
            throw new IllegalStateException("Cannot set warehouse max size to " + maxSize
                    + ": current total quantity is " + currentTotal);
        }
        this.maxSize = maxSize;
    }

    public void restoreStock(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (products.containsKey(product)) {
            throw new IllegalArgumentException("Product " + product.getName() + " is already in a warehouse");
        }
        Quantity stock = new Quantity(quantity);
        if (getTotalQuantity() + quantity > maxSize) {
            throw new IllegalStateException("Product quantity is too much, warehouse max size is: " + this.maxSize);
        }
        this.products.put(product, stock);
    }

    public int getQuantityOf(int productId) {
        Product product = findRequiredById(productId);
        return products.get(product).getValue();
    }

    public int getReservedQuantity(int productId) {
        Product product = findRequiredById(productId);
        return reserved.getOrDefault(product, 0);
    }

    public int getAvailableQuantity(int productId) {
        Product product = findRequiredById(productId);
        return products.get(product).getValue() - reserved.getOrDefault(product, 0);
    }

    public int getTotalQuantity() {
        int totalQuantity = 0;
        for (Quantity productQuantity : this.products.values()) {
            totalQuantity += productQuantity.getValue();
        }
        return totalQuantity;
    }

    public boolean isFull() {
        return getTotalQuantity() >= this.maxSize;
    }

    public void addProduct(Product product, int quantity) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (products.containsKey(product)) {
            throw new IllegalArgumentException("Product " + product.getName() + " is already in a warehouse");
        }
        Quantity stock = new Quantity(quantity);
        if (getTotalQuantity() + quantity > maxSize) {
            throw new IllegalStateException("Product quantity is too much, warehouse max size is: " + this.maxSize);
        }
        this.products.put(product, stock);
        logger.log(new LogEvent(
                LogLevel.INFO,
                LogSource.WAREHOUSE,
                "Added " + product + ", stock=" + quantity + ", state=" + this));
    }

    public void changeQuantity(int productId, int delta) {
        Product product = findRequiredById(productId);
        Quantity current = this.products.get(product);
        int newValue = current.getValue() + delta;
        if (newValue < 0) {
            throw new IllegalArgumentException("Quantity must be non-negative: " + newValue);
        }
        int reservedQty = reserved.getOrDefault(product, 0);
        if (newValue < reservedQty) {
            throw new IllegalStateException("Cannot reduce stock of product " + productId
                    + " below reserved quantity (" + reservedQty + ")");
        }
        if (delta > 0 && getTotalQuantity() + delta > maxSize) {
            throw new IllegalStateException("Warehouse max size exceeded, max size is: " + this.maxSize);
        }
        current.change(delta);
        logger.log(new LogEvent(
                LogLevel.INFO,
                LogSource.WAREHOUSE,
                "Changed quantity of " + product + " by " + delta + ", stock=" + current.getValue()));
    }

    public void reserve(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Reserve quantity must be positive: " + quantity);
        }
        Product product = findRequiredById(productId);
        int available = this.products.get(product).getValue() - reserved.getOrDefault(product, 0);
        if (available < quantity) {
            throw new IllegalStateException("Not enough available stock for product " + productId
                    + ": available " + available + ", requested " + quantity);
        }
        reserved.put(product, reserved.getOrDefault(product, 0) + quantity);
    }

    public void releaseReserve(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Release quantity must be positive: " + quantity);
        }
        Product product = findRequiredById(productId);
        int currentReserved = reserved.getOrDefault(product, 0);
        if (currentReserved < quantity) {
            throw new IllegalStateException("Cannot release " + quantity
                    + " for product " + productId + ", reserved only " + currentReserved);
        }
        int remaining = currentReserved - quantity;
        if (remaining == 0) {
            reserved.remove(product);
        } else {
            reserved.put(product, remaining);
        }
    }

    public void commitReserve(int productId, int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Commit quantity must be positive: " + quantity);
        }
        Product product = findRequiredById(productId);
        int currentReserved = reserved.getOrDefault(product, 0);
        if (currentReserved < quantity) {
            throw new IllegalStateException("Cannot commit " + quantity
                    + " for product " + productId + ", reserved only " + currentReserved);
        }
        this.products.get(product).change(-quantity);
        int remaining = currentReserved - quantity;
        if (remaining == 0) {
            reserved.remove(product);
        } else {
            reserved.put(product, remaining);
        }
        logger.log(new LogEvent(
                LogLevel.INFO,
                LogSource.WAREHOUSE,
                "Shipped " + quantity + " units of " + product
                        + ", remaining=" + this.products.get(product).getValue()));
    }

    public boolean removeById(int id) {
        Optional<Product> found = findById(id);
        if (found.isEmpty()) {
            return false;
        }
        Product product = found.get();
        int reservedQty = reserved.getOrDefault(product, 0);
        if (reservedQty > 0) {
            throw new IllegalStateException("Cannot remove product " + id
                    + ": " + reservedQty + " units are reserved by active orders");
        }
        this.products.remove(product);
        logger.log(new LogEvent(
                LogLevel.INFO,
                LogSource.WAREHOUSE,
                "Removed " + product + ", state=" + this));
        return true;
    }

    public Optional<Product> findById(int id) {
        for (Product product : this.products.keySet()) {
            if (product.getId() == id) {
                return Optional.of(product);
            }
        }
        return Optional.empty();
    }

    public ArrayList<Product> findByCategory(Category category) {
        ArrayList<Product> result = new ArrayList<>();
        for (Product product : this.products.keySet()) {
            if (product.getCategory() == category) {
                result.add(product);
            }
        }
        return result;
    }

    public List<Product> findByPrice(BigDecimal price) {
        return findByPrice(price, price);
    }

    public List<Product> findByPrice(BigDecimal minPrice, BigDecimal maxPrice) {
        Objects.requireNonNull(minPrice, "Min price must not be null");
        Objects.requireNonNull(maxPrice, "Max price must not be null");
        if (minPrice.compareTo(maxPrice) > 0) {
            throw new IllegalArgumentException("Min price must not exceed max price: " + minPrice + " > " + maxPrice);
        }
        List<Product> result = new ArrayList<>();
        for (Product product : this.products.keySet()) {
            BigDecimal price = product.getPrice();
            if (price.compareTo(minPrice) >= 0 && price.compareTo(maxPrice) <= 0) {
                result.add(product);
            }
        }
        return result;
    }

    public static Warehouse moveFrom(Warehouse source) {
        Warehouse result = new Warehouse(source.maxSize);
        result.transferFrom(source);
        return result;
    }

    public void transferFrom(Warehouse other) {
        if (this == other) {
            return;
        }
        if (other == null) {
            throw new IllegalArgumentException("Source warehouse must not be null");
        }
        if (!other.reserved.isEmpty()) {
            throw new IllegalStateException("Cannot transfer warehouse with active order reservations");
        }
        if (this.maxSize < this.getTotalQuantity() + other.getTotalQuantity()) {
            throw new IllegalStateException("Source has " + other.getTotalQuantity()
                    + " products, but target max size is: " + this.maxSize);
        }
        for (Product otherProduct : other.products.keySet()) {
            if (this.products.containsKey(otherProduct)) {
                int mergedProductQuantity = this.products.get(otherProduct).getValue()
                        + other.products.get(otherProduct).getValue();
                this.products.replace(otherProduct, new Quantity(mergedProductQuantity));
            } else {
                this.products.put(otherProduct, new Quantity(other.products.get(otherProduct).getValue()));
            }
        }
        other.products = new LinkedHashMap<>();
    }

    public void transferProductTo(int productId, Warehouse target) {
        transferProductTo(productId, target, getAvailableQuantity(productId));
    }

    public void transferProductTo(int productId, Warehouse target, int quantity) {
        if (target == null) {
            throw new IllegalArgumentException("Target warehouse must not be null");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Product quantity must be positive: " + quantity);
        }
        Product product = findRequiredById(productId);
        Quantity sourceQuantity = this.products.get(product);
        int available = sourceQuantity.getValue() - reserved.getOrDefault(product, 0);
        if (available < quantity) {
            throw new IllegalStateException("Not enough available stock for product " + productId
                    + " in source warehouse: available " + available + ", requested " + quantity);
        }
        if (this == target) {
            return;
        }
        if (target.getTotalQuantity() + quantity > target.maxSize) {
            throw new IllegalStateException("Target warehouse max size exceeded, max size is: " + target.maxSize);
        }
        sourceQuantity.change(-quantity);
        if (sourceQuantity.getValue() == 0) {
            this.products.remove(product);
        }
        Quantity targetQuantity = target.products.get(product);
        if (targetQuantity != null) {
            targetQuantity.change(quantity);
        } else {
            target.products.put(product, new Quantity(quantity));
        }
        logger.log(new LogEvent(
                LogLevel.INFO,
                LogSource.WAREHOUSE,
                "Moved " + quantity + " units of " + product
                        + ", source=" + this + ", target=" + target));
    }

    @Override
    public Iterator<Product> iterator() {
        return Collections.unmodifiableSet(this.products.keySet()).iterator();
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Warehouse[").append(getTotalQuantity()).append('/').append(maxSize).append(": ");
        boolean first = true;
        for (Map.Entry<Product, Quantity> entry : products.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(entry.getKey().getName()).append('=').append(entry.getValue().getValue());
            first = false;
        }
        if (first) {
            sb.append("empty");
        }
        sb.append(']');
        return sb.toString();
    }

    private Product findRequiredById(int productId) {
        return findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Warehouse doesn't contain product with id: " + productId));
    }
}