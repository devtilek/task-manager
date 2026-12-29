package com.taskmanager.taskmanager.entity;

import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskEntityMappingTest {

    @Test
    void declaresIndexForOwnerFilteredTaskQueries() {
        Table table = Task.class.getAnnotation(Table.class);

        assertTrue(table != null, "Task must declare its table mapping");
        assertTrue(Arrays.stream(table.indexes())
                .anyMatch(index -> hasOwnerColumn(index)),
                "Task table must declare an index on user_id");
    }

    private boolean hasOwnerColumn(Index index) {
        return "idx_tasks_user_id".equals(index.name())
                && "user_id".equals(index.columnList());
    }
}
