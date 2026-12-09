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
import static org.mockito.ArgumentMatchers.anyLong;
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
    void progresoPorProyecto_ordenaPorIdAscendente() {
        when(projectRepository.findAll()).thenReturn(List.of(
                new Project(3L, "Tres", "d", 1L, null),
                new Project(1L, "Uno", "d", 1L, null),
                new Project(2L, "Dos", "d", 1L, null)));
        when(taskRepository.findByProjectId(anyLong())).thenReturn(List.of());

        List<ProjectProgressResponse> r = service.progresoPorProyecto();

        assertEquals(List.of(1L, 2L, 3L), r.stream().map(ProjectProgressResponse::projectId).toList());
    }

    @Test
    void progresoPorProyecto_calculaPorcentaje() throws TaskValidationException {
        when(projectRepository.findAll()).thenReturn(List.of(new Project(1L, "Uno", "d", 1L, null)));
        when(taskRepository.findByProjectId(1L)).thenReturn(tareas(1L, 5, 1));

        assertEquals(new ProjectProgressResponse(1L, "Uno", 5, 1, 20.0), service.progresoPorProyecto().get(0));
    }

    @Test
    void progresoPorProyecto_redondeaAUnDecimal() throws TaskValidationException {
        when(projectRepository.findAll()).thenReturn(List.of(new Project(2L, "Dos", "d", 1L, null)));
        when(taskRepository.findByProjectId(2L)).thenReturn(tareas(2L, 3, 1));

        assertEquals(33.3, service.progresoPorProyecto().get(0).percentDone());
    }

    @Test
    void progresoPorProyecto_unoDeOchoDa12punto5() throws TaskValidationException {
        when(projectRepository.findAll()).thenReturn(List.of(new Project(4L, "Cuatro", "d", 1L, null)));
        when(taskRepository.findByProjectId(4L)).thenReturn(tareas(4L, 8, 1));

        assertEquals(12.5, service.progresoPorProyecto().get(0).percentDone());
    }

    @Test
    void progresoPorProyecto_sinTareasDaCero() {
        when(projectRepository.findAll()).thenReturn(List.of(new Project(3L, "Tres", "d", 1L, null)));
        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());

        assertEquals(new ProjectProgressResponse(3L, "Tres", 0, 0, 0.0), service.progresoPorProyecto().get(0));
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
