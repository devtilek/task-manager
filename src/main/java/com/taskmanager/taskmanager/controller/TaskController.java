package com.taskmanager.taskmanager.controller;

import com.taskmanager.taskmanager.dto.TaskDTO;
import com.taskmanager.taskmanager.service.TaskService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/tasks")
public class TaskController {

    private static final int MAX_PAGE_INDEX = 10_000;

    private final TaskService taskService;

    @GetMapping
    public List<TaskDTO> getAllTasks(@RequestParam(name = "userId", required = false) UUID userId) {
        return userId == null ? taskService.getAllTasks() : taskService.getTasksByUserId(userId);
    }

    @GetMapping("/page")
    public Page<TaskDTO> getTasksPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(name = "userId", required = false) UUID userId) {
        if (page < 0 || page > MAX_PAGE_INDEX) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Page index must be between 0 and " + MAX_PAGE_INDEX);
        }
        if (size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page size must be between 1 and 100");
        }

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return taskService.getTasks(userId, pageable);
    }

    @GetMapping("/{id}")
    public TaskDTO getTaskById(@PathVariable UUID id) {
        return taskService.getTaskById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskDTO addTask(@Valid @RequestBody TaskDTO taskDTO) {
        return taskService.addTask(taskDTO);
    }

    @PutMapping("/{id}")
    public TaskDTO updateTask(@PathVariable UUID id, @Valid @RequestBody TaskDTO taskDTO) {
        return taskService.updateTask(id, taskDTO);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteById(@PathVariable UUID id) {
        taskService.deleteById(id);
    }
}
