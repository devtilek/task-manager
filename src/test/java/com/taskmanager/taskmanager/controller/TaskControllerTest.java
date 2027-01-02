package com.taskmanager.taskmanager.controller;

import com.taskmanager.taskmanager.dto.TaskDTO;
import com.taskmanager.taskmanager.exception.GlobalExceptionHandler;
import com.taskmanager.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.taskmanager.service.TaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TaskControllerTest {
    private static final String URL = "/api/tasks";
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private TaskService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(TaskService.class);
        mvc = MockMvcBuilders.standaloneSetup(new TaskController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private TaskDTO response() {
        TaskDTO dto = new TaskDTO();
        dto.setId(ID);
        dto.setTitle("Read");
        dto.setUserId(UUID.fromString("00000000-0000-0000-0000-000000000002"));
        return dto;
    }

    @Test
    void listsRecords() throws Exception {
        when(service.getAllTasks()).thenReturn(List.of(response()));
        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ID.toString()))
                .andExpect(jsonPath("$[0].title").value("Read"));
    }

    @Test
    void filtersTasksByOwner() throws Exception {
        TaskDTO task = response();
        UUID owner = task.getUserId();
        when(service.getTasksByUserId(owner)).thenReturn(List.of(task));

        mvc.perform(get(URL).param("userId", owner.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].userId").value(owner.toString()));
        verify(service).getTasksByUserId(owner);
        verify(service, never()).getAllTasks();
    }

    @Test
    void returnsEmptyListForOwnerWithoutTasks() throws Exception {
        when(service.getTasksByUserId(ID)).thenReturn(List.of());
        mvc.perform(get(URL).param("userId", ID.toString()))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void rejectsMalformedOwnerIdWithConsistentErrorBody() throws Exception {
        mvc.perform(get(URL).param("userId", "not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value for request parameter: userId"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMalformedTaskIdWithConsistentErrorBody() throws Exception {
        mvc.perform(get(URL + "/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value for request parameter: id"));
        verifyNoInteractions(service);
    }

    @Test
    void createsRecord() throws Exception {
        when(service.addTask(any(TaskDTO.class))).thenReturn(response());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Read","userId":"00000000-0000-0000-0000-000000000002"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID.toString()));
        verify(service).addTask(argThat(dto -> "Read".equals(dto.getTitle()) && UUID.fromString("00000000-0000-0000-0000-000000000002").equals(dto.getUserId())));
    }

    @Test
    void rejectsMalformedJsonWithConsistentErrorBody() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMalformedJsonWhenUpdatingRecord() throws Exception {
        mvc.perform(put(URL + "/{id}", ID).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Malformed JSON request body"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsInvalidRequestBeforeCallingService() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.userId").exists());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsTitleLongerThan255Characters() throws Exception {
        String title = "a".repeat(256);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s","userId":"00000000-0000-0000-0000-000000000002"}
                                """.formatted(title)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").value("Title must not exceed 255 characters"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsDescriptionLongerThan5000Characters() throws Exception {
        String description = "a".repeat(5001);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Read","description":"%s","userId":"00000000-0000-0000-0000-000000000002"}
                                """.formatted(description)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").value("Description must not exceed 5000 characters"));
        verifyNoInteractions(service);
    }

    @Test
    void returnsNotFoundForMissingRecord() throws Exception {
        when(service.getTaskById(ID)).thenThrow(new ResourceNotFoundException("Missing record"));
        mvc.perform(get(URL + "/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Missing record"));
    }

    @Test
    void updatesRecord() throws Exception {
        when(service.updateTask(eq(ID), any(TaskDTO.class))).thenReturn(response());
        mvc.perform(put(URL + "/{id}", ID).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Read","userId":"00000000-0000-0000-0000-000000000002"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()));
        verify(service).updateTask(eq(ID), any(TaskDTO.class));
    }

    @Test
    void deletesRecordWithoutResponseBody() throws Exception {
        mvc.perform(delete(URL + "/{id}", ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).deleteById(ID);
    }
}
