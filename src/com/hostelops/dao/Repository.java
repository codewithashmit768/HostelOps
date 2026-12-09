package com.hostelops.dao;

import com.hostelops.model.Identifiable;

import java.util.List;
import java.util.Optional;

/**
 * Generic CRUD contract shared by every DAO.
 * T is bounded: it must be an Identifiable entity.
 */
public interface Repository<T extends Identifiable> {

    Optional<T> findById(int id);

    List<T> findAll();

    /** Inserts the entity and sets its generated id. */
    T save(T entity);

    void update(T entity);

    boolean delete(int id);

    /** Default method: available to every implementation for free. */
    default boolean exists(int id) {
        return findById(id).isPresent();
    }

    default int count() {
        return findAll().size();
    }
}
