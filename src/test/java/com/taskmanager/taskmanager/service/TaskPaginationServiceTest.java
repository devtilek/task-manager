package com.taskmanager.taskmanager.service;

import com.taskmanager.taskmanager.dto.TaskDTO;
import com.taskmanager.taskmanager.entity.Task;
import com.taskmanager.taskmanager.mapper.TaskMapper;
import com.taskmanager.taskmanager.repository.TaskRepo;
import com.taskmanager.taskmanager.repository.UserRepo;
import com.taskmanager.taskmanager.service.impl.TaskServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskPaginationServiceTest {

    @Mock TaskMapper mapper;
    @Mock TaskRepo tasks;
    @Mock UserRepo users;
    @InjectMocks TaskServiceImpl service;

    @Test
    void mapsPageContentAndPreservesPaginationMetadata() {
        Task task = new Task();
        TaskDTO dto = new TaskDTO();
        Pageable pageable = PageRequest.of(1, 2, Sort.by("id").ascending());
        when(tasks.findAll(pageable)).thenReturn(new PageImpl<>(List.of(task), pageable, 5));
        when(mapper.toDTO(task)).thenReturn(dto);

        Page<TaskDTO> result = service.getTasks(pageable);

        assertEquals(List.of(dto), result.getContent());
        assertEquals(5, result.getTotalElements());
        assertEquals(3, result.getTotalPages());
        assertEquals(1, result.getNumber());
        verify(tasks).findAll(pageable);
    }

    @Test
    void returnsEmptyPageWithoutMappingWhenNoTasksExist() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(tasks.findAll(pageable)).thenReturn(Page.empty(pageable));

        Page<TaskDTO> result = service.getTasks(pageable);

        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        verify(tasks).findAll(pageable);
    }

    @Test
    void filtersPageByOwnerAndPreservesPageMetadata() {
        UUID ownerId = UUID.randomUUID();
        Task task = new Task();
        TaskDTO dto = new TaskDTO();
        Pageable pageable = PageRequest.of(0, 10, Sort.by("id").ascending());
        when(tasks.findByUser_Id(ownerId, pageable))
                .thenReturn(new PageImpl<>(List.of(task), pageable, 1));
        when(mapper.toDTO(task)).thenReturn(dto);

        Page<TaskDTO> result = service.getTasks(ownerId, pageable);

        assertEquals(List.of(dto), result.getContent());
        assertEquals(1, result.getTotalElements());
        verify(tasks).findByUser_Id(ownerId, pageable);
        verifyNoInteractions(users);
    }

    @Test
    void returnsEmptyFilteredPageWithoutMappingWhenOwnerHasNoTasks() {
        UUID ownerId = UUID.randomUUID();
        Pageable pageable = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(tasks.findByUser_Id(ownerId, pageable)).thenReturn(Page.empty(pageable));

        Page<TaskDTO> result = service.getTasks(ownerId, pageable);

        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getTotalPages());
        verify(tasks).findByUser_Id(ownerId, pageable);
        verifyNoInteractions(mapper, users);
    }

    @Test
    void usesUnfilteredRepositoryQueryWhenOwnerIsOmitted() {
        Pageable pageable = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(tasks.findAll(pageable)).thenReturn(Page.empty(pageable));

        service.getTasks(null, pageable);

        verify(tasks).findAll(pageable);
    }
}
