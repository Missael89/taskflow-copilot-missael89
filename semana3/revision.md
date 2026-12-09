# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `ec55d954-a6b4-4470-9a76-6ce19b42e88f`  
> - **Started:** 12/8/2026, 10:14:26 PM  
> - **Duration:** 16s  
> - **Exported:** 12/8/2026, 10:14:42 PM  

---

<sub>3s</sub>

### Warning

MCP servers: 1 still pending (taskflow). Open /mcp for details.

---

<sub>3s</sub>

### User

Revisa semana3/proyecto-final.diff contra la especificación specs/progress.md.

---

<sub>4s</sub>

### `view`

**view the file at /Users/misaellopezortiz/taskflow-copilot-missael89/semana3/proyecto-final.diff.**

`/Users/misaellopezortiz/taskflow-copilot-missael89/semana3/proyecto-final.diff`

<details>
<summary>256 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ReportController.java b/src/main/java/com/taskflow/controller/ReportController.java
new file mode 100644
index 0000000..fa004c1
--- /dev/null
+++ b/src/main/java/com/taskflow/controller/ReportController.java
@@ -0,0 +1,31 @@
+package com.taskflow.controller;
+
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.service.ProjectService;
+import io.swagger.v3.oas.annotations.Operation;
+import io.swagger.v3.oas.annotations.tags.Tag;
+import org.springframework.web.bind.annotation.GetMapping;
+import org.springframework.web.bind.annotation.RestController;
+
+import java.util.List;
+
+/** ReportController — reportes de lectura sobre los proyectos. */
+@Tag(name = "Reports", description = "Reportes de avance de los proyectos")
+@RestController
+public class ReportController {
+
+    private final ProjectService projectService;
+
+    public ReportController(ProjectService projectService) {
+        this.projectService = projectService;
+    }
+
+    /** GET /reports/progress — 200 con el avance de cada proyecto, ordenado por projectId. */
+    @Operation(summary = "Avance de los proyectos",
+            description = "Por cada proyecto: total de tareas, tareas terminadas y porcentaje terminado "
+                    + "con un decimal. Incluye los proyectos sin tareas (0.0).")
+    @GetMapping("/reports/progress")
+    public List<ProjectProgressResponse> getProgreso() {
+        return projectService.progresoPorProyecto();
+    }
+}
diff --git a/src/main/java/com/taskflow/dto/ProjectProgressResponse.java b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
new file mode 100644
index 0000000..bf1e9fc
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectProgressResponse.java
@@ -0,0 +1,14 @@
+package com.taskflow.dto;
+
+/**
+ * ProjectProgressResponse — contrato de salida de GET /reports/progress (un elemento por proyecto).
+ * percentDone va redondeado a un decimal; un proyecto sin tareas tiene 0.0.
+ */
+public record ProjectProgressResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        long doneTasks,
+        double percentDone
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index bb05ec2..adc0130 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,5 +1,6 @@
 package com.taskflow.mapper;
 
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectResponse;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
@@ -26,6 +27,13 @@ public final class ProjectMapper {
         return new ProjectSummaryResponse(p.getId(), p.getName(), total, porEstado, vencidas);
     }
 
+    /** Conteos y porcentaje ya calculados por el service -> DTO de GET /reports/progress. */
+    public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks,
+                                                    double percentDone) {
+        return new ProjectProgressResponse(proyecto.getId(), proyecto.getName(), totalTasks, doneTasks,
+                percentDone);
+    }
+
     /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
     public static ProjectResponse aResponse(Project p) {
         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index e09920d..340d998 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,5 +1,6 @@
 package com.taskflow.service;
 
+import com.taskflow.dto.ProjectProgressResponse;
 import com.taskflow.dto.ProjectRequest;
 import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
@@ -15,6 +16,7 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.Comparator;
 import java.util.EnumMap;
 import java.util.List;
 import java.util.Map;
@@ -80,6 +82,24 @@ public class ProjectService {
         return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);
     }
 
