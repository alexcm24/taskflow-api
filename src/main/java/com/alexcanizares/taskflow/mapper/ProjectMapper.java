package com.alexcanizares.taskflow.mapper;

import com.alexcanizares.taskflow.dto.ProjectResponse;
import com.alexcanizares.taskflow.model.Project;

public final class ProjectMapper {

    private ProjectMapper() {
    }

    public static ProjectResponse toResponse(Project project) {
        return new ProjectResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getTasks() == null ? 0 : project.getTasks().size(),
                project.getCreatedAt(),
                project.getUpdatedAt()
        );
    }
}
