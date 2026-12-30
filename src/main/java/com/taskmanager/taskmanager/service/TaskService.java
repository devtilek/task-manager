package com.taskmanager.taskmanager.service;

import com.taskmanager.taskmanager.dto.TaskDTO;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface TaskService {

    TaskDTO getTaskById(UUID id);

    List<TaskDTO> getAllTasks();

    List<TaskDTO> getTasksByUserId(UUID userId);

    Page<TaskDTO> getTasks(Pageable pageable);

    Page<TaskDTO> getTasks(UUID userId, Pageable pageable);

    TaskDTO addTask(TaskDTO taskDTO);

    TaskDTO updateTask(UUID id, TaskDTO taskDTO);

    void deleteById(UUID id);
}
