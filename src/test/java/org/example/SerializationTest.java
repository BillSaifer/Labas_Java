package org.example;

import org.example.serialization.BinarySerializer;
import org.example.serialization.JsonSerializer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class SerializationTest {
    @TempDir
    Path tempDir;
    //Тест 1
    @Test
    void testBinaryRoundup() throws Exception {
        Product[] original = {
                new Product(1, "Phone", Category.ELECTRONICS, 100.0, 5),
                new Product(2, "TV", Category.ELECTRONICS, 500.0, 2)
        };

        Path file = tempDir.resolve("test.bin");
        BinarySerializer serializer = new BinarySerializer();

        serializer.save(original, file.toFile());
        Product[] loaded = serializer.load(file.toFile());

        assertEquals(2, loaded.length);
        assertEquals("Phone", loaded[0].getName());
        assertEquals(100.0, loaded[0].getPrice());
    }

    //Тест 2
    @Test
    void testJsonRoundup() throws Exception {
        Product[] original = { new Product(3, "Toaster", Category.APPLIANCES, 50.0, 10) };

        Path file = tempDir.resolve("test.json");
        JsonSerializer serializer = new JsonSerializer();

        serializer.save(original, file.toFile());
        Product[] loaded = serializer.load(file.toFile());

        assertEquals(1, loaded.length);
        assertEquals("Toaster", loaded[0].getName());
        assertEquals(Category.APPLIANCES, loaded[0].getCategory());
    }

    //Тест 3 Полиморфизм
    @Test
    void testPolymorphismRoundup() throws Exception {
        Product[] original = {
                new WarrantyProduct(4, "Laptop", Category.COMPUTERS, 1000.0, 3, 24),
                new DiscontinuedProduct(5, "Old Phone", Category.ELECTRONICS, 10.0, 0)
        };

        Path file = tempDir.resolve("poly.json");
        JsonSerializer serializer = new JsonSerializer();

        serializer.save(original, file.toFile());
        Product[] loaded = serializer.load(file.toFile());

        assertTrue(loaded[0] instanceof WarrantyProduct);
        assertEquals(24, ((WarrantyProduct) loaded[0]).getWarrantyPeriod());

        assertTrue(loaded[1] instanceof DiscontinuedProduct);
    }
    //Тест 4 Попытка загрузить несуществующий файл
    @Test
    void testLoadNonExistentFile() {
        JsonSerializer serializer = new JsonSerializer();
        Path fakeFile = tempDir.resolve("ghost.json");

        assertThrows(Exception.class, () -> serializer.load(fakeFile.toFile()));
    }

    //Тест 5 Загрузка битого бинарного файла
    @Test
    void testLoadCorruptedBinary() throws Exception {
        Path file = tempDir.resolve("corrupted.bin");
        Files.writeString(file, "This is just a text, not a binary object!");

        BinarySerializer serializer = new BinarySerializer();

        assertThrows(Exception.class, () -> serializer.load(file.toFile()));
    }

    //Тест 6 Загрузка битого JSON
    @Test
    void testLoadCorruptedJson() throws IOException {
        Path file = tempDir.resolve("corrupted.json");
        Files.writeString(file, "{ \"id\": 1, \"name\": \"Test\" "); // Нет закрывающей скобки

        JsonSerializer serializer = new JsonSerializer();

        assertThrows(Exception.class, () -> serializer.load(file.toFile()));
    }

    //Тест 7 Проверка несовместимости версий
    @Test
    void testInvalidClassVersion() throws Exception {
        Path file = tempDir.resolve("version.bin");
        BinarySerializer serializer = new BinarySerializer();
        serializer.save(new Product[]{new Product(1, "A", Category.ELECTRONICS, 1, 1)}, file.toFile());

        byte[] bytes = Files.readAllBytes(file);
        bytes[bytes.length / 2] = (byte) ~bytes[bytes.length / 2];//ПОРТИМ
        Files.write(file, bytes);

        assertThrows(Exception.class, () -> serializer.load(file.toFile()));
    }
}