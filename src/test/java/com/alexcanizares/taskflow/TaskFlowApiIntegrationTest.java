package com.alexcanizares.taskflow;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end happy path plus error handling, exercised through the real
 * Spring context and a PostgreSQL database running in a Testcontainers container.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class TaskFlowApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void projectAndTaskLifecycle() throws Exception {
        // create a project
        String projectBody = mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("name", "Launch", "description", "Q1 launch"))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String projectId = objectMapper.readTree(projectBody).get("id").asText();

        // create two tasks under it
        for (String title : new String[] {"Draft copy", "Design hero"}) {
            mockMvc.perform(post("/api/projects/{id}/tasks", projectId)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of("title", title, "priority", "HIGH"))))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("TODO"))
                    .andExpect(jsonPath("$.priority").value("HIGH"));
        }

        // list tasks, expect both
        mockMvc.perform(get("/api/projects/{id}/tasks", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.totalElements").value(2));

        // filter by status that matches nothing
        mockMvc.perform(get("/api/projects/{id}/tasks", projectId).param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(0)));

        // project now reports its task count
        mockMvc.perform(get("/api/projects/{id}", projectId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.taskCount").value(2));

        // grab one task and transition it to DONE
        JsonNode tasks = objectMapper.readTree(mockMvc.perform(get("/api/projects/{id}/tasks", projectId))
                .andReturn().getResponse().getContentAsString()).get("content");
        String taskId = tasks.get(0).get("id").asText();

        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/tasks/{id}", taskId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "title", "Draft copy v2",
                                "status", "DONE",
                                "priority", "MEDIUM"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"))
                .andExpect(jsonPath("$.title").value("Draft copy v2"));

        // delete the task
        mockMvc.perform(delete("/api/tasks/{id}", taskId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/tasks/{id}", taskId)).andExpect(status().isNotFound());

        // delete the project, cascading the remaining task
        mockMvc.perform(delete("/api/projects/{id}", projectId)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/projects/{id}", projectId)).andExpect(status().isNotFound());
    }

    @Test
    void unknownProjectReturnsProblemDetail() throws Exception {
        mockMvc.perform(get("/api/projects/{id}", "11111111-1111-1111-1111-111111111111"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").exists());
    }

    @Test
    void validationErrorReturnsFieldDetails() throws Exception {
        mockMvc.perform(post("/api/projects")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("name", "x"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }
}
