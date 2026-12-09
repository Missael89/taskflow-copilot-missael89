# Copilot CLI Session

> [!NOTE]
> - **Session ID:** `2978ce95-a00a-471b-8222-522e4a7b32c2`  
> - **Started:** 12/8/2026, 8:36:07 PM  
> - **Duration:** 18s  
> - **Exported:** 12/8/2026, 8:36:26 PM  

---

<sub>2s</sub>

### User

Revisa evidencia/dia4/summary.diff contra la especificación specs/summary.md.

---

<sub>4s</sub>

### `view` — Failed

**view the file at /Users/misaellopezortiz/taskflow-copilot-missael89/evidencia/dia4/summary.diff.**

`/Users/misaellopezortiz/taskflow-copilot-missael89/evidencia/dia4/summary.diff`

```
Path does not exist
```


---

<sub>4s</sub>

### `view`

**view the file at /Users/misaellopezortiz/taskflow-copilot-missael89/specs/summary.md.**

`/Users/misaellopezortiz/taskflow-copilot-missael89/specs/summary.md`

<details>
<summary>53 lines</summary>

````
## Qué se pide

Un endpoint nuevo, `GET /projects/{id}/summary`, que resume un proyecto: **cuántas tareas tiene en
cada estado y cuántas están vencidas**. Sirve para pintar un tablero sin descargar todas las tareas del
proyecto. Pide el token de `POST /auth/login`, como todo lo que no es público.

## Respuesta 200

```json
{
  "projectId": 2,
  "projectName": "App Móvil",
  "totalTasks": 4,
  "byStatus": { "TODO": 1, "IN_PROGRESS": 2, "DONE": 1 },
  "overdue": 1
}
```

| Campo | Tipo | Qué es |
|---|---|---|
| `projectId` | número | el `id` del proyecto pedido |
| `projectName` | texto | el `name` del proyecto |
| `totalTasks` | número | cuántas tareas tiene el proyecto |
| `byStatus` | objeto | una clave por cada valor de `TaskStatus` (`TODO`, `IN_PROGRESS`, `DONE`), **siempre las tres**, aunque valgan 0 |
| `overdue` | número | cuántas tareas del proyecto cumplen `Task.estaVencida()` |

## Reglas

1. **Vencida** es exactamente lo que ya dice `Task.estaVencida()`: tiene fecha límite, la fecha ya pasó y
   el estado no es `DONE`. Se reutiliza ese método; no se reescribe la regla en el servicio.
2. Un proyecto **sin tareas** responde 200 con `totalTasks` 0, las tres claves de `byStatus` en 0 y `overdue` 0.
3. Un proyecto **que no existe** responde **404** con el `ErrorResponse` uniforme de siempre
   (`ProjectNotFoundException`, igual que `GET /projects/{id}`).
4. **Sin token** responde **401**, como todo lo que no es público.
5. Cualquier usuario autenticado puede pedir el resumen de cualquier proyecto (igual que `GET /projects/{id}/tasks`).

## Resultado esperado con la semilla del perfil `h2`

| Petición | `totalTasks` | `byStatus` | `overdue` |
|---|---|---|---|
| `GET /projects/1/summary` | 5 | `TODO` 3 · `IN_PROGRESS` 1 · `DONE` 1 | 0 (la tarea 2 tiene fecha pasada, pero está `DONE`) |
| `GET /projects/2/summary` | 4 | `TODO` 1 · `IN_PROGRESS` 2 · `DONE` 1 | 1 (la tarea 7) |
| `GET /projects/3/summary` | 0 | `TODO` 0 · `IN_PROGRESS` 0 · `DONE` 0 | 0 |
| `GET /projects/99/summary` | — | — | 404 |

Si antes de probar creaste tareas en un proyecto (por la UI o con el servidor MCP), `totalTasks` y
`TODO` de ese proyecto suben en la misma cantidad. Al reiniciar la app con el perfil `h2` vuelven a
ser los de la tabla.

## Cómo se construye (convenciones de TaskFlow)

