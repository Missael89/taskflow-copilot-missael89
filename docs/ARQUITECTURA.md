# Arquitectura de TaskFlow

TaskFlow es una API REST construida con Java 21 y Spring Boot 3.5.3. El punto de entrada es
`TaskflowApiApplication`, en `src/main/java/com/taskflow/TaskflowApiApplication.java`. La aplicación
sirve también la interfaz web estática que está en `src/main/resources/static/`.

## Capas y paquetes

El flujo general es `controller` → `service` → `repository`, con las entidades y sus reglas en
`model`. Los controladores exponen DTOs, nunca entidades JPA directamente.

- **`com.taskflow.controller`**: adapta HTTP al caso de uso. `TaskController`, `ProjectController`,
  `AuthController` e `InfoController` reciben peticiones, aplican `@Valid`, delegan en servicios y
  construyen respuestas HTTP. Están en `src/main/java/com/taskflow/controller/`.
- **`com.taskflow.dto`**: contratos de entrada y salida. Incluye `TaskRequest`, `TaskResponse`,
  `TaskStatusUpdateRequest`, `ProjectRequest`, `ProjectResponse` y `ErrorResponse`, además de los
  DTOs de autenticación en `com.taskflow.dto.auth`. Sus archivos están en
  `src/main/java/com/taskflow/dto/` y `src/main/java/com/taskflow/dto/auth/`.
- **`com.taskflow.mapper`**: conversiones manuales entre DTOs y entidades. `TaskMapper` y
  `ProjectMapper` están en `src/main/java/com/taskflow/mapper/`.
- **`com.taskflow.service`**: casos de uso y coordinación. `TaskService`, `ProjectService`,
  `AuthService`, `ReportService`, `TaskOrders` y `JpaUserDetailsService` están en
  `src/main/java/com/taskflow/service/`.
- **`com.taskflow.model`**: entidades JPA con comportamiento y tipos del dominio. `Task`, `Project`
  y `User` son entidades; `TaskStatus`, `Priority` y `Role` son enums. Están en
  `src/main/java/com/taskflow/model/`.
- **`com.taskflow.repository`**: contratos Spring Data JPA. `TaskRepository`, `ProjectRepository`
  y `UserRepository` están en `src/main/java/com/taskflow/repository/`. Spring crea sus
  implementaciones en tiempo de ejecución.
- **`com.taskflow.security`**: autenticación y autorización. `JwtService`,
  `JwtAuthenticationFilter` y `ProjectSecurity` están en `src/main/java/com/taskflow/security/`.
- **`com.taskflow.config`**: configuración transversal. `SecurityConfig`, `DataSeeder` y
  `OpenApiConfig` están en `src/main/java/com/taskflow/config/`.
- **`com.taskflow.advice` y `com.taskflow.exception`**: `GlobalExceptionHandler` traduce
  excepciones conocidas a respuestas uniformes; las excepciones de dominio están en
  `src/main/java/com/taskflow/exception/`. El advice está en
  `src/main/java/com/taskflow/advice/GlobalExceptionHandler.java`.

## Recorrido de `POST /projects/{projectId}/tasks`

### 1. Seguridad antes del controlador

La petición pasa primero por la cadena definida en `SecurityConfig`, en
`src/main/java/com/taskflow/config/SecurityConfig.java`. La cadena es stateless y exige
autenticación para las rutas que no son públicas. `POST /projects/{projectId}/tasks` no está entre
las excepciones públicas, por lo que necesita `Authorization: Bearer <token>`.

`JwtAuthenticationFilter`, en `src/main/java/com/taskflow/security/JwtAuthenticationFilter.java`,
lee el header y delega la validación a `JwtService`, en
`src/main/java/com/taskflow/security/JwtService.java`. `JwtService` verifica la firma y la
expiración; después el filtro carga de nuevo el usuario mediante `JpaUserDetailsService` y coloca
sus authorities en el `SecurityContext`. Si falta el token, Spring responde `401`; si el token es
inválido o expiró, el propio filtro responde `401`.

### 2. Entrada HTTP y validación

