package org.example.serialization;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.Product;
import java.io.*;

public class JsonSerializer implements DataSerializer {
    private final ObjectMapper mapper = new ObjectMapper();
    @Override
    public String getFormatName() { return "JSON (.json)"; }

    @Override
    public void save(Product[] data, File file, int targetVersion) throws IOException {
        ProductDTO[] dto = new ProductDTO[data.length];
        for (int i = 0; i < data.length; i++) {
            dto[i] = ProductDTO.fromProduct(data[i]);
        }
        CatalogDTO catalog = new CatalogDTO(MigrationService.CURRENT_VERSION, dto);
        if (targetVersion < MigrationService.CURRENT_VERSION) {
            catalog = MigrationService.downgrade(catalog, targetVersion);
        }

        mapper.writerWithDefaultPrettyPrinter().writeValue(file, catalog);
    }

    @Override
    public Product[] load(File file) throws IOException {
        com.fasterxml.jackson.databind.JsonNode rootNode = mapper.readTree(file);
        CatalogDTO catalog;
        if (rootNode.isArray()) {
            ProductDTO[] dto = mapper.treeToValue(rootNode, ProductDTO[].class);
            catalog = new CatalogDTO(1, dto);
        } else {
            catalog = mapper.treeToValue(rootNode, CatalogDTO.class);
        }

        Product[] products = new Product[catalog.products.length];
        for (int i = 0; i < catalog.products.length; i++) {
            products[i] = catalog.products[i].toProduct();
        }
        return products;
    }

    @Override
    public int getFileVersion(File file) throws IOException {
        // Читаем файл и возвращаем версию из заголовка (для GUI-диалога)
        CatalogDTO catalog = mapper.readValue(file, CatalogDTO.class);
        return catalog.schemaVersion;
    }
}