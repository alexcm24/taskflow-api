package com.alexcanizares.taskflow.dto;

import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * {@code status} and {@code priority} are optional on create; the service
 * applies {@link TaskStatus#TODO} / {@link TaskPriority#MEDIUM} when omitted.
 */
public record CreateTaskRequest(

        @NotBlank
        @Size(min = 2, max = 120)
        String title,

        @Size(max = 2000)
        String description,

        TaskStatus status,

        TaskPriority priority,

        LocalDate dueDate
) {
}
