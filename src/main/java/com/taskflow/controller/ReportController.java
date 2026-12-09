package com.taskflow.controller;

import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** ReportController — reportes de lectura sobre los proyectos. */
@Tag(name = "Reports", description = "Reportes de avance de los proyectos")
@RestController
public class ReportController {

    private final ProjectService projectService;

    public ReportController(ProjectService projectService) {
        this.projectService = projectService;
    }

    /** GET /reports/progress — 200 con el avance de cada proyecto, ordenado por projectId. */
    @Operation(summary = "Avance de los proyectos",
            description = "Por cada proyecto: total de tareas, tareas terminadas y porcentaje terminado "
                    + "con un decimal. Incluye los proyectos sin tareas (0.0).")
    @GetMapping("/reports/progress")
    public List<ProjectProgressResponse> getProgreso() {
        return projectService.progresoPorProyecto();
    }
}
