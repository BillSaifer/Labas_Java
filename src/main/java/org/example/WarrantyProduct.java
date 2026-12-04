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
    public String validate() {
        String errors = super.validate();
        if (warrantyPeriod < 0) {
            return errors + "Warranty period must be >= 0\n";
        }
        return errors;
    }
}