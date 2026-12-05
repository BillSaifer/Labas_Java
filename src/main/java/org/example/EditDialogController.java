package org.example;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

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
    private BTreeStore store;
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

    public void setContext(Product product, BTreeStore store) {
        this.targetProduct = product;
        this.store = store;
        this.isEditMode = (product != null);

        if (isEditMode) {
            typeComboBox.setDisable(true);
            idField.setDisable(true);

            idField.setText(String.valueOf(targetProduct.getId()));
            nameField.setText(targetProduct.getName());
            categoryComboBox.setValue(targetProduct.getCategory());
            priceField.setText(String.valueOf(targetProduct.getPrice()));
            stockField.setText(String.valueOf(targetProduct.getStock()));

            if (targetProduct instanceof WarrantyProduct) {
                typeComboBox.setValue("Warranty Product");
                warrantyField.setText(String.valueOf(((WarrantyProduct) targetProduct).getWarrantyPeriod()));
            } else {
                warrantyField.setText("N/A");
            }
        }
        ratingField.setText(targetProduct.getRating() != null ? String.valueOf(targetProduct.getRating()) : "");
        noteField.setText(targetProduct.getNote() != null ? targetProduct.getNote() : "");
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
            String name = nameField.getText();
            Category cat = categoryComboBox.getValue();
            double price = Double.parseDouble(priceField.getText());
            int stock = Integer.parseInt(stockField.getText());
            Integer rating = ratingField.getText().trim().isEmpty() ? null : Integer.parseInt(ratingField.getText());
            String note = noteField.getText().trim().isEmpty() ? null : noteField.getText();

            if (isEditMode) {
                targetProduct.setName(name);
                targetProduct.setCategory(cat);
                targetProduct.setPrice(price);
                targetProduct.setStock(stock);
                targetProduct.setRating(rating);
                targetProduct.setNote(note);
                if (targetProduct instanceof WarrantyProduct) {
                    ((WarrantyProduct) targetProduct).setWarrantyPeriod(Integer.parseInt(warrantyField.getText()));
                }

                String errors = targetProduct.validate();
                if (errors.isEmpty()) {
                    store.removeByKey(targetProduct.getId());
                    store.add(targetProduct.getId(), targetProduct);
                    closeWindow();
                } else {
                    errorLabel.setText(errors.split("\n")[0]);
                }

            } else {
                int id = Integer.parseInt(idField.getText());
                if (store.findByKey(id) != null) {
                    errorLabel.setText("ID must be unique!");
                    return;
                }

                Product newP = "Warranty Product".equals(typeComboBox.getValue())
                        ? new WarrantyProduct(id, name, cat, price, stock, Integer.parseInt(warrantyField.getText()))
                        : new Product(id, name, cat, price, stock);
                String ratingText = ratingField.getText().trim();
                String noteText = noteField.getText().trim();
                newP.setRating(ratingText.isEmpty() ? null : Integer.parseInt(ratingText));
                newP.setNote(noteText.isEmpty() ? null : noteText);
                String errors = newP.validate();
                if (errors.isEmpty()) {
                    store.add(id, newP);
                    closeWindow();
                } else {
                    errorLabel.setText(errors.split("\n")[0]);
                }
            }
        } catch (NumberFormatException ex) {
            errorLabel.setText("Check numeric fields format!");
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
