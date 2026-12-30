package repository;

import model.EventCategory;

/**
 * Repository for EventCategory records. TODO: file path and line parsing.
 */
public class CategoryRepository extends FileRepository<EventCategory> {
    public CategoryRepository() {
        super("categories.txt", EventCategory::fromFileString, EventCategory::toFileString, EventCategory::getId);
    }
}
