package org.example.serialization;

import org.example.Product;
import java.io.*;

public class BinarySerializer implements DataSerializer {
    @Override
    public String getFormatName() { return "Binary (.bin)"; }

    @Override
    public void save(Product[] data, File file) throws IOException {
        ProductDTO[] dto = new ProductDTO[data.length];
        for (int i = 0; i < data.length; i++) {
            dto[i] = ProductDTO.fromProduct(data[i]);
        }
        try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(file))) {
            out.writeObject(dto);
        }
    }

    @Override
    public Product[] load(File file) throws IOException, ClassNotFoundException {
        try (FileInputStream fin = new FileInputStream(file)) {
            try (ObjectInputStream in = new ObjectInputStream(fin)) {
                ProductDTO[] dto = (ProductDTO[]) in.readObject();
                Product[] products = new Product[dto.length];
                for (int i = 0; i < dto.length; i++) {
                    products[i] = dto[i].toProduct();
                }
                return products;
            }
        }
    }
}