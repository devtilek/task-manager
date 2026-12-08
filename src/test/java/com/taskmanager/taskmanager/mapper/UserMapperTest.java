package com.taskmanager.taskmanager.mapper;

import com.taskmanager.taskmanager.dto.*;
import com.taskmanager.taskmanager.entity.*;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class UserMapperTest {
    private final UserMapper mapper = Mappers.getMapper(UserMapper.class);

    @Test
    void mapsUserFieldsWithoutTraversingTasks() {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName("Student");
        Task task = new Task();
        task.setUser(user);
        user.getTasks().add(task);

        UserDTO dto = mapper.toDTO(user);
        assertEquals(user.getId(), dto.getId());
        assertEquals(user.getName(), dto.getName());
    }

    @Test
    void mapsUserDtoWithEmptyTaskCollection() {
        UserDTO dto = new UserDTO();
        dto.setId(UUID.randomUUID());
        dto.setName("Student");

        User user = mapper.toEntity(dto);
        assertEquals(dto.getId(), user.getId());
        assertEquals(dto.getName(), user.getName());
        assertNotNull(user.getTasks());
        assertTrue(user.getTasks().isEmpty());
    }

    @Test
    void mapsNullInputsToNull() {
        assertNull(mapper.toDTO(null));
        assertNull(mapper.toEntity(null));
    }
}
