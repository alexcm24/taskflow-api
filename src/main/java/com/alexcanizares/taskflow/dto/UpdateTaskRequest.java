package com.alexcanizares.taskflow.dto;

import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record UpdateTaskRequest(

        @NotBlank
        @Size(min = 2, max = 120)
        String title,

        @Size(max = 2000)
        String description,

        @NotNull
        TaskStatus status,

        @NotNull
        TaskPriority priority,

        LocalDate dueDate
) {
}
