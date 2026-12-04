package org.example;

import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;

public class BTreeVisualizer extends Canvas {
    private BTreeStore tree;

    private static final double BOX_WIDTH = 60;         // Ширина ячейки под один ключ
    private static final double BOX_HEIGHT = 32;        // Высота узла
    private static final double LEVEL_HEIGHT = 90;      // Расстояние по вертикали между уровнями
    private static final double HORIZONTAL_GAP = 20;    // Отступ между поддеревьями

    public BTreeVisualizer() {
        super(1200, 800); // Начальный размер
    }

    public void setTree(BTreeStore tree) {
        this.tree = tree;
    }

    public void draw() {
        GraphicsContext gc = getGraphicsContext2D();
        gc.clearRect(0, 0, getWidth(), getHeight());
        if (tree == null || tree.getRoot() == null) return;

        BTreeStore.Node[] visited = tree.getVisitedPath();
        drawNode(gc, tree.getRoot(), getWidth() / 2, 50, visited);
    }

    public double getTreeWidth() {
        if (tree == null) return 800;
        return Math.min(4000, Math.max(800, computeWidth(tree.getRoot()) + 100));
    }

    public double getTreeHeight() {
        if (tree == null) return 600;
        return Math.min(3000, Math.max(600, 100 + LEVEL_HEIGHT * getDepth(tree.getRoot())));
    }

    // Рекурсивный расчет ширины поддерева
    private double computeWidth(BTreeStore.Node node) {
        if (node == null) return 0;
        double selfWidth = node.n * BOX_WIDTH;
        if (node.leaf) return selfWidth;

        double childrenWidth = 0;
        for (int i = 0; i <= node.n; i++) {
            childrenWidth += computeWidth(node.children[i]);
            if (i < node.n) childrenWidth += HORIZONTAL_GAP;
        }
        return Math.max(selfWidth, childrenWidth);
    }

    private int getDepth(BTreeStore.Node node) {
        if (node == null || node.leaf) return 1;
        int max = 0;
        for (int i = 0; i <= node.n; i++) {
            max = Math.max(max, getDepth(node.children[i]));
        }
        return max + 1;
    }

    private void drawNode(GraphicsContext gc, BTreeStore.Node node, double x, double y, BTreeStore.Node[] visited) {
        if (node == null) return;
        double totalWidth = node.n * BOX_WIDTH;
        double leftEdge = x - totalWidth / 2.0;
        boolean isVisited = false;
        for (BTreeStore.Node v : visited) {
            if (v == node) { isVisited = true; break; }
        }
        //Тень узла
        gc.setFill(Color.rgb(0, 0, 0, 0.5));
        gc.fillRoundRect(leftEdge + 3, y + 3, totalWidth, BOX_HEIGHT, 6, 6);
        //Заливка и обводка
        if (isVisited) {
            gc.setFill(Color.web("#064e3b"));
            gc.setStroke(Color.web("#00ff99"));
        } else {
            switch (node.n) {
                case 1:
                    gc.setFill(Color.web("#1e293b"));
                    gc.setStroke(Color.web("#475569"));
                    break;
                case 2:
                    gc.setFill(Color.web("#3b0764"));
                    gc.setStroke(Color.web("#a855f7"));
                    break;
                case 3:
                    gc.setFill(Color.web("#111827"));
                    gc.setStroke(Color.web("#a855f7"));
                    break;
                default:
                    gc.setFill(Color.web("#1e293b"));
                    gc.setStroke(Color.web("#475569"));
            }
        }
        gc.setLineWidth(2.0);
        gc.fillRoundRect(leftEdge, y, totalWidth, BOX_HEIGHT, 8, 8);
        gc.strokeRoundRect(leftEdge, y, totalWidth, BOX_HEIGHT, 8, 8);
        //Разделители между ключами внутри узла
        gc.setStroke(Color.web("#334155"));
        gc.setLineWidth(1.0);
        for (int i = 1; i < node.n; i++) {
            double divX = leftEdge + i * BOX_WIDTH;
            gc.strokeLine(divX, y + 5, divX, y + BOX_HEIGHT - 5);
        }
        //Текст ключей
        gc.setFill(Color.WHITE);
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        for (int i = 0; i < node.n; i++) {
            String text = String.valueOf(node.keys[i]);
            if (text.length() > 7) gc.setFont(Font.font("Segoe UI", 10));
            else if (text.length() > 5) gc.setFont(Font.font("Segoe UI", 12));
            else gc.setFont(Font.font("Segoe UI", 14));
            double textX = leftEdge + i * BOX_WIDTH + BOX_WIDTH / 2.0;
            double textY = y + BOX_HEIGHT / 2.0;
            gc.fillText(text, textX, textY);
        }
        //Отрисовка потомков и связей
        if (!node.leaf) {
            double[] childWidths = new double[node.n + 1];
            double totalChildrenWidth = 0;
            for (int i = 0; i <= node.n; i++) {
                childWidths[i] = computeWidth(node.children[i]);
                totalChildrenWidth += childWidths[i];
                if (i < node.n) totalChildrenWidth += HORIZONTAL_GAP;
            }
            double currentX = x - totalChildrenWidth / 2.0;
            for (int i = 0; i <= node.n; i++) {
                if (node.children[i] != null) {
                    double childCenterX = currentX + childWidths[i] / 2.0;
                    double childY = y + LEVEL_HEIGHT;
                    double startX = leftEdge + i * BOX_WIDTH;
                    double startY = y + BOX_HEIGHT;
                    //ломаная линия
                    double segmentHeight = (childY - startY) / (node.n + 2.0);
                    double midY = startY + segmentHeight * (i + 1);
                    gc.setStroke(Color.web("#475569"));
                    gc.setLineWidth(2.0);
                    gc.strokeLine(startX, startY, startX, midY);
                    gc.strokeLine(startX, midY, childCenterX, midY);
                    gc.strokeLine(childCenterX, midY, childCenterX, childY);
                    drawNode(gc, node.children[i], childCenterX, childY, visited);
                    currentX += childWidths[i] + HORIZONTAL_GAP;
                }
            }
        }
    }
}