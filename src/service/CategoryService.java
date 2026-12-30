package service;

import exception.CEVMSException;
import java.util.List;
import model.EventCategory;
import repository.CategoryRepository;
import util.SessionManager;

/**
 * Manage event categories and capacity policies.
 * TODO: implement.
 */
public class CategoryService {
    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<EventCategory> getAllCategories() throws CEVMSException {
        SessionManager.requireLogin();
        return categoryRepository.loadAll();
    }
}
