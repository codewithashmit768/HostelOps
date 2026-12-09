package com.hostelops.dao.memory;

import com.hostelops.dao.Repository;
import com.hostelops.model.Identifiable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Generic, thread-safe in-memory repository used in demo mode.
 * ConcurrentHashMap + AtomicInteger make it safe for the web server's
 * worker threads and the background escalation thread.
 */
public class InMemoryRepository<T extends Identifiable> implements Repository<T> {

    protected final Map<Integer, T> store = new ConcurrentHashMap<>();
    private final AtomicInteger sequence = new AtomicInteger(0);

    @Override
    public Optional<T> findById(int id) {
        return Optional.ofNullable(store.get(id));
    }

    @Override
    public List<T> findAll() {
        List<T> list = new ArrayList<>(store.values());
        list.sort(Comparator.comparingInt(Identifiable::getId));
        return list;
    }

    @Override
    public T save(T entity) {
        entity.setId(sequence.incrementAndGet());
        store.put(entity.getId(), entity);
        return entity;
    }

    @Override
    public void update(T entity) {
        store.put(entity.getId(), entity);
    }

    @Override
    public boolean delete(int id) {
        return store.remove(id) != null;
    }
}
