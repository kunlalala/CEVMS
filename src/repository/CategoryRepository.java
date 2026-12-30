package repository;

import model.EventCategory;
import exception.DataAccessException;
import util.IdGenerator;


/**
 * Repository for EventCategory records. TODO: file path and line parsing.
 */
public class CategoryRepository extends FileRepository<EventCategory> {
    public CategoryRepository() {
        super("categories.txt", EventCategory::fromFileString, EventCategory::toFileString, EventCategory::getId);
    }


    public String nextId() throws DataAccessException {
        return nextId(IdGenerator.PREFIX_CATEGORY);
    }
}
