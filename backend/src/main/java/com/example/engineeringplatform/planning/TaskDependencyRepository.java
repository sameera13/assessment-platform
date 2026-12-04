package com.example.engineeringplatform.planning;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TaskDependencyRepository extends JpaRepository<TaskDependency, TaskDependency.IdKey> {
	List<TaskDependency> findByTaskId(UUID taskId);
	List<TaskDependency> findByDependsOnTaskId(UUID dependsOnTaskId);

	@Modifying
	@Query("delete from TaskDependency dependency where dependency.taskId in "
			+ "(select task.id from EngineeringTask task where task.requirementId = :requirementId)")
	void deleteForRequirement(@Param("requirementId") UUID requirementId);
}
