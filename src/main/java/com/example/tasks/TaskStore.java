package com.example.tasks;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Thread-safe in-memory storage. Data is lost when Tomcat restarts. */
public class TaskStore {
    static final int MAX_TITLE = 120;
    static final int MAX_TASKS = 500;
    private final Map<Long, Task> tasks = new LinkedHashMap<>();
    private long nextId = 1;

    public synchronized List<Task> all() {
        return new ArrayList<>(tasks.values());
    }

    public synchronized Task add(String title) {
        if (title == null || title.isBlank() || title.length() > MAX_TITLE) {
            throw new IllegalArgumentException("Title must be 1 to 120 characters");
        }
        if (tasks.size() >= MAX_TASKS) {
            throw new IllegalArgumentException("The list is full");
        }
        Task task = new Task(nextId++, title.strip(), false);
        tasks.put(task.id(), task);
        return task;
    }

    public synchronized boolean toggle(long id) {
        return tasks.computeIfPresent(id, (k, t) -> new Task(k, t.title(), !t.done())) != null;
    }

    public synchronized boolean delete(long id) {
        return tasks.remove(id) != null;
    }
}
