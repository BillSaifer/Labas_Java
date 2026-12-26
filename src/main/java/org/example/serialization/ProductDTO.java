package org.example.serialization;

import org.example.*;

import java.io.Serial;
import java.io.Serializable;

public class ProductDTO implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;
    //Поля открыты для Jackson
    public String type;
    public int id;
    public String name;
    public Category category;
    public double price;
    public int stock;
    public Integer warrantyPeriod;//null = не гарантийный товар
    public Integer rating;
    public String note;

    public ProductDTO() {}//Jackson требует пустой... Чтобы потом рефлексировать...

    //Конвертация из Product в DTO
    public static ProductDTO fromProduct(Product p) {
        ProductDTO dto = new ProductDTO();
        dto.id = p.getId();
        dto.name = p.getName();
        dto.category = p.getCategory();
        dto.price = p.getPrice();
        dto.stock = p.getStock();
        dto.rating = p.getRating();
        dto.note = p.getNote();
        if (p instanceof WarrantyProduct) {
            dto.type = "warranty";
            dto.warrantyPeriod = ((WarrantyProduct) p).getWarrantyPeriod();
        } else if (p instanceof DiscontinuedProduct) {
            dto.type = "discontinued";
        } else {
            dto.type = "base";
        }
        return dto;
    }
    //Конвертация из DTO в Product
    public Product toProduct() {
        if (type == null) {
            if (warrantyPeriod != null) return new WarrantyProduct(id, name, category, price, stock, warrantyPeriod);
            return new Product(id, name, category, price, stock);
        }
        return switch (type) {
            case "warranty" -> new WarrantyProduct(
                    id, name, category, price, stock,
                    warrantyPeriod != null ? warrantyPeriod : 0
            );
            case "discontinued" -> new DiscontinuedProduct(id, name, category, price, stock);
            default -> new Product(id, name, category, price, stock);
        };
    }
}