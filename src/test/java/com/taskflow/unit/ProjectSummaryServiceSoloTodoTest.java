package com.taskflow.unit;

import com.taskflow.dto.ProjectSummaryResponse;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

/** Caso de revisión: proyecto con tareas pero en un solo estado; los otros dos deben salir en 0. */
@ExtendWith(MockitoExtension.class)
class ProjectSummaryServiceSoloTodoTest {

    @Mock
    private ProjectRepository projectRepository;

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ProjectService service;

    @Test
    void resumen_soloTareasTodo_losOtrosEstadosEnCero() throws TaskValidationException {
        Project proyecto = new Project(1L, "Web", "d", 1L, null);
        when(taskRepository.findByProjectId(1L)).thenReturn(List.of(
                new Task(1L, "Tarea 1", "d", TaskStatus.TODO, Priority.MED, 1L, null, LocalDate.now().plusDays(2)),
                new Task(2L, "Tarea 2", "d", TaskStatus.TODO, Priority.MED, 1L, null, null)));

        ProjectSummaryResponse r = service.resumen(proyecto);

        assertEquals(2, r.totalTasks());
        assertEquals(Map.of(TaskStatus.TODO, 2L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), r.byStatus());
        assertEquals(0, r.overdue());
    }
}
