package org.example;

public interface EntityStore<K, T> {
    void add(K key, T entity);          // Вставка по ключу
    T findByKey(K key);                 // Поиск по ключу
    boolean removeByKey(K key);         // Удаление по ключу
    int size();                         // Количество элементов
    void clear();                       // Очистка дерева
    Object[] toArray();                 // Выгрузка в массив для таблицы
}
