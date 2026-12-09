package com.taskflow.unit;

import com.taskflow.dto.ProjectProgressResponse;
import com.taskflow.exception.TaskValidationException;
import com.taskflow.model.Priority;
import com.taskflow.model.Project;
import com.taskflow.model.Task;
import com.taskflow.model.TaskStatus;
import com.taskflow.repository.ProjectRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.UserRepository;
import com.taskflow.service.ProjectService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** Unit de ProjectService.progresoPorProyecto: sin Spring, repositorios mockeados, tareas reales. */
@ExtendWith(MockitoExtension.class)
class ProgresoProyectosServiceTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    @Test
    void progresoPorProyecto_calculaPorcentajeRedondeaYOrdena() throws TaskValidationException {
        when(projectRepository.findAll()).thenReturn(List.of(
                new Project(3L, "Tres", "d", 1L, null),
                new Project(1L, "Uno", "d", 1L, null),
                new Project(2L, "Dos", "d", 1L, null)));
        when(taskRepository.findByProjectId(1L)).thenReturn(tareas(1L, 5, 1));
        when(taskRepository.findByProjectId(2L)).thenReturn(tareas(2L, 3, 1));
        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());

        List<ProjectProgressResponse> r = service.progresoPorProyecto();

        assertEquals(List.of(1L, 2L, 3L), r.stream().map(ProjectProgressResponse::projectId).toList());
        assertEquals(new ProjectProgressResponse(1L, "Uno", 5, 1, 20.0), r.get(0));
        assertEquals(new ProjectProgressResponse(2L, "Dos", 3, 1, 33.3), r.get(1));
        assertEquals(new ProjectProgressResponse(3L, "Tres", 0, 0, 0.0), r.get(2));
    }

    private List<Task> tareas(Long projectId, int total, int terminadas) throws TaskValidationException {
        List<Task> lista = new ArrayList<>();
        for (int i = 0; i < total; i++) {
            boolean done = i < terminadas;
            lista.add(new Task((long) i + 1, "Tarea " + i, "d", done ? TaskStatus.DONE : TaskStatus.TODO,
                    Priority.MED, projectId, 1L, null));
        }
        return lista;
    }
}
