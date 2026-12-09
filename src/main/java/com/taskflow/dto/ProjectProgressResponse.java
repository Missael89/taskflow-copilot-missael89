package com.taskflow.dto;

/**
 * ProjectProgressResponse — contrato de salida de GET /reports/progress (un elemento por proyecto).
 * percentDone va redondeado a un decimal; un proyecto sin tareas tiene 0.0.
 */
public record ProjectProgressResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        long doneTasks,
        double percentDone
) {
}
