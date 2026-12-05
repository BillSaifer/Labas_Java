package org.example.serialization;

import org.example.Product;
import java.io.File;
import java.io.IOException;

public interface DataSerializer {
    String getFormatName();
    void save(Product[] data, File file, int targetVersion) throws Exception;
    Product[] load(File file) throws Exception;
    int getFileVersion(File file) throws Exception;
}