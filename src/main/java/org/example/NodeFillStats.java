package org.example;

public record NodeFillStats(
        int totalNodes,      // Всего узлов в дереве
        int totalKeys,       // Всего ключей (товаров)
        int maxCapacity,     // Максимально возможная вместимость (totalNodes * 3)
        int nodesWith1Key,   // Узлов с 1 ключом (заполнены на 33%)
        int nodesWith2Keys,  // Узлов с 2 ключами (заполнены на 67%)
        int nodesWith3Keys,  // Узлов с 3 ключами (заполнены на 100%)
        double fillPercent   // Общий процент заполненности дерева
) {
    @Override
    public String toString() {
        return String.format(
                "Узлов: %d | Ключей: %d/%d (%.1f%%) | Распределение: [1 ключ: %d, 2 ключа: %d, 3 ключа: %d]",
                totalNodes, totalKeys, maxCapacity, fillPercent, nodesWith1Key, nodesWith2Keys, nodesWith3Keys
        );
    }
}
