package org.example;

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
    public String validate() {
        StringBuilder sb = new StringBuilder();
        if (price < 0) sb.append("Price cannot be negative\n");
        if (stock < 0) sb.append("Stock cannot be negative\n");
        if (name == null || name.trim().isEmpty()) sb.append("Product name cannot be empty\n");
        if (category == null) sb.append("Product category must be selected\n");
        return sb.toString();
    }
}