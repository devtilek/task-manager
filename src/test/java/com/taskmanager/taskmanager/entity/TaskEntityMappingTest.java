package com.taskmanager.taskmanager.entity;

import jakarta.persistence.Index;
import jakarta.persistence.Table;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TaskEntityMappingTest {

    @Test
    void declaresIndexForOwnerFilteredTaskQueries() {
        Table table = Task.class.getAnnotation(Table.class);

        assertNotNull(table, "Task must declare its table mapping");
        assertTrue(Arrays.stream(table.indexes())
                .anyMatch(index -> "idx_tasks_user_id".equals(index.name())
                        && "user_id".equals(index.columnList())),
                "Task table must declare an index on user_id");
    }
}
