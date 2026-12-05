package org.example;
import org.example.serialization.*;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.FileChooser;
import javafx.scene.Node;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.Paths;


public class MainController {
    private static final String CSV_PATH = "products.csv";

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
    @FXML private Button refreshButton;
    @FXML private Button saveButton;
    @FXML private Button importButton;
    @FXML private Button exportButton;
    @FXML private Button generateButton;
    @FXML private Button rangeScanButton;
    @FXML private Button statsButton;
    @FXML private Button comparisonButton;
    @FXML private Button benchmarkButton;
    @FXML private BTreeVisualizer visualizer;
    @FXML private ProgressBar progressBar;
    @FXML private Button cancelButton;
    private Task<Void> generationTask;

    private BTreeStore store = new BTreeStore();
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

        tableView.getSelectionModel().selectedItemProperty().addListener((obs, oldSel, newSel) -> {
            editButton.setDisable(newSel == null || newSel instanceof DiscontinuedProduct);
        });

        progressBar.setVisible(false);
        asyncLoadData();
    }

    private void updateTableFromStore() {
        masterList.setAll(store.getAllAsArray());
        if (visualizer != null) {
            visualizer.setTree(store);
            visualizer.setWidth(visualizer.getTreeWidth());
            visualizer.setHeight(visualizer.getTreeHeight());
            visualizer.draw();
        }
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
            controller.setContext(product, store);
            tableView.refresh();

            dialogStage.showAndWait();
            updateTableFromStore();
        } catch (IOException e) {
            showError("System Error", "Failed to open layout: " + e.getMessage());
        }
    }

    @FXML
    private void asyncLoadData() {
        setButtonsState(true);
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() {
                CsvLoader loader = new CsvLoader();
                store.clear();
                loader.load(Paths.get(CSV_PATH), store);
                return null;
            }
        };
        task.setOnSucceeded(e -> {
            updateTableFromStore();
            setButtonsState(false);
        });
        task.setOnFailed(e -> {
            setButtonsState(false);
            showError("Load Error", task.getException().getMessage());
        });
        new Thread(task).start();
    }

    @FXML
    private void asyncSaveData() {
        Task<Void> task = new Task<>() {
            @Override
            protected Void call() throws Exception {
            try (BufferedWriter writer = Files.newBufferedWriter(Paths.get(CSV_PATH))) {
                writer.write("TYPE;ID;NAME;CATEGORY;PRICE;STOCK;WARRANTY");
                writer.newLine();
                Product[] products = store.getAllAsArray();
                for (Product p : products) {
                    String type = "BASE";
                    int warranty = 0;
                    if (p instanceof WarrantyProduct) {
                        type = "WARRANTY";
                        warranty = ((WarrantyProduct) p).getWarrantyPeriod();
                    } else if (p instanceof DiscontinuedProduct) {
                        type = "DISCONTINUED";
                    }
                    String priceStr = String.valueOf(p.getPrice()).replace(',', '.');
                    String line = String.format("%s;%d;%s;%s;%s;%d;%d",
                            type, p.getId(), p.getName(), p.getCategory().name(), priceStr, p.getStock(), warranty);
                    writer.write(line);
                    writer.newLine();
                }
            }
                return null;
            }
        };
        task.setOnSucceeded(e -> setButtonsState(false));
        task.setOnFailed(e -> {
            setButtonsState(false);
            showError("Save Error", task.getException().getMessage());
        });
        new Thread(task).start();
    }

    @FXML
    private void handleGenerateData() {
        TextInputDialog dialog = new TextInputDialog("10");
        dialog.setHeaderText("Введите количество элементов:");
        int count = Integer.parseInt(dialog.showAndWait().orElse("0"));
        if (count <= 0) return;
        progressBar.setVisible(true);
        progressBar.setProgress(0);
        cancelButton.setVisible(true);
        setButtonsState(true);
        generationTask = new Task<>() {
            @Override
            protected Void call() {
                for (int i = 0; i < count; i++) {
                    if (isCancelled()) break;
                    int id = (int) (Math.random() * 1000000);
                    if (store.findByKey(id) == null) {
                        store.add(id, new Product(id, "Gen_" + id, Category.ELECTRONICS, 100.0, 10));
                    }

                    if (i % 1000 == 0) updateProgress(i, count);
                }
                return null;
            }
        };
        generationTask.progressProperty().addListener((obs, o, n) -> progressBar.setProgress(n.doubleValue()));
        generationTask.setOnSucceeded(e -> {
            resetGenerationUI();
            updateTableFromStore();
        });
        generationTask.setOnCancelled(e -> {
            resetGenerationUI();
            updateTableFromStore();
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Отмена");
            alert.setHeaderText(null);
            alert.setContentText("Генерация была успешно отменена.\nСгенерировано элементов: " + store.size());
            alert.showAndWait();
        });
        generationTask.setOnFailed(e -> {
            resetGenerationUI();
            showError("Ошибка", generationTask.getException().getMessage());
        });
        new Thread(generationTask).start();
    }

    @FXML
    private void handleCancelGeneration() {
        if (generationTask != null && generationTask.isRunning()) {
            generationTask.cancel();
        }
    }

    private void resetGenerationUI() {
        progressBar.setVisible(false);
        cancelButton.setVisible(false);
        setButtonsState(false);
    }

    @FXML
    private void handleRangeScan() {
        TextInputDialog startDialog = new TextInputDialog("0");
        startDialog.setHeaderText("Начальный артикул:");
        int start = Integer.parseInt(startDialog.showAndWait().orElse("0"));

        TextInputDialog endDialog = new TextInputDialog("999999");
        endDialog.setHeaderText("Конечный артикул:");
        int end = Integer.parseInt(endDialog.showAndWait().orElse("999999"));

        Product[] result = store.rangeScan(start, end);
        StringBuilder sb = new StringBuilder("Найдено: " + result.length + " элементов\n");
        for (int i = 0; i < Math.min(result.length, 10); i++) {
            sb.append(result[i].getId()).append(": ").append(result[i].getName()).append("\n");
        }
        if (result.length > 10) sb.append("...");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Результат скана");
        alert.setContentText(sb.toString());
        alert.showAndWait();
    }

    @FXML
    private void handleStats() {
        NodeFillStats stats = store.getFillStats();
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Статистика B-дерева");
        alert.setHeaderText(null);
        alert.initOwner(tableView.getScene().getWindow());
        var cssUrl = getClass().getResource("/org/example/styles.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        }
        alert.getDialogPane().getStyleClass().add("root");
        alert.getDialogPane().setStyle("-fx-background-color: #0b0f19;");
        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(10);
        grid.setPadding(new javafx.geometry.Insets(20));
        Label title = new Label("📊 Анализ заполненности");
        title.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #a855f7;");
        grid.add(title, 0, 0, 2, 1);
        grid.add(new Label("Всего узлов:"), 0, 1);
        Label nodesLbl = new Label(String.valueOf(stats.totalNodes()));
        nodesLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        grid.add(nodesLbl, 1, 1);
        grid.add(new Label("Всего ключей:"), 0, 2);
        Label keysLbl = new Label(stats.totalKeys() + " / " + stats.maxCapacity());
        keysLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        grid.add(keysLbl, 1, 2);
        grid.add(new Label("Заполненность:"), 0, 3);
        ProgressBar fillBar = new ProgressBar(stats.fillPercent() / 100.0);
        fillBar.setPrefWidth(200);
        fillBar.setStyle("-fx-accent: #00ff99;");
        grid.add(fillBar, 1, 3);
        Label percentLbl = new Label(String.format("%.1f%%", stats.fillPercent()));
        percentLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold; -fx-font-size: 11px;");
        grid.add(percentLbl, 2, 3);
        Separator sep = new Separator();
        sep.setStyle("-fx-background-color: #3e3e42;");
        grid.add(sep, 0, 4, 3, 1);
        Label distTitle = new Label("Распределение ключей в узлах:");
        distTitle.setStyle("-fx-font-weight: bold; -fx-text-fill: #cccccc;");
        grid.add(distTitle, 0, 5, 3, 1);
        grid.add(new Label("• Узлы с 1 ключом (33%):"), 0, 6);
        grid.add(new Label(String.valueOf(stats.nodesWith1Key())), 1, 6);
        grid.add(new Label("• Узлы с 2 ключами (67%):"), 0, 7);
        grid.add(new Label(String.valueOf(stats.nodesWith2Keys())), 1, 7);
        grid.add(new Label("• Узлы с 3 ключами (100%):"), 0, 8);
        grid.add(new Label(String.valueOf(stats.nodesWith3Keys())), 1, 8);
        for (Node n : grid.getChildren()) {
            if (n instanceof Label && !n.getStyle().contains("font-size")) {
                n.setStyle("-fx-text-fill: #d4d4d4;");
            }
        }
        alert.getDialogPane().setContent(grid);
        Button okButton = (Button) alert.getDialogPane().lookupButton(ButtonType.OK);
        if (okButton != null) {
            okButton.setStyle("-fx-background-color: #0e639c; -fx-text-fill: white; -fx-font-weight: bold;");
        }
        alert.showAndWait();
    }
    @FXML
    private void handleFormatComparison() {
        int N = 10000;//элементов для теста
        int RUNS = 5; //прогонов для усреднения
        Product[] testData = new Product[N];
        for (int i = 0; i < N; i++) {
            testData[i] = new Product(i, "Test_Product_" + i, Category.ELECTRONICS, 99.99, 10);
        }
        DataSerializer[] serializers = {
                new BinarySerializer(),
                new JsonSerializer()
        };
        StringBuilder report = new StringBuilder();
        report.append(String.format("%-15s | %-12s | %-12s | %-12s\n", "Формат", "Размер", "Ср. сохра.", "Ср. загрузка"));
        report.append("-".repeat(60)).append("\n");
        for (DataSerializer serializer : serializers) {
            String ext = serializer.getFormatName().contains("JSON") ? ".json" : ".bin";
            File tempFile = new File("build/benchmark_temp" + ext);
            long totalSaveTime = 0;
            long totalLoadTime = 0;
            try {
                for (int i = 0; i < RUNS; i++) {
                    long startSave = System.nanoTime();
                    serializer.save(testData, tempFile, MigrationService.CURRENT_VERSION);
                    totalSaveTime += (System.nanoTime() - startSave);
                    long startLoad = System.nanoTime();
                    serializer.load(tempFile);
                    totalLoadTime += (System.nanoTime() - startLoad);
                }
                long fileSizeKb = Files.size(tempFile.toPath()) / 1024;
                double avgSaveMs = (totalSaveTime / (double) RUNS) / 1_000_000.0;
                double avgLoadMs = (totalLoadTime / (double) RUNS) / 1_000_000.0;
                report.append(String.format("%-15s | %-9d КБ | %-9.1f мс | %-9.1f мс\n",
                        serializer.getFormatName(), fileSizeKb, avgSaveMs, avgLoadMs));
            } catch (Exception e) {
                report.append(serializer.getFormatName()).append(" | Ошибка: ").append(e.getMessage()).append("\n");
            } finally {
                if (tempFile.exists()) {
                    tempFile.delete();
                }
            }
        }
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Сравнение форматов");
        alert.setHeaderText("Результаты тестирования (" + N + " элементов, " + RUNS + " прогонов)");
        alert.initOwner(tableView.getScene().getWindow());
        var cssUrl = getClass().getResource("/org/example/styles.css");
        if (cssUrl != null) {
            alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
            alert.getDialogPane().getStyleClass().add("root");
        }
        alert.getDialogPane().setStyle("-fx-background-color: #0b0f19;");
        TextArea textArea = new TextArea(report.toString());
        textArea.setEditable(false);
        textArea.setFont(javafx.scene.text.Font.font("Consolas", 14));
        textArea.setStyle("-fx-control-inner-background: #0f172a; -fx-text-fill: #00ff99;");
        alert.getDialogPane().setContent(textArea);
        alert.showAndWait();
    }

    @FXML
    private void handleBenchmark() {
        StringBuilder sb = new StringBuilder();
        int N = 10000;

        BTreeStore benchStore = new BTreeStore();
        long start = System.nanoTime();
        for (int i = 0; i < N; i++) {
            benchStore.add(i, new Product(i, "p", Category.ELECTRONICS, 1, 1));
        }
        long end = System.nanoTime();
        sb.append("Вставка ").append(N).append(": ").append((end - start) / 1_000_000.0).append(" ms\n");

        start = System.nanoTime();
        for (int i = 0; i < N; i++) benchStore.findByKey(i);
        end = System.nanoTime();
        sb.append("Поиск ").append(N).append(": ").append((end - start) / 1_000_000.0).append(" ms\n");

        start = System.nanoTime();
        for (int i = 0; i < N; i++) benchStore.removeByKey(i);
        end = System.nanoTime();
        sb.append("Удаление ").append(N).append(": ").append((end - start) / 1_000_000.0).append(" ms\n");

        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Замеры");
        alert.setContentText(sb.toString());
        alert.showAndWait();
    }

    @FXML
    private void handleExport() {
        ChoiceDialog<String> versionDialog = new ChoiceDialog<>("Текущая (v3)",
                "v1 (без рейтинга/заметок)",
                "v2 (с рейтингом)",
                "Текущая (v3)");
        versionDialog.setTitle("Сохранение");
        versionDialog.setHeaderText("Выберите версию формата для сохранения:");

        var cssUrl = getClass().getResource("/org/example/styles.css");
        if (cssUrl != null) versionDialog.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
        String choice = versionDialog.showAndWait().orElse(null);
        if (choice == null) return;
        int targetVersion = choice.contains("v1") ? 1 : (choice.contains("v2") ? 2 : 3);
        if (targetVersion < 3) {
            Alert warn = new Alert(Alert.AlertType.WARNING);
            warn.setTitle("Внимание");
            warn.setHeaderText("Сохранение в старую версию!");
            warn.setContentText("Поля 'Рейтинг' и 'Заметка' будут потеряны безвозвратно. Продолжить?");
            if (cssUrl != null) warn.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
            if (warn.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
                return;
            }
        }

        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Сохранить данные");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Binary Files (*.bin)", "*.bin"),
                new FileChooser.ExtensionFilter("JSON Files (*.json)", "*.json")
        );

        File file = fileChooser.showSaveDialog(tableView.getScene().getWindow());
        if (file == null) return;

        DataSerializer serializer = file.getName().endsWith(".json")
                ? new JsonSerializer() : new BinarySerializer();

        try {
            Product[] data = store.getAllAsArray();
            serializer.save(data, file, targetVersion);
            showInfo("Успех", "Данные сохранены в формате версии " + targetVersion);
        } catch (IOException e) {
            showError("Ошибка доступа", "Не удалось записать файл. Проверьте права доступа.\n" + e.getMessage());
        } catch (Exception e) {
            showError("Ошибка сохранения", e.getMessage());
        }
    }

    @FXML
    private void handleImport() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Загрузить данные");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Все поддерживаемые", "*.bin", "*.json"),
                new FileChooser.ExtensionFilter("Binary Files (*.bin)", "*.bin"),
                new FileChooser.ExtensionFilter("JSON Files (*.json)", "*.json")
        );

        File file = fileChooser.showOpenDialog(tableView.getScene().getWindow());
        if (file == null) return;

        DataSerializer serializer = file.getName().endsWith(".json")
                ? new JsonSerializer() : new BinarySerializer();

        try {
            int fileVersion = serializer.getFileVersion(file);
            if (fileVersion < MigrationService.CURRENT_VERSION) {
                Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
                alert.setTitle("Миграция данных");
                alert.setHeaderText("Обнаружен файл версии " + fileVersion);
                alert.setContentText("Выполнить миграцию до версии " + MigrationService.CURRENT_VERSION + "?");
                var cssUrl = getClass().getResource("/org/example/styles.css");
                if (cssUrl != null) alert.getDialogPane().getStylesheets().add(cssUrl.toExternalForm());
                if (alert.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return;
            }
            Product[] loadedData = serializer.load(file);
            store.clear();
            for (Product p : loadedData) {
                store.add(p.getId(), p);
            }
            updateTableFromStore();
            showInfo("Успех", "Загружено элементов: " + loadedData.length+ " (Версия файла: " + fileVersion + ")");
        } catch (FileNotFoundException e) {
            showError("Файл не найден", "Указанный файл был удален или перемещен.");
        } catch (InvalidClassException e) {
            showError("Ошибка версии", "Версия файла не совместима с текущей версией программы.");
        } catch (com.fasterxml.jackson.core.JsonParseException e) {
            showError("Ошибка формата", "Файл содержит некорректный JSON и был поврежден.");
        } catch (Exception e) {
            showError("Ошибка загрузки", "Файл поврежден или имеет неверный формат.\n" + e.getMessage());
        }
    }

    private void setButtonsState(boolean disabled) {
        refreshButton.setDisable(disabled);
        saveButton.setDisable(disabled);
        addButton.setDisable(disabled);
        importButton.setDisable(disabled);
        exportButton.setDisable(disabled);
        generateButton.setDisable(disabled);
        rangeScanButton.setDisable(disabled);
        statsButton.setDisable(disabled);
        benchmarkButton.setDisable(disabled);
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
