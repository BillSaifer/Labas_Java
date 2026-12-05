package org.example.serialization;

import org.example.Product;
import java.io.File;

public interface DataSerializer {
    String getFormatName();
    void save(Product[] data, File file) throws Exception;
    Product[] load(File file) throws Exception;
}