package org.example.api;

import org.example.BTreeStore;
import org.example.Category;
import org.example.Product;
import org.example.WarrantyProduct;
import org.example.serialization.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

@Service
public class ProductService {
    private final BTreeStore store;
    private final ApplicationEventPublisher eventPublisher;

    public ProductService(BTreeStore store, ApplicationEventPublisher eventPublisher) {
        this.store = store;
        this.eventPublisher = eventPublisher;
    }

    public List<Product> findAll(String searchName, Category category) {
        List<Product> result = new ArrayList<>();
        for (Product p : store.getAllAsArray()) {
            boolean matchesName = (searchName == null || p.getName().toLowerCase().contains(searchName.toLowerCase()));
            boolean matchesCat = (category == null || p.getCategory() == category);
            if (matchesName && matchesCat) result.add(p);
        }
        return result;
    }

    public Product findById(int id) {
        Product p = store.findByKey(id);
        if (p == null)
            throw new IllegalArgumentException("Not Found");
        return p;
    }

    public Product add(Product p) {
        if (store.findByKey(p.getId()) != null)
            throw new IllegalStateException("Conflict: ID already exists");
        if (!Objects.equals(p.validate(), ""))
            throw new IllegalArgumentException(p.validate());
        store.add(p.getId(), p);
        eventPublisher.publishEvent(new StoreChangedEvent(this));
        return p;
    }

    public Product update(int id, Product updated) {
        Product existing = store.findByKey(id);
        if (existing == null)
            throw new IllegalArgumentException("Not Found");
        if (existing instanceof org.example.DiscontinuedProduct)
            throw new UnsupportedOperationException("Not Editable");

        existing.setName(updated.getName());
        existing.setPrice(updated.getPrice());
        existing.setStock(updated.getStock());
        existing.setCategory(updated.getCategory());
        existing.setRating(updated.getRating());
        existing.setNote(updated.getNote());
        if (existing instanceof WarrantyProduct && updated instanceof WarrantyProduct)
            ((WarrantyProduct) existing).setWarrantyPeriod(((WarrantyProduct) updated).getWarrantyPeriod());

        eventPublisher.publishEvent(new StoreChangedEvent(this));
        return existing;
    }

    public void delete(int id) {
        if (!store.removeByKey(id))
            throw new IllegalArgumentException("Not Found");
        eventPublisher.publishEvent(new StoreChangedEvent(this));
    }

    public List<Product> rangeScan(int from, int to) {
        return new ArrayList<>(Arrays.asList(store.rangeScan(from, to)));
    }

    public void exportData(File file, boolean isJson) throws Exception {
        DataSerializer serializer = isJson ? new JsonSerializer() : new BinarySerializer();
        serializer.save(store.getAllAsArray(), file, MigrationService.CURRENT_VERSION);
    }

    public void importData(File file, boolean isJson) throws Exception {
        DataSerializer serializer = isJson ? new JsonSerializer() : new BinarySerializer();
        Product[] products = serializer.load(file);
        store.clear();
        for (Product p : products) store.add(p.getId(), p);
        eventPublisher.publishEvent(new StoreChangedEvent(this));
    }
}