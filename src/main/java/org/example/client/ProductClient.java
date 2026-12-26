package org.example.client;

import org.example.Product;
import java.util.List;

public interface ProductClient {
    List<Product> getAll() throws Exception;
    Product getById(int id) throws Exception;
    void create(Product product) throws Exception;
    void update(int id, Product product) throws Exception;
    void delete(int id) throws Exception;
    byte[] exportData(String format) throws Exception;
    void importData(byte[] data, String format) throws Exception;
}