- DTO de salida: un `record` en `com.taskflow.dto`, `ProjectSummaryResponse`.
- La lógica de conteo va en el servicio (`ProjectService`), no en el controller.
- El controller solo traduce HTTP: busca el proyecto (404 si no existe) y delega.
- Tests:
  - **unit** del servicio con Mockito: un proyecto con tareas en los tres estados y una vencida; un proyecto sin tareas.
  - **slice** `@WebMvcTest` del controller: 200 con el JSON de arriba y 404 con un proyecto inexistente.
- `mvn -q test` en verde al terminar, sin modificar tests existentes.

## Criterios de aceptación

- [ ] `GET /projects/2/summary` con el token de `ana` devuelve el JSON del ejemplo.
- [ ] `GET /projects/3/summary` devuelve ceros en los cinco números.
- [ ] `GET /projects/99/summary` devuelve 404.
- [ ] `mvn -q test` en verde: los tests de antes más los nuevos.


[cost: 9% used · $0.27 left]
````

</details>


---

<sub>4s</sub>

### `glob`

**\*\*/\*.diff**

`"**/*.diff"`

```
./evidenciadia4summary.diff

[cost: 11% used · $0.27 left]
```


---

<sub>6s</sub>

### `view`

**view the file at /Users/misaellopezortiz/taskflow-copilot-missael89/evidenciadia4summary.diff.**

`/Users/misaellopezortiz/taskflow-copilot-missael89/evidenciadia4summary.diff`

<details>
<summary>275 lines</summary>

