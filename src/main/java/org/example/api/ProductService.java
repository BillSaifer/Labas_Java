package org.example.api;

import jakarta.annotation.PostConstruct;
import org.example.BTreeStore;
import org.example.Category;
import org.example.CsvLoader;
import org.example.DiscontinuedProduct;
import org.example.NodeFillStats;
import org.example.Product;
import org.example.WarrantyProduct;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class ProductService {
    private final BTreeStore store;
    private final ApplicationEventPublisher eventPublisher;

    public ProductService(BTreeStore store, ApplicationEventPublisher eventPublisher) {
        this.store = store;
        this.eventPublisher = eventPublisher;
    }

    @PostConstruct
    public void init() {
        try {
            File csvFile = new File("products.csv");
            if (csvFile.exists()) {
                CsvLoader loader = new CsvLoader();
                loader.load(Paths.get("products.csv"), store);
                System.out.println("Сервер: Данные из CSV успешно загружены. Элементов: " + store.size());
            } else {
                System.out.println("Сервер: Файл products.csv не найден. Стартуем с пустой базой.");
            }
        } catch (Exception e) {
            System.err.println("Сервер: Не удалось загрузить CSV: " + e.getMessage());
        }
    }

    public List<Product> findAll(String searchName, Category category) {
        List<Product> result = new ArrayList<>();
        for (Product obj : store.getAllAsArray()) {
            boolean matchesName = (searchName == null || obj.getName().toLowerCase().contains(searchName.toLowerCase()));
            boolean matchesCat = (category == null || obj.getCategory() == category);
            if (matchesName && matchesCat) {
                result.add(obj);
            }
        }
        return result;
    }

    public Product findById(int id) {
        Product p = store.findByKey(id);
        if (p == null) {
            throw new IllegalArgumentException("Not Found"); // Вызовет 404
        }
        return p;
    }

    public Product add(Product p) {
        if (store.findByKey(p.getId()) != null) {
            throw new IllegalStateException("Conflict: ID already exists");
        }
        store.add(p.getId(), p);
        eventPublisher.publishEvent(new StoreChangedEvent(this));
        return p;
    }

    public Product update(int id, Product updated) {
        Product existing = store.findByKey(id);
        if (existing == null) {
            throw new IllegalArgumentException("404 Not Found");
        }

        if (existing instanceof DiscontinuedProduct) {
            throw new UnsupportedOperationException("422 Not Editable");
        }

        existing.setName(updated.getName());
        existing.setPrice(updated.getPrice());
        existing.setStock(updated.getStock());
        existing.setCategory(updated.getCategory());
        existing.setRating(updated.getRating());
        existing.setNote(updated.getNote());

        if (existing instanceof WarrantyProduct && updated instanceof WarrantyProduct) {
            ((WarrantyProduct) existing).setWarrantyPeriod(((WarrantyProduct) updated).getWarrantyPeriod());
        }

        eventPublisher.publishEvent(new StoreChangedEvent(this));
        return existing;
    }

    public void delete(int id) {
        if (!store.removeByKey(id)) {
            throw new IllegalArgumentException("404 Not Found");
        }
        eventPublisher.publishEvent(new StoreChangedEvent(this));
    }

    public List<Product> rangeScan(int from, int to) {
        List<Product> res = new ArrayList<>();
        Collections.addAll(res, store.rangeScan(from, to));
        return res;
    }

    public void clearAndAddAll(Product[] products) {
        store.clear();
        for (Product p : products) {
            store.add(p.getId(), p);
        }
        eventPublisher.publishEvent(new StoreChangedEvent(this));
    }

    public NodeFillStats getFillStats() {
        return store.getFillStats();
    }

    public BTreeStore getStore() {
        return store;
    }
}