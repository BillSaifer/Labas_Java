package org.example;
import java.util.List;

public class WarrantyProduct extends Product implements Editable {
    private int warrantyPeriod;

    public WarrantyProduct(int id, String name, Category category, double price, int stock, int warrantyPeriod) {
        super(id, name, category, price, stock);
        this.warrantyPeriod = warrantyPeriod;
    }
    //Сеттеры
    public void setWarrantyPeriod(int warrantyPeriod) { this.warrantyPeriod = warrantyPeriod; }
    //Гетеры (Ха)
    public int getWarrantyPeriod() { return warrantyPeriod; }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();
        if (warrantyPeriod < 0) {
            errors.add("Warranty period must be greater than 0");
        }
        return errors;
    }
}