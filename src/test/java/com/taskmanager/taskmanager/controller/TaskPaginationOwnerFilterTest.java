package com.taskmanager.taskmanager.controller;

import com.taskmanager.taskmanager.dto.TaskDTO;
import com.taskmanager.taskmanager.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TaskPaginationOwnerFilterTest {

    private static final String URL = "/api/tasks/page";
    private static final UUID OWNER_ID =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private TaskService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(TaskService.class);
        mvc = MockMvcBuilders.standaloneSetup(new TaskController(service)).build();
    }

    @Test
    void filtersRequestedPageByOwnerAndReturnsPageMetadata() throws Exception {
        TaskDTO task = new TaskDTO();
        task.setId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        task.setTitle("Owned task");
        PageRequest pageable = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(service.getTasks(OWNER_ID, pageable))
                .thenReturn(new PageImpl<>(List.of(task), pageable, 1));

        mvc.perform(get(URL).param("userId", OWNER_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Owned task"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20));

        verify(service).getTasks(OWNER_ID, pageable);
        verify(service, never()).getTasks(any(PageRequest.class));
    }

    @Test
    void returnsEmptyPageWhenOwnerHasNoTasks() throws Exception {
        PageRequest pageable = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(service.getTasks(OWNER_ID, pageable)).thenReturn(new PageImpl<>(List.of(), pageable, 0));

        mvc.perform(get(URL).param("userId", OWNER_ID.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isEmpty())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.totalPages").value(0));

        verify(service).getTasks(OWNER_ID, pageable);
    }

    @Test
    void rejectsMalformedOwnerIdBeforeCallingService() throws Exception {
        mvc.perform(get(URL).param("userId", "not-a-uuid"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }
}
