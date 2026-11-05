package org.example;

import java.util.ArrayList;
import java.util.List;

public class Product implements Editable{
    protected int id;
    protected String name;
    protected Category category;
    protected double price;
    protected int stock;
    /**Основная сущность Товар
     артикул (число)    int
     название           string
     категория          enum
     цена               double
     остаток            int
     */
    public Product(int id, String name, Category category, double price, int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
    }
    //Сеттеры
    public void setName(String name) { this.name = name; }
    public void setCategory(Category category) { this.category = category; }
    public void setPrice(double price) { this.price = price; }
    public void setStock(int stock) { this.stock = stock; }
    //Гетеры (ха, альтушки)
    public int getId() { return id; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public double getPrice() { return price; }
    public int getStock() { return stock; }

    @Override
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        if (price < 0) {
            errors.add("Price cannot be negative");
        }
        if (stock < 0) {
            errors.add("Stock cannot be negative");
        }
        if (name == null || name.trim().isEmpty()) {
            errors.add("Product name cannot be empty");
        }
        if (category == null) {
            errors.add("Product category must be selected");
        }
        return errors;
    }
}