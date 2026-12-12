package org.example;
import org.springframework.stereotype.Component;

@Component
public class BTreeStore implements EntityStore<Integer, Product> {
    private static final int T = 2;                 //Минимальная степень (порядок 4)
    private static final int MAX_KEYS = 2 * T - 1;  //3 ключа
    private static final int MAX_CHILDREN = 2 * T;  //4 потомка

    public static class Node {
        int[] keys = new int[MAX_KEYS];
        Product[] values = new Product[MAX_KEYS];
        Node[] children = new Node[MAX_CHILDREN];
        int n = 0;
        boolean leaf = true;
    }

    private Node root;
    private int size;

    //Для визуализации (подсветка пути)
    private Node[] lastVisitedPath = new Node[100];
    private int visitedCount = 0;

    public BTreeStore() {
        root = new Node();
        size = 0;
    }

    private void addVisited(Node node) {
        if (visitedCount < lastVisitedPath.length) {
            lastVisitedPath[visitedCount++] = node;
        }
    }

    public void clearVisited() { visitedCount = 0; }

    public Node[] getVisitedPath() {
        Node[] result = new Node[visitedCount];
        System.arraycopy(lastVisitedPath, 0, result, 0, visitedCount);
        return result;
    }

    @Override
    public synchronized void add(Integer key, Product entity) {
        if (key == null || entity == null) return;
        clearVisited();

        Node r = root;
        if (r.n == MAX_KEYS) {
            Node s = new Node();
            root = s;
            s.leaf = false;
            s.children[0] = r;
            splitChild(s, 0, r);
            insertNonFull(s, key, entity);
        } else {
            insertNonFull(r, key, entity);
        }
        size++;
    }

    private void insertNonFull(Node x, int k, Product val) {
        addVisited(x);
        int i = x.n - 1;
        if (x.leaf) {
            while (i >= 0 && k < x.keys[i]) {
                x.keys[i + 1] = x.keys[i];
                x.values[i + 1] = x.values[i];
                i--;
            }
            x.keys[i + 1] = k;
            x.values[i + 1] = val;
            x.n++;
        } else {
            while (i >= 0 && k < x.keys[i]) i--;
            i++;
            if (x.children[i].n == MAX_KEYS) {
                splitChild(x, i, x.children[i]);
                if (k > x.keys[i]) i++;
            }
            insertNonFull(x.children[i], k, val);
        }
    }

    private void splitChild(Node x, int i, Node y) {
        Node z = new Node();
        z.leaf = y.leaf;
        z.n = T - 1;
        for (int j = 0; j < T - 1; j++) {
            z.keys[j] = y.keys[j + T];
            z.values[j] = y.values[j + T];
        }
        if (!y.leaf) {
            for (int j = 0; j < T; j++) z.children[j] = y.children[j + T];
        }
        y.n = T - 1;
        for (int j = x.n; j >= i + 1; j--) x.children[j + 1] = x.children[j];
        x.children[i + 1] = z;
        for (int j = x.n - 1; j >= i; j--) {
            x.keys[j + 1] = x.keys[j];
            x.values[j + 1] = x.values[j];
        }
        x.keys[i] = y.keys[T - 1];
        x.values[i] = y.values[T - 1];
        x.n++;
    }

    @Override
    public synchronized Product findByKey(Integer key) {
        clearVisited();
        return search(root, key);
    }

    private Product search(Node x, int k) {
        addVisited(x);
        int i = 0;
        while (i < x.n && k > x.keys[i]) i++;
        if (i < x.n && k == x.keys[i]) return x.values[i];
        if (x.leaf) return null;
        return search(x.children[i], k);
    }

    @Override
    public synchronized boolean removeByKey(Integer key) {
        //Удаление через пересборку (допустимо для упрощения, но не O(log n))
        Product p = findByKey(key);
        if (p == null) return false;

        Product[] all = getAllAsArray();
        clear();
        for (Product prod : all) {
            if (prod.getId() != key) add(prod.getId(), prod);
        }
        return true;
    }

    @Override
    public int size() { return size; }

    @Override
    public void clear() {
        root = new Node();
        size = 0;
        clearVisited();
    }

    @Override
    public Object[] toArray() {
        return getAllAsArray();
    }

    public Product[] getAllAsArray() {
        Product[] result = new Product[size];
        int[] index = {0};
        traverse(root, result, index);
        return result;
    }

    private void traverse(Node x, Product[] result, int[] index) {
        if (x == null) return;
        int i;
        for (i = 0; i < x.n; i++) {
            if (!x.leaf) traverse(x.children[i], result, index);
            if (index[0] < result.length) result[index[0]++] = x.values[i];
        }
        if (!x.leaf) traverse(x.children[i], result, index);
    }

    //Доп операция: Диапазонный скан
    public Product[] rangeScan(int startId, int endId) {
        Product[] temp = new Product[size];
        int[] count = {0};
        rangeScanRecursive(root, startId, endId, temp, count);

        Product[] result = new Product[count[0]];
        System.arraycopy(temp, 0, result, 0, count[0]);
        return result;
    }

    private void rangeScanRecursive(Node x, int start, int end, Product[] result, int[] count) {
        if (x == null) return;
        int i;
        for (i = 0; i < x.n; i++) {
            if (!x.leaf) rangeScanRecursive(x.children[i], start, end, result, count);
            if (x.keys[i] >= start && x.keys[i] <= end) {
                result[count[0]++] = x.values[i];
            }
        }
        if (!x.leaf) rangeScanRecursive(x.children[i], start, end, result, count);
    }

    //Доп операция: Статистика
    public NodeFillStats getFillStats() {
        int[] stats = new int[2]; // [0] - узлов, [1] - ключей
        int[] counts = new int[4];
        collectStats(root, stats, counts);

        int maxCapacity = stats[0] * MAX_KEYS;
        double fillPercent = maxCapacity == 0 ? 0 : (double) stats[1] / maxCapacity * 100;

        return new NodeFillStats(stats[0], stats[1], maxCapacity, counts[1], counts[2], counts[3], fillPercent);
    }

    private void collectStats(Node x, int[] stats, int[] counts) {
        if (x == null) return;
        stats[0]++;
        stats[1] += x.n;
        if (x.n >= 1 && x.n <= 3) counts[x.n]++;

        if (!x.leaf) {
            for (int i = 0; i <= x.n; i++) collectStats(x.children[i], stats, counts);
        }
    }

    public Node getRoot() { return root; }
}