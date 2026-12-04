package com.example.engineeringplatform.planning;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

@Entity
@Table(name = "task_dependencies")
@IdClass(TaskDependency.IdKey.class)
public class TaskDependency {

	@Id
	@Column(name = "task_id")
	private UUID taskId;

	@Id
	@Column(name = "depends_on_task_id")
	private UUID dependsOnTaskId;

	protected TaskDependency() {
	}

	public TaskDependency(UUID taskId, UUID dependsOnTaskId) {
		this.taskId = taskId;
		this.dependsOnTaskId = dependsOnTaskId;
	}

	public UUID getTaskId() { return taskId; }
	public UUID getDependsOnTaskId() { return dependsOnTaskId; }

	public record IdKey(UUID taskId, UUID dependsOnTaskId) implements Serializable {
		public IdKey {
			Objects.requireNonNull(taskId);
			Objects.requireNonNull(dependsOnTaskId);
		}
	}
}
