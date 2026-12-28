package com.example.tasks;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class TaskStoreTest {
    @Test
    void addToggleDelete() {
        TaskStore store = new TaskStore();
        long id = store.add("  Deploy  ").id();
        assertEquals("Deploy", store.all().get(0).title());
        assertTrue(store.toggle(id));
        assertTrue(store.all().get(0).done());
        assertTrue(store.delete(id));
        assertFalse(store.delete(id));
        assertFalse(store.toggle(id));
    }

    @Test
    void rejectsBadTitles() {
        TaskStore store = new TaskStore();
        assertThrows(IllegalArgumentException.class, () -> store.add(" "));
        assertThrows(IllegalArgumentException.class, () -> store.add(null));
        String tooLong = "x".repeat(121);
        assertThrows(IllegalArgumentException.class, () -> store.add(tooLong));
    }

    @Test
    void escapesJson() {
        assertEquals("a\\\"b\\\\c\\u000a", TaskServlet.escape("a\"b\\c\n"));
    }
}
