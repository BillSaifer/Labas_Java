package org.example.serialization;

public class MigrationService {
    public static final int CURRENT_VERSION = 3;
    public static final int RATING_DEFAULT = 5;
    public static final String NOTE_DEFAULT = " ";

    public static CatalogDTO migrate(CatalogDTO catalog) {
        if (catalog.schemaVersion > CURRENT_VERSION) {
            throw new IllegalArgumentException("Файл создан в будущей версии (v" + catalog.schemaVersion + "). Обновите приложение.");
        }
        if (catalog.products == null) return catalog;
        if (catalog.schemaVersion < 2) {
            for (ProductDTO p : catalog.products) {
                if (p.rating == null) {
                    p.rating = RATING_DEFAULT;
                }
            }
        }
        if (catalog.schemaVersion < 3) {
            for (ProductDTO p : catalog.products) {
                if (p.note == null) {
                    p.note = NOTE_DEFAULT;
                }
            }
        }
        catalog.schemaVersion = CURRENT_VERSION;
        return catalog;
    }

    public static CatalogDTO downgrade(CatalogDTO catalog, int targetVersion) {
        if (catalog.products != null) {
            for (ProductDTO p : catalog.products) {
                if (targetVersion < 3) {
                    p.note = null;
                }
                if (targetVersion < 2) {
                    p.rating = null;
                }
            }
        }
        catalog.schemaVersion = targetVersion;
        return catalog;
    }
}