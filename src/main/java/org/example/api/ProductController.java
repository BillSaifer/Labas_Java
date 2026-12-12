package org.example.api;

import org.example.Category;
import org.example.Product;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    //GET с фильтрами
    @GetMapping
    public List<Product> getAll(@RequestParam(required = false) String name, @RequestParam(required = false) Category category) {
        return service.findAll(name, category);
    }

    //GET по ID
    @GetMapping("/{id}")
    public Product getById(@PathVariable int id) {
        return service.findById(id);
    }

    //POST
    @PostMapping
    public ResponseEntity<Product> create(@RequestBody Product product) {
        Product created = service.add(product);
        return ResponseEntity.created(URI.create("/api/products/" + created.getId())).body(created);
    }

    //PUT (422 если не Editable)
    @PutMapping("/{id}")
    public Product update(@PathVariable int id, @RequestBody Product product) {
        return service.update(id, product);
    }

    //DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public List<Product> searchPrefix(@RequestParam String prefix) {
        return service.findAll(prefix, null);
    }

    @GetMapping("/range")
    public List<Product> getRange(@RequestParam int from, @RequestParam int to) {
        return service.rangeScan(from, to);
    }

    //Экспорт
    @PostMapping("/export")
    public ResponseEntity<Resource> export(@RequestParam String format) throws Exception {
        File temp = File.createTempFile("export", format.equals("json") ? ".json" : ".bin");
        service.exportData(temp, format.equals("json"));

        ByteArrayResource resource = new ByteArrayResource(Files.readAllBytes(temp.toPath()));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"data." + format + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    //Импорт
    @PostMapping("/import")
    public ResponseEntity<Void> importData(@RequestParam("file") MultipartFile file,
                                           @RequestParam String format) throws Exception {
        File temp = File.createTempFile("import", format.equals("json") ? ".json" : ".bin");
        file.transferTo(temp);
        service.importData(temp, format.equals("json"));
        return ResponseEntity.ok().build();
    }
}