`TaskController.createTask`, en
`src/main/java/com/taskflow/controller/TaskController.java`, recibe el `projectId` de la ruta y
un `TaskRequest` desde el JSON. `TaskRequest`, en
`src/main/java/com/taskflow/dto/TaskRequest.java`, permite `title`, `description`, `priority`,
`assigneeId` y `dueDate`. No permite que el cliente envíe `id`, `status` ni `projectId`: el id lo
asigna la base de datos, el estado inicial siempre es `TODO` y el proyecto lo determina la ruta.

La anotación `@Valid` aplica las restricciones de forma de `TaskRequest`: título no vacío y de 3 a
120 caracteres, y prioridad obligatoria. Si falla, Spring lanza
`MethodArgumentNotValidException` y `GlobalExceptionHandler`, en
`src/main/java/com/taskflow/advice/GlobalExceptionHandler.java`, responde `400`.

### 3. Comprobación del proyecto

Antes de crear la tarea, `TaskController.createTask` llama a
`ProjectService.buscarPorId(projectId)`. `ProjectService`, en
`src/main/java/com/taskflow/service/ProjectService.java`, delega en
`ProjectRepository`, en `src/main/java/com/taskflow/repository/ProjectRepository.java`.

Si el `Optional` está vacío, el controlador lanza `ProjectNotFoundException`, en
`src/main/java/com/taskflow/exception/ProjectNotFoundException.java`. El advice la convierte en
`404`. Si el proyecto existe, su entidad `Project` no se envía al siguiente paso: solo se continúa
con el identificador de proyecto.

### 4. Creación de la entidad y reglas de negocio

El controlador llama a `TaskService.crear(request, projectId)`. `TaskService`, en
`src/main/java/com/taskflow/service/TaskService.java`, usa `TaskMapper.aEntidadNueva`. `TaskMapper`,
en `src/main/java/com/taskflow/mapper/TaskMapper.java`, pasa los datos del DTO y el `projectId` a
`Task.crear`.

`Task`, en `src/main/java/com/taskflow/model/Task.java`, es a la vez entidad JPA y objeto con
comportamiento. `Task.crear`:

1. Rechaza una `dueDate` anterior a la fecha actual.
2. Delega las invariantes comunes al constructor público.
3. Crea la tarea con `id == null` y `status == TODO`.

El constructor valida que el título sea válido y que `projectId` no sea nulo. Estas reglas producen
`TaskValidationException`, en `src/main/java/com/taskflow/exception/TaskValidationException.java`,
que el advice traduce a `400`. La regla de transición “no pasar a `DONE` sin responsable” vive
también en `Task`, dentro de `setStatus`; no se copia en el controlador ni en el servicio.

### 5. Persistencia

`TaskService.crear` entrega la entidad a `TaskRepository.save`. `TaskRepository`, en
`src/main/java/com/taskflow/repository/TaskRepository.java`, extiende `JpaRepository<Task, Long>`.
Spring Data JPA y Hibernate convierten la entidad en un `INSERT` sobre la tabla `tasks`; la
estrategia `IDENTITY` de `Task` permite que la base de datos genere el identificador. Los enums
`status` y `priority` se almacenan como texto, y `projectId` se guarda en la columna `project_id`.

La conexión y el esquema dependen del perfil de ejecución. La configuración de prueba está en
`src/main/resources/application-test.yml`; los perfiles de desarrollo y producción se encuentran
en `src/main/resources/`.

### 6. Respuesta HTTP

Con la entidad ya guardada, `TaskController.createTask` construye una respuesta `201 Created`.
La cabecera `Location` apunta a `/tasks/{id}`, que es la ruta de lectura del recurso. El cuerpo se
crea con `TaskMapper.aResponse` y tiene forma de `TaskResponse`, definido en
`src/main/java/com/taskflow/dto/TaskResponse.java`; la entidad `Task` no cruza la frontera HTTP.

## Dónde viven las reglas de negocio

Las reglas de forma de una petición viven en los DTOs, por ejemplo `TaskRequest`, y se ejecutan en
el borde HTTP mediante `@Valid`. Las invariantes y el comportamiento propios de una tarea viven en
`Task`: creación mediante `Task.crear`, validación de título y proyecto, transición de estado y
`estaVencida()`.

