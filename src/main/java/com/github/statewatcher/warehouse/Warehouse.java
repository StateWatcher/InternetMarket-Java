package com.github.statewatcher.warehouse;

import com.github.statewatcher.product.Category;
import com.github.statewatcher.product.Product;

import java.math.BigDecimal;
import java.util.*;

public class Warehouse implements Iterable<Product> {
    private ArrayList<Product> products;
    private int maxSize;

    public Warehouse(int maxSize) {
        if (maxSize <= 0) {
            throw new IllegalArgumentException("Max size must be positive: " + maxSize);
        }
        this.maxSize = maxSize;
        this.products = new ArrayList<>();
    }

    public Warehouse(Warehouse other) {
        this.maxSize = other.maxSize;
        this.products = new ArrayList<>();
        for (Product product : other.products) {
            Product copy = product.clone();
            copy.setWarehouse(this);
            this.products.add(copy);
        }
    }

    public int getMaxSize() {
        return this.maxSize;
    }

    public boolean isFull() {
        return this.products.size() >= this.maxSize;
    }

    public void addProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product must not be null");
        }
        if (product.getWarehouse() != null) {
            throw new IllegalArgumentException("Product is already in a warehouse, use transferTo: " + product.getId());
        }
        if (isFull()) {
            throw new IllegalStateException("Max size exceeded, max size is: " + this.maxSize);
        }
        this.products.add(product);
        product.setWarehouse(this);
    }

    public boolean removeById(int id) {
        for (int i = 0; i < this.products.size(); i++) {
            if (this.products.get(i).getId() == id) {
                removeByIndex(i);
                return true;
            }
        }
        return false;
    }

    public void removeByIndex(int index) {
        Product removedProduct = this.products.remove(index);
        if (removedProduct.getWarehouse() == this) {
            removedProduct.setWarehouse(null);
        }
    }

    public Optional<Product> findById(int id) {
        for (Product product : this.products) {
            if (product.getId() == id) {
                return Optional.of(product);
            }
        }
        return Optional.empty();
    }

    public ArrayList<Product> findByCategory(Category category) {
        ArrayList<Product> result = new ArrayList<>();
        for (Product product : this.products) {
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
        for (Product product : this.products) {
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
        if (other.products.size() > this.maxSize) {
            throw new IllegalStateException("Source has " + other.products.size() + " products, but target max size is: " + this.maxSize);
        }
        for (Product product : this.products) {
            product.setWarehouse(null);
        }
        this.products = other.products;
        other.products = new ArrayList<>();
        for (Product product : this.products) {
            product.setWarehouse(this);
        }
    }

    @Override
    public Iterator<Product> iterator() {
        return new WarehouseIterator();
    }

    private class WarehouseIterator implements Iterator<Product> {
        private int current = 0;

        @Override
        public boolean hasNext() {
            return current < products.size();
        }

        @Override
        public Product next() {
            if (!hasNext()) {
                throw new NoSuchElementException("No more products in warehouse");
            }
            return products.get(current++);
        }
    }
}