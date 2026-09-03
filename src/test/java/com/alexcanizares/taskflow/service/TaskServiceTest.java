package com.alexcanizares.taskflow.service;

import com.alexcanizares.taskflow.dto.CreateTaskRequest;
import com.alexcanizares.taskflow.dto.TaskResponse;
import com.alexcanizares.taskflow.dto.UpdateTaskRequest;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.model.Project;
import com.alexcanizares.taskflow.model.Task;
import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import com.alexcanizares.taskflow.repository.TaskRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private ProjectService projectService;

    private TaskService taskService;

    private final UUID projectId = UUID.randomUUID();
    private final Project project = Project.builder().id(projectId).name("Api").build();

    @org.junit.jupiter.api.BeforeEach
    void setUp() {
        taskService = new TaskService(taskRepository, projectService);
    }

    @Test
    void createAppliesDefaultsWhenStatusAndPriorityOmitted() {
        when(projectService.require(projectId)).thenReturn(project);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateTaskRequest request = new CreateTaskRequest("Write docs", null, null, null, LocalDate.of(2026, 1, 1));
        TaskResponse response = taskService.create(projectId, request);

        ArgumentCaptor<Task> captor = ArgumentCaptor.forClass(Task.class);
        verify(taskRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(TaskStatus.TODO);
        assertThat(captor.getValue().getPriority()).isEqualTo(TaskPriority.MEDIUM);
        assertThat(captor.getValue().getProject()).isSameAs(project);
        assertThat(response.projectId()).isEqualTo(projectId);
        assertThat(response.dueDate()).isEqualTo(LocalDate.of(2026, 1, 1));
    }

    @Test
    void createHonoursExplicitStatusAndPriority() {
        when(projectService.require(projectId)).thenReturn(project);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        TaskResponse response = taskService.create(projectId,
                new CreateTaskRequest("Ship", null, TaskStatus.IN_PROGRESS, TaskPriority.HIGH, null));

        assertThat(response.status()).isEqualTo(TaskStatus.IN_PROGRESS);
        assertThat(response.priority()).isEqualTo(TaskPriority.HIGH);
    }

    @Test
    void createPropagatesProjectNotFound() {
        when(projectService.require(projectId)).thenThrow(ResourceNotFoundException.of("Project", projectId));

        assertThatThrownBy(() -> taskService.create(projectId,
                new CreateTaskRequest("x", null, null, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
        verifyNoInteractions(taskRepository);
    }

    @Test
    void listByProjectUsesUnfilteredQueryWhenNoFilters() {
        when(taskRepository.findByProjectId(eq(projectId), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        taskService.listByProject(projectId, null, null, PageRequest.of(0, 20));

        verify(projectService).require(projectId);
        verify(taskRepository).findByProjectId(eq(projectId), any(Pageable.class));
    }

    @Test
    void listByProjectUsesCombinedQueryWhenBothFiltersPresent() {
        when(taskRepository.findByProjectIdAndStatusAndPriority(
                eq(projectId), eq(TaskStatus.DONE), eq(TaskPriority.LOW), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));

        taskService.listByProject(projectId, TaskStatus.DONE, TaskPriority.LOW, PageRequest.of(0, 20));

        verify(taskRepository).findByProjectIdAndStatusAndPriority(
                eq(projectId), eq(TaskStatus.DONE), eq(TaskPriority.LOW), any(Pageable.class));
    }

    @Test
    void updateOverwritesAllMutableFields() {
        UUID taskId = UUID.randomUUID();
        Task existing = Task.builder()
                .id(taskId).project(project).title("old").status(TaskStatus.TODO).priority(TaskPriority.LOW)
                .build();
        when(taskRepository.findById(taskId)).thenReturn(Optional.of(existing));
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> inv.getArgument(0));

        taskService.update(taskId, new UpdateTaskRequest(
                "new title", "desc", TaskStatus.DONE, TaskPriority.HIGH, LocalDate.of(2026, 6, 1)));

        assertThat(existing.getTitle()).isEqualTo("new title");
        assertThat(existing.getStatus()).isEqualTo(TaskStatus.DONE);
        assertThat(existing.getPriority()).isEqualTo(TaskPriority.HIGH);
        assertThat(existing.getDueDate()).isEqualTo(LocalDate.of(2026, 6, 1));
    }

    @Test
    void getThrowsWhenTaskMissing() {
        UUID taskId = UUID.randomUUID();
        when(taskRepository.findById(taskId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> taskService.get(taskId)).isInstanceOf(ResourceNotFoundException.class);
    }
}
