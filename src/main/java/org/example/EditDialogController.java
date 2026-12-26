package org.example;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import org.example.api.ProductService;
import org.example.client.ProductClient;

public class EditDialogController {

    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private TextField priceField;
    @FXML private TextField stockField;
    @FXML private TextField warrantyField;
    @FXML private Label errorLabel;
    @FXML private TextField ratingField;
    @FXML private TextField noteField;
    private Product targetProduct;
    private ProductClient apiClient;
    private boolean isEditMode;

    private double xOffset = 0;
    private double yOffset = 0;

    @FXML
    public void initialize() {
        categoryComboBox.getItems().addAll(Category.values());
        typeComboBox.getItems().addAll("Base Product", "Warranty Product");
        typeComboBox.setValue("Base Product");

        warrantyField.setDisable(true);
        warrantyField.setText("0");

        typeComboBox.getSelectionModel().selectedItemProperty().addListener((obs, o, n) -> {
            boolean isW = "Warranty Product".equals(n);
            warrantyField.setDisable(!isW);
            warrantyField.setText(isW ? "" : "0");
        });
    }

    public void setContext(Product product, ProductClient apiClient) {
        this.targetProduct = product;
        this.apiClient = apiClient;
        this.isEditMode = (product != null);

        if (isEditMode) {
            typeComboBox.setDisable(true);
            idField.setDisable(true);

            idField.setText(String.valueOf(targetProduct.getId()));
            nameField.setText(targetProduct.getName());
            categoryComboBox.setValue(targetProduct.getCategory());
            priceField.setText(String.valueOf(targetProduct.getPrice()));
            stockField.setText(String.valueOf(targetProduct.getStock()));

            ratingField.setText(targetProduct.getRating() != null ? String.valueOf(targetProduct.getRating()) : "");
            noteField.setText(targetProduct.getNote() != null ? targetProduct.getNote() : "");
            if (targetProduct instanceof WarrantyProduct) {
                typeComboBox.setValue("Warranty Product");
                warrantyField.setText(String.valueOf(((WarrantyProduct) targetProduct).getWarrantyPeriod()));
            } else {
                warrantyField.setText("N/A");
            }
        }
        //Логика перемещения окна
        idField.getScene().getRoot().setOnMousePressed(event -> {
            xOffset = event.getSceneX();
            yOffset = event.getSceneY();
        });
        idField.getScene().getRoot().setOnMouseDragged(event -> {
            Stage stage = (Stage) idField.getScene().getWindow();
            stage.setX(event.getScreenX() - xOffset);
            stage.setY(event.getScreenY() - yOffset);
        });
    }

    @FXML
    private void handleSave() {
        try {
            int id = Integer.parseInt(idField.getText());
            String name = nameField.getText();
            Category cat = categoryComboBox.getValue();
            double price = Double.parseDouble(priceField.getText());
            int stock = Integer.parseInt(stockField.getText());
            Integer rating = ratingField.getText().trim().isEmpty() ? null : Integer.parseInt(ratingField.getText());
            String note = noteField.getText().trim().isEmpty() ? null : noteField.getText();
            Product newP = isEditMode ? targetProduct : new Product(id, name, cat, price, stock);
            newP.setRating(rating);
            newP.setNote(note);
            new Thread(() -> {
                try {
                    if (isEditMode)
                        apiClient.update(newP.getId(), newP);
                    else
                        apiClient.create(newP);
                    Platform.runLater(this::closeWindow);
                } catch (Exception ex) {
                    Platform.runLater(() -> errorLabel.setText(ex.getMessage()));
                }
            }).start();

        } catch (NumberFormatException ex) {
            errorLabel.setText("Check numeric fields format!");
        } catch (Exception ex) {
            errorLabel.setText(ex.getMessage());
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) idField.getScene().getWindow();
        stage.close();
    }
}
