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

class TaskPaginationControllerTest {

    private TaskService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(TaskService.class);
        mvc = MockMvcBuilders.standaloneSetup(new TaskController(service)).build();
    }

    @Test
    void returnsRequestedPageWithMetadata() throws Exception {
        TaskDTO task = new TaskDTO();
        task.setId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        task.setTitle("Read");
        PageRequest pageable = PageRequest.of(1, 2, Sort.by("id").ascending());
        when(service.getTasks(null, pageable))
                .thenReturn(new PageImpl<>(List.of(task), pageable, 5));

        mvc.perform(get("/api/tasks/page").param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Read"))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.number").value(1));
    }

    @Test
    void usesFirstPageAndDefaultSizeWhenParametersAreOmitted() throws Exception {
        PageRequest defaultPage = PageRequest.of(0, 20, Sort.by("id").ascending());
        when(service.getTasks(null, defaultPage)).thenReturn(new PageImpl<>(List.of(), defaultPage, 0));

        mvc.perform(get("/api/tasks/page"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(0));

        verify(service).getTasks(null, defaultPage);
    }

    @Test
    void acceptsMaximumPageSize() throws Exception {
        PageRequest maximumPage = PageRequest.of(0, 100, Sort.by("id").ascending());
        when(service.getTasks(null, maximumPage)).thenReturn(new PageImpl<>(List.of(), maximumPage, 0));

        mvc.perform(get("/api/tasks/page").param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(100));

        verify(service).getTasks(null, maximumPage);
    }

    @Test
    void rejectsZeroPageSize() throws Exception {
        mvc.perform(get("/api/tasks/page").param("size", "0"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsNegativePageIndex() throws Exception {
        mvc.perform(get("/api/tasks/page").param("page", "-1"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsPageIndexAboveMaximum() throws Exception {
        mvc.perform(get("/api/tasks/page").param("page", "10001"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsPageIndexOutsideIntegerRange() throws Exception {
        mvc.perform(get("/api/tasks/page").param("page", "2147483648"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsNonNumericPageIndex() throws Exception {
        mvc.perform(get("/api/tasks/page").param("page", "first"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsPageSizeAboveMaximum() throws Exception {
        mvc.perform(get("/api/tasks/page").param("size", "101"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service);
    }
}
