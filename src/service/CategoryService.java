package service;

import exception.CEVMSException;
import java.util.List;
import model.EventCategory;
import repository.CategoryRepository;
import util.SessionManager;
import model.enums.Role;
import util.Validator;
import exception.ValidationException;

/**
 * Manage event categories and capacity policies.
 * TODO: implement.
 */
public class CategoryService {
    private final CategoryRepository categoryRepository;

    private static final int MIN_CAPACITY = 1;
    private static final int MAX_CAPACITY = 500;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<EventCategory> getAllCategories() throws CEVMSException {
        SessionManager.requireLogin();
        return categoryRepository.loadAll();
    }

    public void addCategory(String name, String description, String capacity) throws CEVMSException {
        SessionManager.requireRole(Role.EVENT_MANAGER);

        String cleanName = Validator.requireText(name, "Category name");
        String cleanDescription = Validator.optionalText(description, "Category description");
        int cleanCapacity = Validator.parseInt(capacity, "Capacity", MIN_CAPACITY, MAX_CAPACITY);

        for (EventCategory existing : categoryRepository.loadAll()) {
            if (cleanName.equalsIgnoreCase(existing.getName())) {
                throw new ValidationException("Category name already exists.");

            }
        }

        String id = categoryRepository.nextId();
        EventCategory category = new EventCategory(id, cleanName, cleanDescription, cleanCapacity);
        categoryRepository.add(category);
    }

    public void updateCategory(String id, String name, String description, String capacity) throws CEVMSException {
        SessionManager.requireRole(Role.EVENT_MANAGER);

        String cleanName = Validator.requireText(name, "Category name");
        String cleanDescription = Validator.optionalText(description, "Category description");
        int cleanCapacity = Validator.parseInt(capacity, "Capacity", MIN_CAPACITY, MAX_CAPACITY);
        EventCategory category = categoryRepository.findById(id);
        if (category == null) {
            throw new ValidationException("Category not found.");
        }
        for (EventCategory existing : categoryRepository.loadAll()) {
            if (cleanName.equalsIgnoreCase(existing.getName()) && !id.equals(existing.getId())) {
                throw new ValidationException("Category name already exists.");
            }
        }

        category.setName(cleanName);
        category.setDescription(cleanDescription);
        category.setMaxCapacity(cleanCapacity);
        categoryRepository.update(category);
    }
}
