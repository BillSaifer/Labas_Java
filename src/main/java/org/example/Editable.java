package org.example;

public interface Editable {
    /** @return строку с ошибками (разделитель \n); пустая строка = ошибок нет */
    String validate();
}