package repository;

import exception.DataAccessException;
import util.FileUtil;
import util.IdGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Generic base class for reading and writing a .txt file.
 *
 * Every concrete repository must configure this base class in its constructor:
 *   public EventRepository() {
 *       super("events.txt", Event::fromFileString, Event::toFileString, Event::getId);
 *   }
 *
 * - Missing file is treated as an empty list.
 * - Malformed line throws DataAccessException (no silent corruption).
 * - Every add/update/delete saves immediately (atomic write in FileUtil).
 */
public abstract class FileRepository<T> {

    private final String fileName;
    private final Function<String, T> lineParser;
    private final Function<T, String> lineFormatter;
    private final Function<T, String> idExtractor;

    protected FileRepository() {
        this(null, null, null, null);
    }

    protected FileRepository(String fileName,
                             Function<String, T> lineParser,
                             Function<T, String> lineFormatter,
                             Function<T, String> idExtractor) {
        this.fileName = fileName;
        this.lineParser = lineParser;
        this.lineFormatter = lineFormatter;
        this.idExtractor = idExtractor;
    }

    private void ensureConfigured() {
        if (fileName == null || lineParser == null || lineFormatter == null || idExtractor == null) {
            throw new UnsupportedOperationException(getClass().getSimpleName()
                    + " is not configured yet. Call super(fileName, parser, formatter, idExtractor) in its constructor.");
        }
    }

    protected String getFileName() {
        return fileName;
    }

    public List<T> loadAll() throws DataAccessException {
        ensureConfigured();
        List<String> lines = FileUtil.readLines(fileName);
        List<T> items = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line == null || line.trim().isEmpty()) {
                continue;
            }
            try {
                T item = lineParser.apply(line);
                if (item != null) {
                    items.add(item);
                }
            } catch (RuntimeException e) {
                throw new DataAccessException("Malformed record in " + fileName
                        + " at line " + (i + 1) + ": " + e.getMessage());
            }
        }
        return items;
    }

    public void saveAll(List<T> items) throws DataAccessException {
        ensureConfigured();
        List<String> lines = new ArrayList<>();
        if (items != null) {
            for (T item : items) {
                if (item != null) {
                    lines.add(lineFormatter.apply(item));
                }
            }
        }
        FileUtil.writeLines(fileName, lines);
    }

    public T findById(String id) throws DataAccessException {
        ensureConfigured();
        if (id == null) {
            return null;
        }
        for (T item : loadAll()) {
            if (id.equals(idExtractor.apply(item))) {
                return item;
            }
        }
        return null;
    }

    public boolean existsById(String id) throws DataAccessException {
        return findById(id) != null;
    }

    // Query method, just like WHERE in sql, defind the rule in predicate, return all obejct which is true
    public List<T> findBy(Predicate<T> predicate) throws DataAccessException {
        List<T> result = new ArrayList<>();
        for (T item : loadAll()) {
            if (predicate.test(item)) {
                result.add(item);
            }
        }
        return result;
    }

    public void add(T item) throws DataAccessException {
        ensureConfigured();
        if (item == null) {
            throw new DataAccessException("Cannot add a null record.");
        }
        List<T> items = loadAll();
        String id = idExtractor.apply(item);
        if (id != null) {
            for (T existing : items) {
                if (id.equals(idExtractor.apply(existing))) {
                    throw new DataAccessException("Duplicate ID: " + id);
                }
            }
        }
        items.add(item);
        saveAll(items);
    }

    public void update(T item) throws DataAccessException {
        ensureConfigured();
        if (item == null) {
            throw new DataAccessException("Cannot update a null record.");
        }
        List<T> items = loadAll();
        String id = idExtractor.apply(item);
        boolean found = false;
        for (int i = 0; i < items.size(); i++) {
            if (id != null && id.equals(idExtractor.apply(items.get(i)))) {
                items.set(i, item);
                found = true;
                break;
            }
        }
        if (!found) {
            throw new DataAccessException("Record not found for update: " + id);
        }
        saveAll(items);
    }

    public boolean delete(String id) throws DataAccessException {
        ensureConfigured();
        if (id == null) {
            return false;
        }
        List<T> items = loadAll();
        int before = items.size();
        items.removeIf(item -> id.equals(idExtractor.apply(item)));
        if (items.size() == before) {
            return false;
        }
        saveAll(items);
        return true;
    }

    public List<String> findAllIds() throws DataAccessException {
        ensureConfigured();
        List<String> ids = new ArrayList<>();
        for (T item : loadAll()) {
            ids.add(idExtractor.apply(item));
        }
        return ids;
    }

    /**
     * Generates the next ID for this repository's file using the given prefix
     * (e.g. nextId(IdGenerator.PREFIX_EVENT) -> "E013").
     */
    public String nextId(String prefix) throws DataAccessException {
        return IdGenerator.nextId(prefix, findAllIds());
    }
}
