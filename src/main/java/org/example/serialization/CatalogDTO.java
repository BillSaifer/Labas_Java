package org.example.serialization;

import java.io.*;

public class CatalogDTO implements Serializable {
    public int schemaVersion;
    public ProductDTO[] products;

    public CatalogDTO() {}

    public CatalogDTO(int schemaVersion, ProductDTO[] products) {
        this.schemaVersion = schemaVersion;
        this.products = products;
    }

    @Serial
    private void writeObject(ObjectOutputStream out) throws IOException {
        out.writeInt(schemaVersion);
        out.writeObject(products);
    }

    @Serial
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        schemaVersion = in.readInt();
        products = (ProductDTO[]) in.readObject();
    }
}