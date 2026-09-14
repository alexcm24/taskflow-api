package com.alexcanizares.taskflow.controller;

import com.alexcanizares.taskflow.dto.PageResponse;
import com.alexcanizares.taskflow.dto.ProjectResponse;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.service.ProjectService;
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
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProjectController.class)
class ProjectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private ProjectService projectService;

    private ProjectResponse sampleResponse(UUID id) {
        return new ProjectResponse(id, "Website", "desc", 0, LocalDateTime.now(), LocalDateTime.now());
    }

    @Test
    void listReturnsPagePayload() throws Exception {
        UUID id = UUID.randomUUID();
        when(projectService.list(any())).thenReturn(
                new PageResponse<>(List.of(sampleResponse(id)), 0, 20, 1, 1, true));

        mockMvc.perform(get("/api/projects"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(id.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void createReturns201WithLocationHeader() throws Exception {
        UUID id = UUID.randomUUID();
        when(projectService.create(any())).thenReturn(sampleResponse(id));

        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "Website", "description", "desc"))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/projects/" + id))
                .andExpect(jsonPath("$.name").value("Website"));
    }

    @Test
    void createRejectsBlankNameWithProblemDetail() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation error"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void getUnknownProjectReturns404ProblemDetail() throws Exception {
        UUID id = UUID.randomUUID();
        when(projectService.get(eq(id))).thenThrow(ResourceNotFoundException.of("Project", id));

        mockMvc.perform(get("/api/projects/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/projects/{id}", UUID.randomUUID()))
                .andExpect(status().isNoContent());
    }

    @Test
    void malformedUuidReturns400() throws Exception {
        mockMvc.perform(get("/api/projects/not-a-uuid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid request parameter"));
    }

    @Test
    void malformedJsonReturns400ProblemDetail() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Malformed request body"));
    }
}
