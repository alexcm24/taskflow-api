package com.alexcanizares.taskflow.repository;

import com.alexcanizares.taskflow.model.Task;
import com.alexcanizares.taskflow.model.TaskPriority;
import com.alexcanizares.taskflow.model.TaskStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface TaskRepository extends JpaRepository<Task, UUID> {

    Page<Task> findByProjectId(UUID projectId, Pageable pageable);

    Page<Task> findByProjectIdAndStatus(UUID projectId, TaskStatus status, Pageable pageable);

    Page<Task> findByProjectIdAndPriority(UUID projectId, TaskPriority priority, Pageable pageable);

    Page<Task> findByProjectIdAndStatusAndPriority(
            UUID projectId, TaskStatus status, TaskPriority priority, Pageable pageable);
}
