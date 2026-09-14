package com.alexcanizares.taskflow.controller;

import com.alexcanizares.taskflow.dto.PageResponse;
import com.alexcanizares.taskflow.dto.TaskResponse;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import com.alexcanizares.taskflow.service.TaskService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TaskController.class)
class TaskControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private TaskService taskService;

    private TaskResponse sample(UUID id, UUID projectId) {
        return new TaskResponse(id, projectId, "Write docs", "desc",
                TaskStatus.TODO, TaskPriority.MEDIUM, null, LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    void listForwardsStatusAndPriorityFilters() throws Exception {
        UUID projectId = UUID.randomUUID();
        when(taskService.listByProject(eq(projectId), eq(TaskStatus.DONE), eq(TaskPriority.HIGH), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true));

        mockMvc.perform(get("/api/projects/{projectId}/tasks", projectId)
                        .param("status", "DONE")
                        .param("priority", "HIGH"))
                .andExpect(status().isOk());

        verify(taskService).listByProject(eq(projectId), eq(TaskStatus.DONE), eq(TaskPriority.HIGH), any());
    }

    @Test
    void listWithoutFiltersPassesNulls() throws Exception {
        UUID projectId = UUID.randomUUID();
        when(taskService.listByProject(eq(projectId), isNull(), isNull(), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 20, 0, 0, true));

        mockMvc.perform(get("/api/projects/{projectId}/tasks", projectId))
                .andExpect(status().isOk());

        verify(taskService).listByProject(eq(projectId), isNull(), isNull(), any());
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        UUID projectId = UUID.randomUUID();
        UUID taskId = UUID.randomUUID();
        when(taskService.create(eq(projectId), any())).thenReturn(sample(taskId, projectId));

        mockMvc.perform(post("/api/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Write docs"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/tasks/" + taskId))
                .andExpect(jsonPath("$.status").value("TODO"));
    }

    @Test
    void createRejectsShortTitle() throws Exception {
        mockMvc.perform(post("/api/projects/{projectId}/tasks", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "a"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void createOnUnknownProjectReturns404() throws Exception {
        UUID projectId = UUID.randomUUID();
        when(taskService.create(eq(projectId), any()))
                .thenThrow(ResourceNotFoundException.of("Project", projectId));

        mockMvc.perform(post("/api/projects/{projectId}/tasks", projectId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Write docs"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateRejectsMissingStatus() throws Exception {
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/tasks/{id}", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Valid title", "priority", "LOW"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").exists());
    }

    @Test
    void createRejectsUnknownPriorityValue() throws Exception {
        mockMvc.perform(post("/api/projects/{projectId}/tasks", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("title", "Write docs", "priority", "URGENT"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request body"));
    }
}
