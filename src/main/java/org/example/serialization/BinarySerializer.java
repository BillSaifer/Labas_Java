package org.example.serialization;

import org.example.Product;
import java.io.*;

public class BinarySerializer implements DataSerializer {
    @Override
    public String getFormatName() { return "Binary (.bin)"; }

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

        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(dto);
        }
    }

    @Override
    public Product[] load(File file) throws IOException, ClassNotFoundException {
        try (FileInputStream fin = new FileInputStream(file)) {

            try (ObjectInputStream in = new ObjectInputStream(fin)) {
                Object obj = in.readObject();
                CatalogDTO catalog;
                if (obj instanceof ProductDTO[]) {
                    catalog = new CatalogDTO(1, (ProductDTO[]) obj);
                } else if (obj instanceof CatalogDTO) {
                    catalog = (CatalogDTO) obj;
                } else {
                    throw new IllegalArgumentException("Неизвестный формат бинарного файла");
                }
                catalog = MigrationService.migrate(catalog);
                Product[] products = new Product[catalog.products.length];
                for (int i = 0; i < catalog.products.length; i++) {
                    products[i] = catalog.products[i].toProduct();
                }
                return products;
            }
        }
    }
    @Override
    public int getFileVersion(File file) throws Exception {
        try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(file))) {
            Object obj = in.readObject();
            if (obj instanceof ProductDTO[]) return 1;
            else if (obj instanceof CatalogDTO)
                return ((CatalogDTO) obj).schemaVersion;
            return 1;
        }
    }
}