```diff
diff --git a/src/main/java/com/taskflow/controller/ProjectController.java b/src/main/java/com/taskflow/controller/ProjectController.java
index bef609e..1e5225d 100644
--- a/src/main/java/com/taskflow/controller/ProjectController.java
+++ b/src/main/java/com/taskflow/controller/ProjectController.java
@@ -2,6 +2,7 @@ package com.taskflow.controller;
 
 import com.taskflow.dto.ProjectRequest;
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.dto.TaskResponse;
 import com.taskflow.exception.ProjectNotFoundException;
 import com.taskflow.mapper.ProjectMapper;
@@ -86,6 +87,16 @@ public class ProjectController {
         return tareas.stream().map(TaskMapper::aResponse).toList();
     }
 
+    /** GET /projects/{id}/summary — 200 con el resumen; 404 uniforme si el proyecto no existe. */
+    @Operation(summary = "Resumen de un proyecto",
+            description = "Tareas por estado (siempre los tres) y cuántas están vencidas. 404 si el proyecto no existe.")
+    @GetMapping("/projects/{id}/summary")
+    public ProjectSummaryResponse getResumen(@PathVariable("id") Long id) {
+        Project proyecto = projectService.buscarPorId(id)
+                .orElseThrow(() -> new ProjectNotFoundException(id));
+        return projectService.resumen(proyecto);
+    }
+
     /**
      * POST /projects — 201 + Location a /projects/{id}. @Valid dispara Bean Validation (400 si falla).
      * El owner sale del JWT — el Authentication (inyectado por Spring Security) trae el username
diff --git a/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
new file mode 100644
index 0000000..ecc5d9f
--- /dev/null
+++ b/src/main/java/com/taskflow/dto/ProjectSummaryResponse.java
@@ -0,0 +1,15 @@
+package com.taskflow.dto;
+
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
+
+/** Contrato de salida de GET /projects/{id}/summary: tareas por estado y vencidas. */
+public record ProjectSummaryResponse(
+        Long projectId,
+        String projectName,
+        long totalTasks,
+        Map<TaskStatus, Long> byStatus,
+        long overdue
+) {
+}
diff --git a/src/main/java/com/taskflow/mapper/ProjectMapper.java b/src/main/java/com/taskflow/mapper/ProjectMapper.java
index 38f44a0..bb05ec2 100644
--- a/src/main/java/com/taskflow/mapper/ProjectMapper.java
+++ b/src/main/java/com/taskflow/mapper/ProjectMapper.java
@@ -1,7 +1,11 @@
 package com.taskflow.mapper;
 
 import com.taskflow.dto.ProjectResponse;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+
+import java.util.Map;
 
 /**
  * ProjectMapper — puente DTO &lt;-&gt; dominio del lado Project. Estático, a mano, sin MapStruct.
@@ -16,6 +20,12 @@ public final class ProjectMapper {
         // no instanciable
     }
 
+    /** Conteos ya calculados por el service -> DTO de GET /projects/{id}/summary. */
+    public static ProjectSummaryResponse aResumen(Project p, long total,
+                                                  Map<TaskStatus, Long> porEstado, long vencidas) {
+        return new ProjectSummaryResponse(p.getId(), p.getName(), total, porEstado, vencidas);
+    }
+
     /** Entidad -> DTO de salida. ownerId sale directo del campo (sin puente por objeto). */
     public static ProjectResponse aResponse(Project p) {
         return new ProjectResponse(p.getId(), p.getName(), p.getDescription(),
diff --git a/src/main/java/com/taskflow/service/ProjectService.java b/src/main/java/com/taskflow/service/ProjectService.java
index b3e9d0f..e09920d 100644
--- a/src/main/java/com/taskflow/service/ProjectService.java
+++ b/src/main/java/com/taskflow/service/ProjectService.java
@@ -1,9 +1,12 @@
 package com.taskflow.service;
 
 import com.taskflow.dto.ProjectRequest;
+import com.taskflow.dto.ProjectSummaryResponse;
 import com.taskflow.exception.ProjectNotFoundException;
+import com.taskflow.mapper.ProjectMapper;
 import com.taskflow.model.Project;
 import com.taskflow.model.Task;
+import com.taskflow.model.TaskStatus;
 import com.taskflow.model.User;
 import com.taskflow.repository.ProjectRepository;
 import com.taskflow.repository.TaskRepository;
@@ -12,7 +15,9 @@ import org.springframework.security.core.userdetails.UsernameNotFoundException;
 import org.springframework.stereotype.Service;
 
 import java.time.LocalDate;
+import java.util.EnumMap;
 import java.util.List;
+import java.util.Map;
 import java.util.Optional;
 
 /**
@@ -60,6 +65,21 @@ public class ProjectService {
         return taskRepository.findByProjectId(projectId);
     }
 
+    /**
+     * Resumen de un proyecto: total, conteo por estado (siempre los tres estados) y vencidas.
+     * Vencida = Task.estaVencida(); la regla no se reescribe aquí.
+     */
+    public ProjectSummaryResponse resumen(Project proyecto) {
+        List<Task> tareas = taskRepository.findByProjectId(proyecto.getId());
+        Map<TaskStatus, Long> porEstado = new EnumMap<>(TaskStatus.class);
+        for (TaskStatus estado : TaskStatus.values()) {
+            porEstado.put(estado, 0L);
+        }
+        tareas.forEach(t -> porEstado.merge(t.getStatus(), 1L, Long::sum));
+        long vencidas = tareas.stream().filter(Task::estaVencida).count();
+        return ProjectMapper.aResumen(proyecto, tareas.size(), porEstado, vencidas);
+    }
+
     /**
      * Crea un proyecto (POST): el request trae name y description; el ownerId NO es una constante
      * — se resuelve del USERNAME AUTENTICADO (el que puso el JWT en el
diff --git a/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
new file mode 100644
index 0000000..6dd2504
--- /dev/null
+++ b/src/test/java/com/taskflow/slice/ProjectSummaryControllerTest.java
@@ -0,0 +1,65 @@
+package com.taskflow.slice;
+
+import com.taskflow.controller.ProjectController;
+import com.taskflow.dto.ProjectSummaryResponse;
+import com.taskflow.model.Project;
+import com.taskflow.model.TaskStatus;
+import com.taskflow.security.JwtAuthenticationFilter;
+import com.taskflow.service.ProjectService;
+import org.junit.jupiter.api.Test;
+import org.springframework.beans.factory.annotation.Autowired;
+import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
+import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
+import org.springframework.test.context.bean.override.mockito.MockitoBean;
+import org.springframework.test.web.servlet.MockMvc;
+
+import java.util.Map;
+import java.util.Optional;
+
+import static org.mockito.ArgumentMatchers.any;
+import static org.mockito.Mockito.when;
+import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
+import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
+
+/** Slice web de GET /projects/{id}/summary: solo la capa HTTP; la lógica se prueba en el unit. */
+@WebMvcTest(ProjectController.class)
+@AutoConfigureMockMvc(addFilters = false)
+class ProjectSummaryControllerTest {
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
+    void getResumen_existente_devuelve200ConCadaCampo() throws Exception {
+        when(projectService.buscarPorId(2L)).thenReturn(Optional.of(new Project(2L, "App Móvil", "d", 1L, null)));
+        when(projectService.resumen(any(Project.class))).thenReturn(new ProjectSummaryResponse(
+                2L, "App Móvil", 4,
+                Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), 1));
+
+        mockMvc.perform(get("/projects/2/summary"))
+                .andExpect(status().isOk())
+                .andExpect(jsonPath("$.projectId").value(2))
+                .andExpect(jsonPath("$.projectName").value("App Móvil"))
+                .andExpect(jsonPath("$.totalTasks").value(4))
+                .andExpect(jsonPath("$.byStatus.TODO").value(1))
+                .andExpect(jsonPath("$.byStatus.IN_PROGRESS").value(2))
+                .andExpect(jsonPath("$.byStatus.DONE").value(1))
+                .andExpect(jsonPath("$.overdue").value(1));
+    }
+
+    @Test
+    void getResumen_proyectoInexistente_devuelve404() throws Exception {
+        when(projectService.buscarPorId(99L)).thenReturn(Optional.empty());
+
+        mockMvc.perform(get("/projects/99/summary"))
+                .andExpect(status().isNotFound())
+                .andExpect(jsonPath("$.status").value(404));
+    }
+}
diff --git a/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
new file mode 100644
index 0000000..aabf6fe
--- /dev/null
+++ b/src/test/java/com/taskflow/unit/ProjectSummaryServiceTest.java
@@ -0,0 +1,78 @@
+package com.taskflow.unit;
+
+import com.taskflow.dto.ProjectSummaryResponse;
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
+import java.time.LocalDate;
+import java.util.List;
+import java.util.Map;
+
+import static org.junit.jupiter.api.Assertions.assertEquals;
+import static org.mockito.Mockito.when;
+
+/** Unit de ProjectService.resumen: sin Spring, repositorios mockeados, tareas reales. */
+@ExtendWith(MockitoExtension.class)
+class ProjectSummaryServiceTest {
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
+    private final Project proyecto = new Project(2L, "App Móvil", "d", 1L, null);
+
+    @Test
+    void resumen_tareasEnLosTresEstados_cuentaPorEstadoYVencidas() throws TaskValidationException {
+        LocalDate pasada = LocalDate.now().minusDays(3);
+        LocalDate futura = LocalDate.now().plusDays(3);
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of(
+                tarea(1L, TaskStatus.TODO, futura),
+                tarea(2L, TaskStatus.IN_PROGRESS, pasada),   // vencida
+                tarea(3L, TaskStatus.IN_PROGRESS, null),
+                tarea(4L, TaskStatus.DONE, pasada)));        // pasada pero DONE: no vencida
+
+        ProjectSummaryResponse r = service.resumen(proyecto);
+
+        assertEquals(2L, r.projectId());
+        assertEquals("App Móvil", r.projectName());
+        assertEquals(4, r.totalTasks());
+        assertEquals(Map.of(TaskStatus.TODO, 1L, TaskStatus.IN_PROGRESS, 2L, TaskStatus.DONE, 1L), r.byStatus());
+        assertEquals(1, r.overdue());
+    }
+
+    @Test
+    void resumen_proyectoSinTareas_todoEnCero() {
+        when(taskRepository.findByProjectId(2L)).thenReturn(List.of());
+
+        ProjectSummaryResponse r = service.resumen(proyecto);
+
+        assertEquals(0, r.totalTasks());
+        assertEquals(Map.of(TaskStatus.TODO, 0L, TaskStatus.IN_PROGRESS, 0L, TaskStatus.DONE, 0L), r.byStatus());
+        assertEquals(0, r.overdue());
+    }
+
+    private Task tarea(Long id, TaskStatus status, LocalDate fecha) throws TaskValidationException {
+        Long responsable = status == TaskStatus.DONE ? 1L : null;
+        return new Task(id, "Tarea " + id, "d", status, Priority.MED, 2L, responsable, fecha);
+    }
+}


[cost: 12% used · $0.26 left]
```

