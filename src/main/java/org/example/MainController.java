package org.example;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class MainController {
    private static final String CSV_PATH = "products.csv";

    @FXML private TableView<Product> tableView;
    @FXML private TableColumn<Product, Integer> idCol;
    @FXML private TableColumn<Product, String> nameCol;
    @FXML private TableColumn<Product, Category> catCol;
    @FXML private TableColumn<Product, Double> priceCol;
    @FXML private TableColumn<Product, Integer> stockCol;

    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button refreshButton;
    @FXML private Button saveButton;

    private final ObservableList<Product> masterList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        tableView.setItems(masterList);
        tableView.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));
        catCol.setCellValueFactory(new PropertyValueFactory<>("category"));
        priceCol.setCellValueFactory(new PropertyValueFactory<>("price"));
        stockCol.setCellValueFactory(new PropertyValueFactory<>("stock"));

        editButton.setDisable(true);

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            editButton.setDisable(newSel == null || newSel instanceof DiscontinuedProduct);
        });

        asyncLoadData();
    }

    @FXML
    private void handleClearAndAdd() {
        openEditDialog(null);
    }

    @FXML
    private void handleEditRequested() {
        Product selected = tableView.getSelectionModel().getSelectedItem();
        if (selected != null && !(selected instanceof DiscontinuedProduct)) {
            openEditDialog(selected);
            tableView.getSelectionModel().clearSelection();
        }
    }

    private void openEditDialog(Product product) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("edit_dialog.fxml"));
            VBox page = loader.load();
            Stage dialogStage = new Stage();
            dialogStage.initModality(Modality.WINDOW_MODAL);
            dialogStage.initOwner(tableView.getScene().getWindow());

            dialogStage.initStyle(javafx.stage.StageStyle.TRANSPARENT);

            Scene scene = new Scene(page);
            scene.setFill(javafx.scene.paint.Color.TRANSPARENT);
            dialogStage.setScene(scene);

            EditDialogController controller = loader.getController();
            controller.setContext(product, masterList);
            tableView.refresh();

            dialogStage.showAndWait();
        } catch (IOException e) {
            showError("System Error", "Failed to open layout: " + e.getMessage());
        }
    }

    @FXML
    private void asyncLoadData() {
        setButtonsState(true);
        new Thread(() -> {
            try {
                CsvLoader loader = new CsvLoader();
                List<Product> loaded = loader.load(Paths.get(CSV_PATH));
                Platform.runLater(() -> {
                    masterList.clear();
                    masterList.addAll(loaded);
                    setButtonsState(false);
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    setButtonsState(false);
                    showError("Load Error", ex.getMessage());
                });
            }
        }).start();
    }

    @FXML
    private void asyncSaveData() {
        setButtonsState(true);
        new Thread(() -> {
            try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(CSV_PATH))) {
                writer.write("TYPE;ID;NAME;CATEGORY;PRICE;STOCK;WARRANTY");
                writer.newLine();
                for (Product p : masterList) {
                    String type = "BASE";
                    int warranty = 0;
                    if (p instanceof WarrantyProduct) {
                        type = "WARRANTY";
                        warranty = ((WarrantyProduct) p).getWarrantyPeriod();
                    } else if (p instanceof DiscontinuedProduct) {
                        type = "DISCONTINUED";
                    }
                    String line = String.format(java.util.Locale.US, "%s;%d;%s;%s;%.1f;%d;%d",
                            type, p.getId(), p.getName(), p.getCategory().name(), p.getPrice(), p.getStock(), warranty);
                    writer.write(line);
                    writer.newLine();
                }
                Platform.runLater(() -> setButtonsState(false));
            } catch (IOException ex) {
                Platform.runLater(() -> {
                    setButtonsState(false);
                    showError("Save Error", ex.getMessage());
                });
            }
        }).start();
    }

    private void setButtonsState(boolean disabled) {
        refreshButton.setDisable(disabled);
        saveButton.setDisable(disabled);
        addButton.setDisable(disabled);
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}
