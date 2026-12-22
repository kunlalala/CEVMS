package util;

import exception.DataAccessException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * File helpers: data folder path, read/write lines, null placeholder "-".
 */
public final class FileUtil {

    public static final String DATA_DIR = "data";
    public static final String NULL_PLACEHOLDER = "-";

    private FileUtil() {
    }

    public static Path dataPath(String fileName) {
        return Paths.get(DATA_DIR, fileName);
    }

    public static void ensureDataDir() throws DataAccessException {
        try {
            Files.createDirectories(Paths.get(DATA_DIR));
        } catch (IOException e) {
            throw new DataAccessException("Unable to create data folder: " + e.getMessage());
        }
    }

    /**
     * Reads all lines of a data file. A missing file is treated as empty.
     */
    public static List<String> readLines(String fileName) throws DataAccessException {
        Path path = dataPath(fileName);
        if (!Files.exists(path)) {
            return new ArrayList<>();
        }
        try {
            return new ArrayList<>(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new DataAccessException("Unable to read file " + fileName + ": " + e.getMessage());
        }
    }

    /**
     * Writes all lines to a data file using a temp file + replace (atomic when supported).
     * Write to a temp file first, then replace the original.
     * This keeps the original file from being left empty or half-written
     * if writing fails (crash, forced shutdown, disk full, I/O error).
     */
    public static void writeLines(String fileName, List<String> lines) throws DataAccessException {
        ensureDataDir();
        Path path = dataPath(fileName);
        Path temp = path.resolveSibling(path.getFileName().toString() + ".tmp");
        try {
            Files.write(temp, lines, StandardCharsets.UTF_8);
            try {
                // Replace the original file with the temp file in one step (ATOMIC = never half-replaced)
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) { 
                Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataAccessException("Unable to write file " + fileName + ": " + e.getMessage());
        }
    }

    /**
     * Splits one data line into fields, keeping empty trailing fields.
     */
    public static String[] splitLine(String line) {
        return line.split("\\|", -1);
    }

    /**
     * Use BEFORE SAVING to a file.
     * A missing value is written as "-" so the column is never empty
     * and the text "null" never ends up in the file.
     *
     * Examples:
     *   toField(null)          returns "-"
     *   toField("")            returns "-"
     *   toField("   ")         returns "-"
     *   toField("0123456789")  returns "0123456789"
     */
    public static String toField(String value) {
        if (value == null || value.trim().isEmpty()) {
            return NULL_PLACEHOLDER;
        }
        return value;
    }

    /**
     * Use AFTER READING from a file. Reverses toField():
     * "-" or blank means "no value", so null is returned.
     * Other text is returned with leading/trailing spaces removed.
     *
     * Examples:
     *   fromField("-")             returns null
     *   fromField("   ")           returns null
     *   fromField(null)            returns null
     *   fromField(" 0123456789 ")  returns "0123456789"
     *   fromField("012-345")       returns "012-345" (only a lone "-" means empty)
     */
    public static String fromField(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.equals(NULL_PLACEHOLDER)) {
            return null;
        }
        return trimmed;
    }

    public static boolean hasForbiddenCharacters(String value) {
        return value != null && (value.contains("|") || value.contains("\n") || value.contains("\r"));
    }

    /**
     * Joins values into one line separated by "|".
     * Accepts separate Strings or one String[] array.
     * Use toField() first for optional values; values must not contain "|".
     *
     * Example: joinFields("U001", "Ali", "-") returns "U001|Ali|-"
     */
    public static String joinFields(String... fields) {
        return String.join("|", Arrays.asList(fields));
    }
}
