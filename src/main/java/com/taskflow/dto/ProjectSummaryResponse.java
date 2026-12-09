package com.taskflow.dto;

import com.taskflow.model.TaskStatus;

import java.util.Map;

/** Contrato de salida de GET /projects/{id}/summary: tareas por estado y vencidas. */
public record ProjectSummaryResponse(
        Long projectId,
        String projectName,
        long totalTasks,
        Map<TaskStatus, Long> byStatus,
        long overdue
) {
}
