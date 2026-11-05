package org.example;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class CsvLoader {
    /** читает файл построчно, разбирает каждую строку и собирает сущности */
    public List<Product> load(Path file) {
        List<Product> result = new ArrayList<>();
        try (var reader = Files.newBufferedReader(file)) {
            reader.readLine();//строка-заголовок
            String line;
            int lineNumber = 1;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.trim().isEmpty()) {
                    continue;
                }
                String[] parts = line.split(";", -1);
                try {
                    Product product = parseProduct(parts);
                    if (product != null) {
                        result.add(product);
                    }
                } catch (Exception e) {
                    System.err.println("Warning: Line " + lineNumber + ":" + line + " Reason: " + e.getMessage());
                }
            }
        } catch (IOException e) {
            System.err.println("Critical error reading file: " + e.getMessage());
        }

        return result;
    }

    private Product parseProduct(String[] parts) {
        if (parts.length < 6) {
            throw new IllegalArgumentException("Not enough fields (expected min 6, got " + parts.length + ")");
        }

        String type = parts[0].toUpperCase().trim();
        if (!type.equals("BASE") && !type.equals("DISCONTINUED") && !type.equals("WARRANTY")) {
            throw new IllegalArgumentException("Unknown product type '" + parts[0] + "'");
        }

        int id;
        try {
            id = Integer.parseInt(parts[1]);
            if (id <= 0) throw new IllegalArgumentException("ID must be positive");
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid ID format '" + parts[1] + "'");
        }

        String name = parts[2].trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Product name cannot be empty");
        }

        Category category;
        try {
            category = Category.valueOf(parts[3].toUpperCase().trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Unknown category '" + parts[3] + "'");
        }

        double price;
        try {
            price = Double.parseDouble(parts[4].trim());
            if (price < 0) throw new IllegalArgumentException("Price cannot be negative");
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid price format '" + parts[4] + "'");
        }

        int stock;
        try {
            stock = Integer.parseInt(parts[5].trim());
            if (stock < 0) throw new IllegalArgumentException("Stock cannot be negative");
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid stock format '" + parts[5] + "'");
        }


        switch (type) {
            case "BASE":
                return new Product(id, name, category, price, stock);

            case "DISCONTINUED":
                return new DiscontinuedProduct(id, name, category, price, stock);

            case "WARRANTY":
                if (parts.length < 7 || parts[6].trim().isEmpty()) {
                    throw new IllegalArgumentException("Warranty period missing in column 7");
                }
                int warrantyPeriod;
                try {
                    warrantyPeriod = Integer.parseInt(parts[6].trim());
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Invalid warranty period format '" + parts[6] + "'");
                }
                return new WarrantyProduct(id, name, category, price, stock, warrantyPeriod);

            default:
                return null;
        }
    }
}
