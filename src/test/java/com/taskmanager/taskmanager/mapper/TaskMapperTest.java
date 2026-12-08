package com.taskmanager.taskmanager.mapper;

import com.taskmanager.taskmanager.dto.*;
import com.taskmanager.taskmanager.entity.*;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class TaskMapperTest {
    private final TaskMapper mapper = Mappers.getMapper(TaskMapper.class);

    @Test
    void mapsTaskAndOwnerId() {
        UUID id = UUID.randomUUID();
        UUID ownerId = UUID.randomUUID();
        User owner = new User();
        owner.setId(ownerId);
        Task task = new Task();
        task.setId(id);
        task.setTitle("Study");
        task.setDescription("Read notes");
        task.setUser(owner);

        TaskDTO dto = mapper.toDTO(task);
        assertEquals(id, dto.getId());
        assertEquals(ownerId, dto.getUserId());
        assertEquals("Study", dto.getTitle());
        assertEquals("Read notes", dto.getDescription());
    }

    @Test
    void mapsTaskWithoutOwnerSafely() {
        assertNull(mapper.toDTO(new Task()).getUserId());
    }

    @Test
    void reverseMappingLeavesOwnerResolutionToService() {
        TaskDTO dto = new TaskDTO();
        dto.setId(UUID.randomUUID());
        dto.setUserId(UUID.randomUUID());
        dto.setTitle("Study");
        dto.setDescription("Notes");

        Task task = mapper.toEntity(dto);
        assertEquals(dto.getId(), task.getId());
        assertEquals(dto.getTitle(), task.getTitle());
        assertEquals(dto.getDescription(), task.getDescription());
        assertNull(task.getUser());
    }

    @Test
    void mapsNullInputsToNull() {
        assertNull(mapper.toDTO(null));
        assertNull(mapper.toEntity(null));
    }
}
