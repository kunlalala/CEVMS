package model;

/**
 * Contract for every entity that is saved to a .txt file.
 * Each entity class must also provide:
 *   public static X fromFileString(String line)
 * Fields are separated by "|" and FileUtil.toField/fromField handle the "-" null value.
 */
public interface Storable {
    String getId();

    String toFileString();
}
