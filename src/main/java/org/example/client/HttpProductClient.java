package org.example.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.Product;
import org.example.serialization.ProductDTO;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;

public class HttpProductClient implements ProductClient {
    private static final String BASE_URL = "http://localhost:8080/api/products";
    private final HttpClient client = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();

    public HttpProductClient() {
        mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    }

    @Override
    public List<Product> getAll() throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(BASE_URL)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);
        ProductDTO[] dto = mapper.readValue(response.body(), ProductDTO[].class);
        List<Product> products = new ArrayList<>();
        for (ProductDTO dt : dto) {
            products.add(dt.toProduct());
        }
        return products;
    }

    @Override
    public Product getById(int id) throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/" + id)).GET().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);

        ProductDTO dto = mapper.readValue(response.body(), ProductDTO.class);
        return dto.toProduct();
    }

    @Override
    public void create(Product product) throws Exception {
        ProductDTO dto = ProductDTO.fromProduct(product);
        String json = mapper.writeValueAsString(dto);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);
    }

    @Override
    public void update(int id, Product product) throws Exception {
        ProductDTO dto = ProductDTO.fromProduct(product);
        String json = mapper.writeValueAsString(dto);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/" + id))
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(json))
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);
    }

    @Override
    public void delete(int id) throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(BASE_URL + "/" + id)).DELETE().build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);
    }

    private void checkStatus(HttpResponse<String> response) throws Exception {
        if (response.statusCode() >= 400) {
            throw new Exception("Ошибка (" + response.statusCode() + "): " + response.body());
        }
    }

    @Override
    public byte[] exportData(String format) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/export?format=" + format))
                .GET()
                .build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());

        if (response.statusCode() >= 400) {
            throw new Exception("Ошибка сервера: " + response.statusCode());
        }
        return response.body();
    }

    @Override
    public void importData(byte[] data, String format) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/import?format=" + format))
                .header("Content-Type", "application/octet-stream")
                .POST(HttpRequest.BodyPublishers.ofByteArray(data))
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        checkStatus(response);
    }
}