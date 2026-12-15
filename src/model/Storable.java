package model;

/**
 * Contract for every entity that is saved to a .txt file.
 */
public interface Storable {
    String toFileString();

    // TODO: decide how each entity is rebuilt from a line (e.g. a static fromFileString(String line) in each class).
}
