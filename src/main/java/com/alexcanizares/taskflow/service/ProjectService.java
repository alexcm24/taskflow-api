package com.alexcanizares.taskflow.service;

import com.alexcanizares.taskflow.dto.CreateProjectRequest;
import com.alexcanizares.taskflow.dto.PageResponse;
import com.alexcanizares.taskflow.dto.ProjectResponse;
import com.alexcanizares.taskflow.dto.UpdateProjectRequest;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.mapper.ProjectMapper;
import com.alexcanizares.taskflow.model.Project;
import com.alexcanizares.taskflow.repository.ProjectRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@Transactional
public class ProjectService {

    private final ProjectRepository projectRepository;

    public ProjectService(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectResponse> list(Pageable pageable) {
        return PageResponse.of(projectRepository.findAll(pageable).map(ProjectMapper::toResponse));
    }

    @Transactional(readOnly = true)
    public ProjectResponse get(UUID id) {
        return ProjectMapper.toResponse(require(id));
    }

    public ProjectResponse create(CreateProjectRequest request) {
        Project project = Project.builder()
                .name(request.name())
                .description(request.description())
                .build();
        return ProjectMapper.toResponse(projectRepository.save(project));
    }

    public ProjectResponse update(UUID id, UpdateProjectRequest request) {
        Project project = require(id);
        project.setName(request.name());
        project.setDescription(request.description());
        return ProjectMapper.toResponse(projectRepository.save(project));
    }

    public void delete(UUID id) {
        projectRepository.delete(require(id));
    }

    /**
     * Loads a project or throws {@link ResourceNotFoundException}. Package-private
     * so {@link TaskService} can reuse it.
     */
    Project require(UUID id) {
        return projectRepository.findById(id)
                .orElseThrow(() -> ResourceNotFoundException.of("Project", id));
    }
}
