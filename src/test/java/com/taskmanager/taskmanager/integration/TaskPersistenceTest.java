package com.taskmanager.taskmanager.integration;

import com.taskmanager.taskmanager.dto.TaskDTO;
import com.taskmanager.taskmanager.dto.UserDTO;
import com.taskmanager.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.taskmanager.repository.TaskRepo;
import com.taskmanager.taskmanager.service.TaskService;
import com.taskmanager.taskmanager.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class TaskPersistenceTest {
    @Autowired UserService users;
    @Autowired TaskService tasks;
    @Autowired TaskRepo taskRepo;
    @Autowired EntityManager entityManager;

    @Test
    void taskSurvivesFlushAndReloadWithOwner() {
        UUID owner = createUser("Owner");
        TaskDTO created = tasks.addTask(request(owner, "First", "Details"));
        assertNotNull(created.getId());
        flushAndClear();

        TaskDTO loaded = tasks.getTaskById(created.getId());
        assertEquals(owner, loaded.getUserId());
        assertEquals("First", loaded.getTitle());
        assertEquals("Details", loaded.getDescription());
    }

    @Test
    void taskCanBeReassignedAndUpdated() {
        UUID first = createUser("First owner");
        UUID second = createUser("Second owner");
        UUID id = tasks.addTask(request(first, "Before", null)).getId();
        flushAndClear();

        tasks.updateTask(id, request(second, "After", "Updated"));
        flushAndClear();

        TaskDTO loaded = tasks.getTaskById(id);
        assertEquals(second, loaded.getUserId());
        assertEquals("After", loaded.getTitle());
        assertEquals("Updated", loaded.getDescription());
    }

    @Test
    void deletingUserRemovesOnlyTheirTasks() {
        UUID owner = createUser("Removed owner");
        UUID other = createUser("Remaining owner");
        UUID removed = tasks.addTask(request(owner, "Remove", null)).getId();
        UUID retained = tasks.addTask(request(other, "Keep", null)).getId();
        flushAndClear();

        users.deleteById(owner);
        flushAndClear();

        assertFalse(taskRepo.existsById(removed));
        assertTrue(taskRepo.existsById(retained));
        assertEquals(other, tasks.getTaskById(retained).getUserId());
    }

    @Test
    void deletedTaskCannotBeLoaded() {
        UUID owner = createUser("Owner");
        UUID id = tasks.addTask(request(owner, "Delete", null)).getId();
        flushAndClear();

        tasks.deleteById(id);
        flushAndClear();

        assertFalse(taskRepo.existsById(id));
        assertThrows(ResourceNotFoundException.class, () -> tasks.getTaskById(id));
    }

    @Test
    void filtersPersistedTasksByOwner() {
        UUID owner = createUser("Selected owner");
        UUID other = createUser("Other owner");
        UUID wanted = tasks.addTask(request(owner, "Include", null)).getId();
        tasks.addTask(request(other, "Exclude", null));
        flushAndClear();

        assertEquals(List.of(wanted), tasks.getTasksByUserId(owner).stream()
                .map(TaskDTO::getId)
                .toList());
        assertTrue(tasks.getTasksByUserId(UUID.randomUUID()).isEmpty());
    }

    @Test
    void rejectsTaskCreationForMissingOwner() {
        UUID missingOwner = UUID.randomUUID();

        assertThrows(ResourceNotFoundException.class,
                () -> tasks.addTask(request(missingOwner, "Orphan", null)));
        flushAndClear();

        assertTrue(taskRepo.findAll().isEmpty());
    }

    @Test
    void rejectsReassignmentToMissingOwnerAndKeepsOriginalTask() {
        UUID owner = createUser("Existing owner");
        UUID missingOwner = UUID.randomUUID();
        UUID taskId = tasks.addTask(request(owner, "Keep me", "Original")).getId();
        flushAndClear();

        assertThrows(ResourceNotFoundException.class,
                () -> tasks.updateTask(taskId, request(missingOwner, "Changed", "Should not persist")));
        flushAndClear();

        TaskDTO unchanged = tasks.getTaskById(taskId);
        assertEquals(owner, unchanged.getUserId());
        assertEquals("Keep me", unchanged.getTitle());
        assertEquals("Original", unchanged.getDescription());
    }

    private UUID createUser(String name) {
        UserDTO dto = new UserDTO();
        dto.setName(name);
        return users.addUser(dto).getId();
    }

    private TaskDTO request(UUID owner, String title, String description) {
        TaskDTO dto = new TaskDTO();
        dto.setUserId(owner);
        dto.setTitle(title);
        dto.setDescription(description);
        return dto;
    }

    private void flushAndClear() {
        entityManager.flush();
        entityManager.clear();
    }
}
