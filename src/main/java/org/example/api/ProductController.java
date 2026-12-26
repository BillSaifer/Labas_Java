package org.example.api;

import org.example.Product;
import org.example.serialization.ProductDTO;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.example.serialization.*;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.io.File;
import java.nio.file.Files;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public List<ProductDTO> getAll(@RequestParam(required = false) String name,
                                   @RequestParam(required = false) org.example.Category category) {
        List<Product> products = service.findAll(name, category);
        List<ProductDTO> dtos = new ArrayList<>();
        for (Product p : products) {
            dtos.add(ProductDTO.fromProduct(p));
        }
        return dtos;
    }

    @GetMapping("/{id}")
    public ProductDTO getById(@PathVariable int id) {
        Product p = service.findById(id);
        return ProductDTO.fromProduct(p);
    }

    @PostMapping
    public ResponseEntity<ProductDTO> create(@RequestBody ProductDTO dto) {
        Product product = dto.toProduct();
        Product created = service.add(product);
        return ResponseEntity.created(URI.create("/api/products/" + created.getId()))
                .body(ProductDTO.fromProduct(created));
    }

    @PutMapping("/{id}")
    public ProductDTO update(@PathVariable int id, @RequestBody ProductDTO dto) {
        Product product = dto.toProduct();
        Product updated = service.update(id, product);
        return ProductDTO.fromProduct(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportData(@RequestParam String format) throws Exception {
        File tempFile = File.createTempFile("export", format.equals("json") ? ".json" : ".bin");
        DataSerializer serializer = format.equals("json") ? new JsonSerializer() : new BinarySerializer();

        Product[] products = service.findAll(null, null).toArray(new Product[0]);
        serializer.save(products, tempFile, MigrationService.CURRENT_VERSION);
        byte[] fileBytes = Files.readAllBytes(tempFile.toPath());
        tempFile.delete();

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"products." + format + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(fileBytes);
    }

    @PostMapping("/import")
    public ResponseEntity<Void> importData(@RequestBody byte[] data, @RequestParam String format) throws Exception {
        File tempFile = File.createTempFile("import", format.equals("json") ? ".json" : ".bin");
        Files.write(tempFile.toPath(), data);

        DataSerializer serializer = format.equals("json") ? new JsonSerializer() : new BinarySerializer();
        Product[] loadedProducts = serializer.load(tempFile);
        tempFile.delete();
        service.clearAndAddAll(loadedProducts);
        return ResponseEntity.ok().build();
    }
}