+    /**
+     * Avance de cada proyecto, ordenado por id ascendente: total de tareas, terminadas (DONE) y
+     * porcentaje con un decimal. Sin tareas -> 0.0 (no se divide entre cero). El porcentaje se calcula
+     * con double (doneTasks * 100.0 / total) para evitar la división entera.
+     */
+    public List<ProjectProgressResponse> progresoPorProyecto() {
+        return projectRepository.findAll().stream()
+                .sorted(Comparator.comparing(Project::getId))
+                .map(proyecto -> {
+                    List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+                    long total = tareas.size();
+                    long terminadas = tareas.stream().filter(t -> t.getStatus() == TaskStatus.DONE).count();
+                    double porcentaje = total == 0 ? 0.0 : Math.round(terminadas * 1000.0 / total) / 10.0;
+                    return ProjectMapper.aProgreso(proyecto, total, terminadas, porcentaje);
+                })
+                .toList();
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
new file mode 100644
index 0000000..294c618
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java
@@ -0,0 +1,54 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ReportController;
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.List;
+
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+/** Slice web de GET /reports/progress: solo la capa HTTP; la lógica se prueba en el unit. */
+@WebMvcTest(ReportController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProgresoProyectosControllerTest {
+
+    @Autowired
+    private MockMvc mockMvc;
+
+    @MockitoBean
+    private ProjectService projectService;
+
+    @MockitoBean
+    private JwtAuthenticationFilter jwtAuthenticationFilter;
+
+    @Test
+    void getProgreso_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.progresoPorProyecto()).thenReturn(List.of(
+                new ProjectProgressResponse(1L, "Plataforma TaskFlow", 5, 1, 20.0),
+                new ProjectProgressResponse(2L, "App Móvil", 4, 1, 25.0)));
+
+        mockMvc.perform(get("/reports/progress"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$[0].projectId").value(1))
+                .andExpect(jsonPath("$[0].projectName").value("Plataforma TaskFlow"))
+                .andExpect(jsonPath("$[0].totalTasks").value(5))
+                .andExpect(jsonPath("$[0].doneTasks").value(1))
+                .andExpect(jsonPath("$[0].percentDone").value(20.0))
+                .andExpect(jsonPath("$[1].projectId").value(2))
+                .andExpect(jsonPath("$[1].projectName").value("App Móvil"))
+                .andExpect(jsonPath("$[1].totalTasks").value(4))
+                .andExpect(jsonPath("$[1].doneTasks").value(1))
+                .andExpect(jsonPath("$[1].percentDone").value(25.0));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
new file mode 100644
index 0000000..898ba96
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java
@@ -0,0 +1,68 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectProgressResponse;
+import com.taskflow.exception.TaskValidationException;
+import com.taskflow.model.Priority;
+import com.taskflow.model.Project;
+import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.repository.ProjectRepository;
+import com.taskflow.repository.TaskRepository;
+import com.taskflow.repository.UserRepository;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.junit.jupiter.api.extension.ExtendWith;
+import org.mockito.InjectMocks;
+import org.mockito.Mock;
+import org.mockito.junit.jupiter.MockitoExtension;
+
+import java.util.ArrayList;
+import java.util.List;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+/** Unit de ProjectService.progresoPorProyecto: sin Spring, repositorios mockeados, tareas reales. */
+@ExtendWith(MockitoExtension.class)
+class ProgresoProyectosServiceTest {
+
+    @Mock
+    private ProjectRepository projectRepository;
+
+    @Mock
+    private TaskRepository taskRepository;
+
+    @Mock
+    private UserRepository userRepository;
+
+    @InjectMocks
+    private ProjectService service;
+
+    @Test
+    void progresoPorProyecto_calculaPorcentajeRedondeaYOrdena() throws TaskValidationException {
+        when(projectRepository.findAll()).thenReturn(List.of(
+                new Project(3L, "Tres", "d", 1L, null),
+                new Project(1L, "Uno", "d", 1L, null),
+                new Project(2L, "Dos", "d", 1L, null)));
+        when(taskRepository.findByProjectId(1L)).thenReturn(tareas(1L, 5, 1));
+        when(taskRepository.findByProjectId(2L)).thenReturn(tareas(2L, 3, 1));
+        when(taskRepository.findByProjectId(3L)).thenReturn(List.of());
+
+        List<ProjectProgressResponse> r = service.progresoPorProyecto();
+
+        assertEquals(List.of(1L, 2L, 3L), r.stream().map(ProjectProgressResponse::projectId).toList());
+        assertEquals(new ProjectProgressResponse(1L, "Uno", 5, 1, 20.0), r.get(0));
+        assertEquals(new ProjectProgressResponse(2L, "Dos", 3, 1, 33.3), r.get(1));
+        assertEquals(new ProjectProgressResponse(3L, "Tres", 0, 0, 0.0), r.get(2));
+    }
+
+    private List<Task> tareas(Long projectId, int total, int terminadas) throws TaskValidationException {
+        List<Task> lista = new ArrayList<>();
+        for (int i = 0; i < total; i++) {
+            boolean done = i < terminadas;
+            lista.add(new Task((long) i + 1, "Tarea " + i, "d", done ? TaskStatus.DONE : TaskStatus.TODO,
+                    Priority.MED, projectId, 1L, null));
+        }
+        return lista;
+    }
+}


[cost: 7% used · $0.28 left]
```

</details>


---

<sub>4s</sub>

### `view`

**view the file at /Users/misaellopezortiz/taskflow-copilot-missael89/specs/progress.md.**

`/Users/misaellopezortiz/taskflow-copilot-missael89/specs/progress.md`

<details>
<summary>78 lines</summary>

````
# Especificación — `GET /reports/progress`

## Qué

Un reporte con el avance de **cada** proyecto: cuántas tareas tiene, cuántas están terminadas y qué
porcentaje representan. Sirve para una pantalla de «cómo vamos» sin pedir las tareas proyecto por
proyecto.

```
GET /reports/progress
Authorization: Bearer <token>
```

## Respuesta 200

```json
[
  { "projectId": 1, "projectName": "Plataforma TaskFlow", "totalTasks": 5, "doneTasks": 1, "percentDone": 20.0 },
  { "projectId": 2, "projectName": "App Móvil",           "totalTasks": 4, "doneTasks": 1, "percentDone": 25.0 },
  { "projectId": 3, "projectName": "Migración Legacy",    "totalTasks": 0, "doneTasks": 0, "percentDone": 0.0 }
]
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `doneTasks` | número | cuántas de esas están en `DONE` |
| `percentDone` | número decimal | `doneTasks` entre `totalTasks`, por 100, redondeado a **un decimal** |

## Reglas

1. Aparecen **todos** los proyectos, también los que no tienen tareas.
2. Proyecto sin tareas: `totalTasks` 0, `doneTasks` 0 y `percentDone` **`0.0`**. Nunca `NaN` ni un
   error por dividir entre cero.
3. El porcentaje se calcula en decimal **antes** de dividir (`doneTasks * 100.0 / totalTasks`) y se
   redondea a un decimal: 1 de 3 → `33.3`; 2 de 3 → `66.7`; 1 de 8 → `12.5`. Es la trampa `long/long`
   que ya documenta `ReportService.porcentajeCompletadas()`: con división entera, 1 de 4 da `0`.
4. Orden: por `projectId` ascendente, aunque el repositorio los devuelva en otro orden.
5. Seguridad: cualquier usuario autenticado puede pedirlo (sin token → `401`). No cambies
   `SecurityConfig`.

## Dónde

- DTO de salida nuevo en `com.taskflow.dto`:
  `public record ProjectProgressResponse(Long projectId, String projectName, long totalTasks, long doneTasks, double percentDone)`,
  con su Javadoc.
- Mapper: método nuevo `public static ProjectProgressResponse aProgreso(Project proyecto, long totalTasks, long doneTasks, double percentDone)`
  en `ProjectMapper`.
- Método nuevo en `ProjectService`: `public List<ProjectProgressResponse> progresoPorProyecto()`.
  `ProjectService` ya tiene los dos repositorios que hacen falta (`projectRepository` y
  `taskRepository`): usa `projectRepository.findAll()` y `taskRepository.findByProjectId(Long)`.
  **No agregues métodos a los repositorios.** La cuenta y el redondeo van aquí, no en el controller.
- Controller **nuevo** `ReportController` en `com.taskflow.controller`, con
  `@Tag(name = "Reports", description = …)`, `@GetMapping("/reports/progress")` y `@Operation` en
  español. Recibe `ProjectService` por constructor. Es un controller nuevo, así que ningún slice test
  existente lo conoce y no rompe nada.

## Tests que deben existir al terminar

Los dos en **clases nuevas**:

- **Unit** `src/test/java/com/taskflow/unit/ProgresoProyectosServiceTest.java`, con `@Mock` de
  `ProjectRepository`, `TaskRepository` y `UserRepository` (los tres del constructor de
  `ProjectService`) e `@InjectMocks ProjectService`. Un caso con tres proyectos que el mock devuelve
  en orden `3, 1, 2`:
  - el 1 con 5 tareas y 1 `DONE` → `20.0`;
  - el 2 con 3 tareas y 1 `DONE` → `33.3` (prueba el redondeo);
  - el 3 sin tareas → `0.0`;
  - y la lista sale en orden `1, 2, 3`.
- **Slice** `src/test/java/com/taskflow/slice/ProgresoProyectosControllerTest.java`, con
  `@WebMvcTest(ReportController.class)`, `@AutoConfigureMockMvc(addFilters = false)` y `@MockitoBean`
  de `ProjectService` y `JwtAuthenticationFilter`. Caso: `200` y cada campo del JSON de los dos
  primeros elementos que devuelve el mock (`$[0].projectId`, `$[0].percentDone`, `$[1].totalTasks`…).

## Resultado esperado con la semilla

Con la app recién arrancada con el perfil `h2` y el token de `ana`:

| Petición | Resultado |
|---|---|
| `GET /reports/progress` | `200` con los tres objetos del ejemplo de arriba, en ese orden |
| `PATCH /tasks/1/status` con `{"status": "DONE"}` y luego `GET /reports/progress` | el proyecto 1 pasa a `doneTasks` 2 y `percentDone` `40.0` (la tarea 1 tiene responsable, así que el PATCH responde 200) |
| `GET /reports/progress` sin token | `401` |

## Restricciones para el agente

- No modifiques, borres ni desactives ningún test existente.
- No toques archivos fuera de `ProjectProgressResponse.java` (nuevo), `ProjectMapper.java`,
  `ProjectService.java`, `ReportController.java` (nuevo) y las dos clases de test nuevas.
- Al terminar, `mvn -q test` tiene que pasar completo.

El pull request del proyecto final lleva además `semana3/`, `.github/skills/verificar-taskflow/casos-progress.ps1`
y una línea nueva en `verificar.ps1`. Esos archivos los agregas tú en el proceso (PF-2 a PF-7 de la guía),
no el agente: no cuentan contra esta restricción.


[cost: 7% used · $0.28 left]
````

</details>


---

<sub>7s</sub>

### `grep`

**^import|public Project\\(|public Task\\(|findByProjectId**

`"^import|public Project\(|public Task\(|findByProjectId" (src/main/java/com/taskflow/service/ProjectService.java, src/main/java/com/taskflow/model/Project.java, src/main/java/com/taskflow/model/Task.java, src/main/java/com/taskflow/repository/TaskRepository.java)`

<details>
<summary>59 matches</summary>

```
[grep content: 53 matches across 4 file(s) under src/main/java/com/taskflow; delimited groups]

service/ProjectService.java (25 match(es)):
  3: import com.taskflow.dto.ProjectProgressResponse;
  4: import com.taskflow.dto.ProjectRequest;
  5: import com.taskflow.dto.ProjectSummaryResponse;
  6: import com.taskflow.exception.ProjectNotFoundException;
  7: import com.taskflow.mapper.ProjectMapper;
  8: import com.taskflow.model.Project;
  9: import com.taskflow.model.Task;
  10: import com.taskflow.model.TaskStatus;
  11: import com.taskflow.model.User;
  12: import com.taskflow.repository.ProjectRepository;
  13: import com.taskflow.repository.TaskRepository;
  14: import com.taskflow.repository.UserRepository;
  15: import org.springframework.security.core.userdetails.UsernameNotFoundException;
  16: import org.springframework.stereotype.Service;
  18: import java.time.LocalDate;
  19: import java.util.Comparator;
  20: import java.util.EnumMap;
  21: import java.util.List;
  22: import java.util.Map;
  23: import java.util.Optional;
  32:  *   - 'tareasDe' usa la derived query taskRepository.findByProjectId(id) en vez de filtrar findAll()
  60:      * Las tareas de un proyecto, con la derived query taskRepository.findByProjectId(projectId):
  67:         return taskRepository.findByProjectId(projectId);
  75:         List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
  94:                     List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());

repository/TaskRepository.java (5 match(es)):
  3: import com.taskflow.model.Task;
  4: import com.taskflow.model.TaskStatus;
  5: import org.springframework.data.jpa.repository.JpaRepository;
  7: import java.util.List;
  29:     List<Task> findByProjectId(Long projectId);

model/Task.java (15 match(es)):
  3: import com.taskflow.exception.TaskValidationException;
  4: import jakarta.persistence.Column;
  5: import jakarta.persistence.Entity;
  6: import jakarta.persistence.EnumType;
  7: import jakarta.persistence.Enumerated;
  8: import jakarta.persistence.FetchType;
  9: import jakarta.persistence.GeneratedValue;
  10: import jakarta.persistence.GenerationType;
  11: import jakarta.persistence.Id;
  12: import jakarta.persistence.JoinColumn;
  13: import jakarta.persistence.ManyToOne;
  14: import jakarta.persistence.Table;
  16: import java.time.LocalDate;
  17: import java.util.Objects;
  107:     public Task(Long id, String title, String description, TaskStatus status,

model/Project.java (8 match(es)):
  3: import jakarta.persistence.Column;
  4: import jakarta.persistence.Entity;
  5: import jakarta.persistence.GeneratedValue;
  6: import jakarta.persistence.GenerationType;
  7: import jakarta.persistence.Id;
  8: import jakarta.persistence.Table;
  10: import java.time.LocalDate;
  48:     public Project(Long id, String name, String description, Long ownerId, LocalDate createdAt) {

[cost: 15% used · $0.26 left]
```

</details>


---

<sub>16s</sub>

### Copilot

Revisé el diff completo contra `specs/progress.md` y el código actual. No ejecuté nada: solo leo.

| # | Gravedad | Archivo:línea | Checklist | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Sugerencia | `ProgresoProyectosServiceTest` (único test) | 7 | Un solo caso mezcla cálculo, redondeo, orden y proyecto vacío. Cubre todo lo que la spec enumera, pero si falla no se sabe cuál regla se rompió. Además, 1 de 8 → `12.5` (regla 3) no se prueba. | Opcional: separar en casos, o añadir un proyecto con 1 de 8. |
| 2 | Sugerencia | `ProgresoProyectosControllerTest` | 7 | Solo se cubre el 200 con mock. El 401 sin token no se prueba en el slice porque `addFilters = false`, tal como pide la spec. | Cubrirlo en `casos-progress.ps1` (verificación de punta a punta). |
| 3 | Sugerencia | `ProjectService.progresoPorProyecto` | 5 | Hace una consulta de tareas por proyecto (N+1). La spec lo impone: no se pueden agregar métodos a los repositorios. | Ninguna acción. |
| 4 | Sugerencia | `ProjectService` (Javadoc) | 6 | El Javadoc dice «con double (doneTasks * 100.0 / total)», pero el código usa `Math.round(terminadas * 1000.0 / total) / 10.0`. Es equivalente, pero la fórmula escrita no es la literal. | Ajustar el Javadoc a la fórmula real. |

**Por punto de la checklist**
- **Alcance:** los 6 archivos del diff son exactamente los que la spec permite. No toca `SecurityConfig`, `pom.xml` ni `application*.yml`.
- **Tests existentes:** el diff no tiene líneas `-` en `src/test/`. Los dos tests son archivos nuevos.
- **Reglas del dominio:** compara con `TaskStatus.DONE`, que es lo que pide la spec. No reescribe `estaVencida()` ni `SIN_ASIGNAR`, que aquí no aplican.
- **Contrato:**
  - Ruta `/reports/progress`, sin `/api`.
  - Los campos del record son `projectId`, `projectName`, `totalTasks`, `doneTasks` y `percentDone`, con los tipos de la spec.
  - Ordena por id ascendente.
  - Sin tareas devuelve `0.0`, sin dividir entre cero.
  - 1 de 3 da `33.3`.
- **Convenciones:** DTO como `record`, mapper manual `aProgreso` con la firma de la spec, lógica en el service, inyección por constructor, sin Lombok y sin manejador genérico.
- **Comentarios:** son ciertos salvo el matiz del #4.
- **Tests:** el unit usa tareas reales (`Task` y `Project`) y mockea solo los repositorios. Fallaría si el orden, el redondeo o el caso vacío estuvieran mal.

**Casos sin test**
- 1 de 8 → `12.5` (la spec lo cita como ejemplo; solo se prueba 33.3).
- 401 sin token: no hay test automatizado en el diff. Se cubriría con el script de verificación (`casos-progress.ps1`), que no está en este diff.
- Con la semilla, el PATCH a DONE y `40.0` también quedan para ese script.

Veredicto: APROBADO

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