</details>


---

<sub>9s</sub>

### `grep`

**^import|class ProjectController|public Project\\(|public Task\\(|ProjectNotFoundException\\(**

`"^import|class ProjectController|public Project\(|public Task\(|ProjectNotFoundException\(" (src/main/java/com/taskflow/controller/ProjectController.java, src/main/java/com/taskflow/model/Project.java, src/main/java/com/taskflow/exception/ProjectNotFoundException.java)`

<details>
<summary>45 matches</summary>

```
[grep content: 41 matches across 3 file(s) under src/main/java/com/taskflow; delimited groups]

exception/ProjectNotFoundException.java:16:     public ProjectNotFoundException(Long id) {

model/Project.java (8 match(es)):
  3: import jakarta.persistence.Column;
  4: import jakarta.persistence.Entity;
  5: import jakarta.persistence.GeneratedValue;
  6: import jakarta.persistence.GenerationType;
  7: import jakarta.persistence.Id;
  8: import jakarta.persistence.Table;
  10: import java.time.LocalDate;
  48:     public Project(Long id, String name, String description, Long ownerId, LocalDate createdAt) {

controller/ProjectController.java (32 match(es)):
  3: import com.taskflow.dto.ProjectRequest;
  4: import com.taskflow.dto.ProjectResponse;
  5: import com.taskflow.dto.ProjectSummaryResponse;
  6: import com.taskflow.dto.TaskResponse;
  7: import com.taskflow.exception.ProjectNotFoundException;
  8: import com.taskflow.mapper.ProjectMapper;
  9: import com.taskflow.mapper.TaskMapper;
  10: import com.taskflow.model.Project;
  11: import com.taskflow.model.Task;
  12: import com.taskflow.model.TaskStatus;
  13: import com.taskflow.service.ProjectService;
  14: import io.swagger.v3.oas.annotations.Operation;
  15: import io.swagger.v3.oas.annotations.tags.Tag;
  16: import jakarta.validation.Valid;
  17: import org.springframework.http.ResponseEntity;
  18: import org.springframework.security.access.prepost.PreAuthorize;
  19: import org.springframework.security.core.Authentication;
  20: import org.springframework.web.bind.annotation.DeleteMapping;
  21: import org.springframework.web.bind.annotation.GetMapping;
  22: import org.springframework.web.bind.annotation.PathVariable;
  23: import org.springframework.web.bind.annotation.PostMapping;
  24: import org.springframework.web.bind.annotation.PutMapping;
  25: import org.springframework.web.bind.annotation.RequestBody;
  26: import org.springframework.web.bind.annotation.RequestParam;
  27: import org.springframework.web.bind.annotation.RestController;
  28: import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
  30: import java.net.URI;
  31: import java.util.List;
  42: public class ProjectController {
  66:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  82:                 .orElseThrow(() -> new ProjectNotFoundException(id));
  96:                 .orElseThrow(() -> new ProjectNotFoundException(id));

[cost: 19% used · $0.24 left]
```

</details>


---

<sub>9s</sub>

### `grep`

**estaVencida|public Task\\(**

`"estaVencida|public Task\(" (src/main/java/com/taskflow/model/Task.java)`

<details>
<summary>17 matches</summary>

```
src/main/java/com/taskflow/model/Task.java:107:    public Task(Long id, String title, String description, TaskStatus status,
src/main/java/com/taskflow/model/Task.java-108-                Priority priority, Long projectId, Long assigneeId, LocalDate dueDate)
src/main/java/com/taskflow/model/Task.java-109-            throws TaskValidationException {
src/main/java/com/taskflow/model/Task.java-110-        // Invariante 1: título obligatorio, 3-120 chars.
src/main/java/com/taskflow/model/Task.java-111-        if (title == null || title.isBlank()) {
--
src/main/java/com/taskflow/model/Task.java:152:    public boolean estaVencida() {
src/main/java/com/taskflow/model/Task.java-153-        return dueDate != null && dueDate.isBefore(LocalDate.now()) && status != TaskStatus.DONE;
src/main/java/com/taskflow/model/Task.java-154-    }
src/main/java/com/taskflow/model/Task.java-155-
src/main/java/com/taskflow/model/Task.java-156-    // ---- Getters ----
--
src/main/java/com/taskflow/model/Task.java:261:                + (estaVencida() ? " *VENCIDA*" : "")
src/main/java/com/taskflow/model/Task.java-262-                + '}';
src/main/java/com/taskflow/model/Task.java-263-    }
src/main/java/com/taskflow/model/Task.java-264-}

[cost: 19% used · $0.24 left]
```

</details>


---

<sub>18s</sub>

### Copilot

**Nota previa:** `evidencia/dia4/summary.diff` no existe. El archivo está en la raíz con el nombre `summary.diff`, que parece una ruta mal escrita. Revisé ese archivo. Revisé el diff y los archivos actuales de `Task`, `Project` y `ProjectController`. No abrí `ProjectService`, `GlobalExceptionHandler` ni `SecurityConfig`.

| # | Gravedad | Archivo:línea | Punto | Qué pasa | Qué harías |
|---|---|---|---|---|---|
| 1 | Corregir | `ProjectSummaryControllerTest` (test `getResumen_existente…`) | 7 | El test ejecuta el controlador con `addFilters = false`. No comprueba el 401 de la regla 4. El `Map.of` del mock es un `Map` común, así que tampoco demuestra que el JSON lleve las tres claves en orden de enum. | Añadir un test de 401, por ejemplo en un `@SpringBootTest` o con los filtros activos. Si se quiere asegurar el orden del JSON, usar un `EnumMap` en el mock. |
| 2 | Sugerencia | `ProjectController` (`getResumen`) | 5 | El controlador busca el proyecto con `buscarPorId` y luego llama a `resumen(proyecto)`. Cumple la spec ("busca el proyecto, 404, delega"). Pero el service recibe la entidad, así que su contrato no incluye el 404. | Opcional: que el service reciba el id y lance `ProjectNotFoundException`. No bloquea. |
| 3 | Sugerencia | `ProjectService.resumen` | 3 | Reutiliza `Task::estaVencida`, como pide la spec. Cuenta con `findByProjectId`, que ya existía. No hay hallazgo. | Ninguno. |
| 4 | Sugerencia | Javadoc de `getResumen` | 6 | Dice "404 uniforme". Es coherente con `ProjectNotFoundException`, pero no abrí `GlobalExceptionHandler` para confirmarlo. | Verificar el 404 uniforme corriendo la app con el skill `verificar-taskflow`. |

**Checklist**
- **Alcance:** coincide con la spec. Cambia el controller, el DTO, `ProjectMapper`, `ProjectService` y dos tests nuevos. No toca `SecurityConfig`, `../../pom.xml`, los `yml` ni `DataSeeder`.
- **Tests existentes:** ningún `-` dentro de `../../src/test`. Los dos tests son archivos nuevos.
- **Contrato:** los campos `projectId`, `projectName`, `totalTasks`, `byStatus` y `overdue` coinciden en nombre. `byStatus` se inicializa con las tres claves en 0. La ruta no lleva `/api` y el 404 sale de `ProjectNotFoundException`.
- **Convenciones:** DTO como `record`, mapper manual, lógica en el service, sin Lombok y sin manejador genérico.

**Casos sin test**
- 401 sin token, regla 4 de la spec.
- Un proyecto con una tarea que tenga fecha pasada y esté `DONE` (cubierto en el unit, sí). Pero no hay un test del service con un proyecto cuyo `byStatus` falte un estado y tenga tareas, por ejemplo solo `TODO`. Es menor, porque el proyecto sin tareas ya cubre las claves en 0.

Veredicto: CAMBIOS PEDIDOS

---

<sub>Generated by [GitHub Copilot CLI](https://github.com/features/copilot/cli)</sub>