Los servicios coordinan casos de uso, repositorios y traducción de errores, pero no duplican las
reglas de la entidad. Por ejemplo, `TaskService.cambiarStatus` llama a `Task.setStatus` y convierte
la `TaskValidationException` en `TaskStateException`, en
`src/main/java/com/taskflow/exception/TaskStateException.java`, para que la API responda `422`.
`ProjectService` comprueba la existencia de proyectos y usa `TaskRepository.findByProjectId` para
consultar sus tareas.

Las reglas relacionadas con autorización también están separadas del dominio de `Task`. El borrado
de proyectos usa `@PreAuthorize` en `ProjectController`: permite a un `ADMIN` o al propietario
comprobado por `ProjectSecurity`, en
`src/main/java/com/taskflow/security/ProjectSecurity.java`.

## Seguridad con JWT

`AuthController`, en `src/main/java/com/taskflow/controller/AuthController.java`, expone registro y
login. `AuthService`, en `src/main/java/com/taskflow/service/AuthService.java`, registra usuarios
con contraseñas codificadas mediante BCrypt y autentica el login con `AuthenticationManager`.
`JpaUserDetailsService` carga los usuarios desde `UserRepository` y transforma sus roles en
authorities `ROLE_USER` o `ROLE_ADMIN`.

Después de un login correcto, `JwtService.generateToken` firma un token HMAC que contiene el
username como subject, la autoridad principal y las fechas de emisión y expiración. El token no
guarda la contraseña ni otros datos sensibles. El servidor no mantiene sesión: cada petición debe
presentar su token.

`SecurityConfig` permite sin autenticación `/auth/**`, `/info`, Swagger, la consola H2 y los
recursos de la UI estática. Todas las demás rutas requieren autenticación. La diferencia entre
`401` y `403` es intencional: `401` significa que falta una autenticación válida; `403` significa
que el usuario autenticado no tiene permiso. `GlobalExceptionHandler` atiende errores del flujo MVC,
mientras que `JwtAuthenticationFilter` genera directamente el `401` de un token inválido porque
el filtro se ejecuta antes del controlador.

## Organización de los tests

Los tests están en `src/test/java/com/taskflow/` y se separan por el nivel que prueban:

- **Unitarios** (`unit`): no levantan Spring. `TaskServiceTest`, en
  `src/test/java/com/taskflow/unit/TaskServiceTest.java`, prueba la coordinación del servicio con
  Mockito; `TaskValidationTest`, en `src/test/java/com/taskflow/unit/TaskValidationTest.java`,
  prueba las reglas de `Task`; `ReportServiceTest`, en
  `src/test/java/com/taskflow/unit/ReportServiceTest.java`, prueba `ReportService`.
- **Slice** (`slice`): levantan solo una parte del contexto. `TaskControllerTest`, en
  `src/test/java/com/taskflow/slice/TaskControllerTest.java`, usa `@WebMvcTest` y mocks de los
  servicios para probar rutas, validación, DTOs y advice. `ProjectControllerTest`, en
  `src/test/java/com/taskflow/slice/ProjectControllerTest.java`, prueba el controlador de
  proyectos. `TaskRepositoryTest`, en
  `src/test/java/com/taskflow/slice/TaskRepositoryTest.java`, usa `@DataJpaTest` para probar las
  consultas de `TaskRepository` con una base embebida.
- **Integración** (`integration`): levantan la aplicación completa con `@SpringBootTest`.
  `SecurityRulesTest`, en `src/test/java/com/taskflow/integration/SecurityRulesTest.java`, prueba
  la cadena JWT con tokens reales obtenidos mediante login. `FlujoCompletoE2ETest`, en
  `src/test/java/com/taskflow/integration/FlujoCompletoE2ETest.java`, recorre registro, login,
  creación de proyecto, creación de tarea, cambio de estado y lectura. `AuthControllerTest`,
  `InfoControllerTest` y `TaskflowApiApplicationTests` cubren otros flujos de integración.

`TaskRepositoryPostgresIT`, en
`src/test/java/com/taskflow/integration/TaskRepositoryPostgresIT.java`, es la prueba adicional
contra PostgreSQL mediante Testcontainers. La suite habitual se ejecuta con `mvn -q test`; los
tests `*IT.java` requieren Docker y se habilitan explícitamente con
`mvn -q test -Ddocker.tests=true`.
