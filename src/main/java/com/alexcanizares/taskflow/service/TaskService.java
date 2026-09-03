package com.alexcanizares.taskflow.service;

import com.alexcanizares.taskflow.dto.CreateTaskRequest;
import com.alexcanizares.taskflow.dto.PageResponse;
import com.alexcanizares.taskflow.dto.TaskResponse;
import com.alexcanizares.taskflow.dto.UpdateTaskRequest;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.mapper.TaskMapper;
import com.alexcanizares.taskflow.model.Project;
import com.alexcanizares.taskflow.model.Task;
import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import com.alexcanizares.taskflow.repository.TaskRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class TaskService {

    private final TaskRepository taskRepository;
    private final ProjectService projectService;

    public TaskService(TaskRepository taskRepository, ProjectService projectService) {
        this.taskRepository = taskRepository;
        this.projectService = projectService;
    }

    @Transactional(readOnly = true)
    public PageResponse<TaskResponse> listByProject(
            UUID projectId, TaskStatus status, TaskPriority priority, Pageable pageable) {

        projectService.require(projectId);

        Page<Task> tasks;
        if (status != null && priority != null) {
            tasks = taskRepository.findByProjectIdAndStatusAndPriority(projectId, status, priority, pageable);
        } else if (status != null) {
            tasks = taskRepository.findByProjectIdAndStatus(projectId, status, pageable);
        } else if (priority != null) {
            tasks = taskRepository.findByProjectIdAndPriority(projectId, priority, pageable);
        } else {
            tasks = taskRepository.findByProjectId(projectId, pageable);
        }
        return PageResponse.of(tasks.map(TaskMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public TaskResponse get(UUID id) {
        return TaskMapper.toResponse(require(id));
    }

    public TaskResponse create(UUID projectId, CreateTaskRequest request) {
        Project project = projectService.require(projectId);
        Task task = Task.builder()
                .project(project)
                .title(request.title())
                .description(request.description())
                .status(request.status() != null ? request.status() : TaskStatus.TODO)
                .priority(request.priority() != null ? request.priority() : TaskPriority.MEDIUM)
                .dueDate(request.dueDate())
                .build();
        return TaskMapper.toResponse(taskRepository.save(task));
    }

    public TaskResponse update(UUID id, UpdateTaskRequest request) {
        Task task = require(id);
        task.setTitle(request.title());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        return TaskMapper.toResponse(taskRepository.save(task));
    }

    public void delete(UUID id) {
        taskRepository.delete(require(id));
    }

    private Task require(UUID id) {
        return taskRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Task", id));
    }
}
