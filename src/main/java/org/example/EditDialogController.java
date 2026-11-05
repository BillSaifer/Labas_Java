package org.example;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.util.List;

public class EditDialogController {

    @FXML private ComboBox<String> typeComboBox;
    @FXML private TextField idField;
    @FXML private TextField nameField;
    @FXML private ComboBox<Category> categoryComboBox;
    @FXML private TextField priceField;
    @FXML private TextField stockField;
    @FXML private TextField warrantyField;
    @FXML private Label errorLabel;

    private Product targetProduct;
    private List<Product> mainList;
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

    public void setContext(Product product, List<Product> mainList) {
        this.targetProduct = product;
        this.mainList = mainList;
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

            if (isEditMode) {
                targetProduct.setName(name);
                targetProduct.setCategory(cat);
                targetProduct.setPrice(price);
                targetProduct.setStock(stock);
                if (targetProduct instanceof WarrantyProduct) {
                    ((WarrantyProduct) targetProduct).setWarrantyPeriod(Integer.parseInt(warrantyField.getText()));
                }

                List<String> errors = targetProduct.validate();
                if (errors.isEmpty()) {
                    int idx = mainList.indexOf(targetProduct);
                    if (idx != -1) mainList.set(idx, targetProduct);
                    closeWindow();
                } else {
                    errorLabel.setText(errors.get(0));
                }
            } else {
                int id = Integer.parseInt(idField.getText());
                for (Product p : mainList) {
                    if (p.getId() == id) { errorLabel.setText("ID must be unique!"); return; }
                }

                Product newP = "Warranty Product".equals(typeComboBox.getValue())
                        ? new WarrantyProduct(id, name, cat, price, stock, Integer.parseInt(warrantyField.getText()))
                        : new Product(id, name, cat, price, stock);

                List<String> errors = newP.validate();
                if (errors.isEmpty()) {
                    mainList.add(newP);
                    closeWindow();
                } else {
                    errorLabel.setText(errors.get(0));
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
