package com.alexcanizares.taskflow.service;

import com.alexcanizares.taskflow.dto.CreateProjectRequest;
import com.alexcanizares.taskflow.dto.ProjectResponse;
import com.alexcanizares.taskflow.dto.UpdateProjectRequest;
import com.alexcanizares.taskflow.exception.ResourceNotFoundException;
import com.alexcanizares.taskflow.model.Project;
import com.alexcanizares.taskflow.repository.ProjectRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProjectServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @InjectMocks
    private ProjectService projectService;

    @Test
    void createPersistsProjectFromRequest() {
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse response = projectService.create(new CreateProjectRequest("Website", "Marketing site"));

        ArgumentCaptor<Project> captor = ArgumentCaptor.forClass(Project.class);
        verify(projectRepository).save(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Website");
        assertThat(captor.getValue().getDescription()).isEqualTo("Marketing site");
        assertThat(response.name()).isEqualTo("Website");
        assertThat(response.taskCount()).isZero();
    }

    @Test
    void getReturnsMappedProject() {
        UUID id = UUID.randomUUID();
        when(projectRepository.findById(id)).thenReturn(Optional.of(
                Project.builder().id(id).name("Api").build()));

        assertThat(projectService.get(id).id()).isEqualTo(id);
    }

    @Test
    void getThrowsWhenMissing() {
        UUID id = UUID.randomUUID();
        when(projectRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.get(id))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining(id.toString());
    }

    @Test
    void updateMutatesExistingProject() {
        UUID id = UUID.randomUUID();
        Project existing = Project.builder().id(id).name("Old").description("old").build();
        when(projectRepository.findById(id)).thenReturn(Optional.of(existing));
        when(projectRepository.save(any(Project.class))).thenAnswer(inv -> inv.getArgument(0));

        ProjectResponse response = projectService.update(id, new UpdateProjectRequest("New", "new desc"));

        assertThat(response.name()).isEqualTo("New");
        assertThat(existing.getName()).isEqualTo("New");
        assertThat(existing.getDescription()).isEqualTo("new desc");
    }

    @Test
    void deleteRemovesResolvedProject() {
        UUID id = UUID.randomUUID();
        Project existing = Project.builder().id(id).name("Doomed").build();
        when(projectRepository.findById(id)).thenReturn(Optional.of(existing));

        projectService.delete(id);

        verify(projectRepository).delete(existing);
    }

    @Test
    void deleteThrowsAndDoesNotCallRepositoryWhenMissing() {
        UUID id = UUID.randomUUID();
        when(projectRepository.findById(id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> projectService.delete(id))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(projectRepository, never()).delete(any());
    }
}
