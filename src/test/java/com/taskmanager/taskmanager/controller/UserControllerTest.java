package com.taskmanager.taskmanager.controller;

import com.taskmanager.taskmanager.dto.UserDTO;
import com.taskmanager.taskmanager.exception.GlobalExceptionHandler;
import com.taskmanager.taskmanager.exception.ResourceNotFoundException;
import com.taskmanager.taskmanager.service.UserService;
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

class UserControllerTest {
    private static final String URL = "/api/users";
    private static final UUID ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private UserService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(UserService.class);
        mvc = MockMvcBuilders.standaloneSetup(new UserController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private UserDTO response() {
        UserDTO dto = new UserDTO();
        dto.setId(ID);
        dto.setName("Ada");

        return dto;
    }

    @Test
    void listsRecords() throws Exception {
        when(service.getAllUsers()).thenReturn(List.of(response()));
        mvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(ID.toString()))
                .andExpect(jsonPath("$[0].name").value("Ada"));
    }

    @Test
    void createsRecord() throws Exception {
        when(service.addUser(any(UserDTO.class))).thenReturn(response());
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ada"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(ID.toString()));
        verify(service).addUser(argThat(dto -> "Ada".equals(dto.getName())));
    }

    @Test
    void rejectsInvalidRequestBeforeCallingService() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":" "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMissingName() throws Exception {
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
        verifyNoInteractions(service);
    }

    @Test
    void rejectsNameLongerThan255Characters() throws Exception {
        String name = "a".repeat(256);
        mvc.perform(post(URL).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s"}
                                """.formatted(name)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Name must not exceed 255 characters"));
        verifyNoInteractions(service);
    }

    @Test
    void rejectsMalformedUserIdAsPathVariable() throws Exception {
        mvc.perform(get(URL + "/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("Invalid value for path variable: id"));
        verifyNoInteractions(service);
    }

    @Test
    void returnsNotFoundForMissingRecord() throws Exception {
        when(service.getUserById(ID)).thenThrow(new ResourceNotFoundException("Missing record"));
        mvc.perform(get(URL + "/{id}", ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Missing record"));
    }

    @Test
    void updatesRecord() throws Exception {
        when(service.updateUser(eq(ID), any(UserDTO.class))).thenReturn(response());
        mvc.perform(put(URL + "/{id}", ID).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Ada"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ID.toString()));
        verify(service).updateUser(eq(ID), any(UserDTO.class));
    }

    @Test
    void deletesRecordWithoutResponseBody() throws Exception {
        mvc.perform(delete(URL + "/{id}", ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
        verify(service).deleteById(ID);
    }
}
