package org.example.serialization;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.Product;
import java.io.*;

public class JsonSerializer implements DataSerializer {
    private final ObjectMapper mapper = new ObjectMapper();
    @Override
    public String getFormatName() { return "JSON (.json)"; }

    @Override
    public void save(Product[] data, File file) throws IOException {
        ProductDTO[] dto = new ProductDTO[data.length];
        for (int i = 0; i < data.length; i++) {
            dto[i] = ProductDTO.fromProduct(data[i]);
        }
        mapper.writerWithDefaultPrettyPrinter().writeValue(file, dto);
    }

    @Override
    public Product[] load(File file) throws IOException {
        ProductDTO[] dto = mapper.readValue(file, ProductDTO[].class);
        Product[] products = new Product[dto.length];
        for (int i = 0; i < dto.length; i++) {
            products[i] = dto[i].toProduct();
        }
        return products;
    }
}