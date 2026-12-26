package org.example;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Modality;
import javafx.stage.Stage;
import org.example.client.HttpProductClient;
import org.example.client.ProductClient;

import java.io.File;
import java.io.IOException;
import java.util.List;

public class MainController {

    @FXML private TableView<Product> tableView;
    @FXML private TableColumn<Product, Integer> idCol;
    @FXML private TableColumn<Product, String> nameCol;
    @FXML private TableColumn<Product, Category> catCol;
    @FXML private TableColumn<Product, Double> priceCol;
    @FXML private TableColumn<Product, Integer> stockCol;
    @FXML private TableColumn<Product, Integer> ratingCol;
    @FXML private TableColumn<Product, String> noteCol;

    @FXML private Button addButton;
    @FXML private Button editButton;
    @FXML private Button deleteButton; // Убедитесь, что эта кнопка есть в FXML
    @FXML private Button refreshButton;
    @FXML private Button exportButton;
    @FXML private Button importButton;

    private final ProductClient apiClient = new HttpProductClient();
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
        ratingCol.setCellValueFactory(new PropertyValueFactory<>("rating"));
        noteCol.setCellValueFactory(new PropertyValueFactory<>("note"));

        editButton.setDisable(true);
        if (deleteButton != null) deleteButton.setDisable(true);

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            editButton.setDisable(newSel == null || newSel instanceof DiscontinuedProduct);
            if (deleteButton != null) deleteButton.setDisable(newSel == null);
        });

        refreshTable();
    }

    @FXML
    private void refreshTable() {
        Task<List<Product>> task = new Task<>() {
            @Override
            protected List<Product> call() throws Exception {
                return apiClient.getAll();
            }
        };
        task.setOnSucceeded(e -> masterList.setAll(task.getValue()));
        task.setOnFailed(e -> showError("Ошибка загрузки", task.getException().getMessage()));
        new Thread(task).start();
    }

    @FXML
    private void handleExport() {
        // 1. Спрашиваем формат
        ChoiceDialog<String> formatDialog = new ChoiceDialog<>("json", "json", "bin");
        formatDialog.setTitle("Экспорт");
        formatDialog.setHeaderText("Выберите формат файла:");
        String format = formatDialog.showAndWait().orElse(null);
        if (format == null) return;

        // 2. Выбираем, куда сохранить
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить файл");
        fileChooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter(format.toUpperCase() + " Files", "*." + format)
        );
        File file = fileChooser.showSaveDialog(tableView.getScene().getWindow());
        if (file == null) return;

        // 3. Скачиваем и сохраняем в фоновом потоке
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                byte[] data = apiClient.exportData(format);
                java.nio.file.Files.write(file.toPath(), data);
                return null;
            }
        };
        task.setOnSucceeded(e -> showInfo("Успех", "Данные экспортированы в " + file.getName()));
        task.setOnFailed(e -> showError("Ошибка экспорта", task.getException().getMessage()));
        new Thread(task).start();
    }

    @FXML
    private void handleImport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Загрузить файл");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Все поддерживаемые", "*.json", "*.bin"),
                new FileChooser.ExtensionFilter("JSON", "*.json"),
                new FileChooser.ExtensionFilter("Binary", "*.bin")
        );
        File file = fileChooser.showOpenDialog(tableView.getScene().getWindow());
        if (file == null) return;
        String format = file.getName().endsWith(".json") ? "json" : "bin";
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                byte[] data = java.nio.file.Files.readAllBytes(file.toPath());
                apiClient.importData(data, format);
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            refreshTable();
            showInfo("Успех", "Данные успешно импортированы с сервера!");
        });
        task.setOnFailed(e -> showError("Ошибка импорта", task.getException().getMessage()));
        new Thread(task).start();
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
        }
    }

    @FXML
    private void handleDelete() {
        Product selected = tableView.getSelectionModel().getSelectedItem();
        if (selected == null) return;

        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
                apiClient.delete(selected.getId());
                return null;
            }
        };
        task.setOnSucceeded(e -> refreshTable());
        task.setOnFailed(e -> showError("Ошибка удаления", task.getException().getMessage()));
        new Thread(task).start();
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
            controller.setContext(product, apiClient);

            dialogStage.showAndWait();
            refreshTable();
        } catch (IOException e) {
            showError("System Error", "Failed to open layout: " + e.getMessage());
        }
    }

    private void showError(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        var cssUrl = getClass().getResource("/org/example/styles.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
            alert.getDialogPane().getStyleClass().add("root");
        }
        alert.getDialogPane().setStyle("-fx-background-color: #0b0f19;");
        Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-weight: bold;");
        }
        alert.showAndWait();
    }

    private void showInfo(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        var cssUrl = getClass().getResource("/org/example/styles.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
            alert.getDialogPane().getStyleClass().add("root");
        }
        Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setStyle("-fx-background-color: #0e639c; -fx-text-fill: white; -fx-font-weight: bold;");
        }
        alert.showAndWait();
    }
}