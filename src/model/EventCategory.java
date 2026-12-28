package model;

import util.FileUtil;

/**
 * Event category entity (name, description, default max capacity).
 * TODO: private fields, constructor, getters/setters, implements Storable.
 */
public class EventCategory implements Storable {
    private String id;
    private String name;
    private String description;
    private int maxCapacity;

    public EventCategory(String id, String name, String description, int maxCapacity) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.maxCapacity = maxCapacity;
    }

    @Override
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getMaxCapacity() {
        return maxCapacity;
    }

    public void setMaxCapacity(int maxCapacity) {
        this.maxCapacity = maxCapacity;
    }

    @Override
    public String toFileString() {
        return FileUtil.joinFields(
                id,
                name,
                FileUtil.toField(description),
                String.valueOf(maxCapacity));
    }
}