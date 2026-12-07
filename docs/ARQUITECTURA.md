# Arquitectura de TaskFlow

TaskFlow es una API REST de gestión de proyectos y tareas, construida con Java 21 y Spring Boot. El código de la aplicación vive en `taskflow-api/src/main/java/com/taskflow/`; el punto de entrada es `TaskflowApiApplication`, definido en `taskflow-api/src/main/java/com/taskflow/TaskflowApiApplication.java`.

## Capas y paquetes

- `com.taskflow.controller`: adaptadores HTTP. `TaskController`, `ProjectController` y `AuthController` reciben solicitudes, validan DTOs y traducen respuestas HTTP; delegan el trabajo en servicios.
- `com.taskflow.service`: casos de uso y coordinación. `TaskService`, `ProjectService` y `AuthService` aplican el flujo de aplicación y usan repositorios o servicios de dominio.
- `com.taskflow.model`: entidades JPA y reglas de negocio. `Task`, `Project` y `User` representan el dominio; `TaskStatus`, `Priority` y `Role` son enums.
- `com.taskflow.repository`: interfaces Spring Data JPA, como `TaskRepository`, `ProjectRepository` y `UserRepository`. Spring crea sus implementaciones en tiempo de ejecución.
- `com.taskflow.dto` y `com.taskflow.dto.auth`: contratos de entrada y salida HTTP, separados de las entidades. `TaskRequest` y `TaskResponse` describen los datos de las tareas.
- `com.taskflow.mapper`: conversiones explícitas entre contratos y dominio; `TaskMapper` transforma `TaskRequest` en `Task` y `Task` en `TaskResponse`.
- `com.taskflow.security` y `com.taskflow.config`: autenticación JWT y configuración transversal de Spring. `JwtAuthenticationFilter`, `JwtService` y `SecurityConfig` forman el recorrido de seguridad.
- `com.taskflow.advice` y `com.taskflow.exception`: excepciones de dominio y su conversión centralizada a respuestas HTTP. `GlobalExceptionHandler` genera el cuerpo uniforme de error.

## Recorrido de `POST /projects/{projectId}/tasks`

1. `TaskController.createTask` atiende la ruta. Spring deserializa el JSON en `TaskRequest` y `@Valid` aplica las restricciones de Bean Validation, como título no vacío y prioridad obligatoria. Si falla, la solicitud termina con `400`.
2. `TaskController.createTask` comprueba que el proyecto existe llamando a `ProjectService.buscarPorId(projectId)`. Si no existe, lanza `ProjectNotFoundException`, que `GlobalExceptionHandler` convierte en `404`.
3. Si existe, `TaskController.createTask` llama a `TaskService.crear(request, projectId)`. `TaskService.crear` convierte el DTO a entidad mediante `TaskMapper.aEntidadNueva`; el identificador del proyecto procede del path, no del cuerpo enviado por el cliente.
4. `TaskMapper.aEntidadNueva` crea la nueva entidad invocando `Task.crear`, que fija estado `TODO` e identificador nulo y verifica las reglas de dominio aplicables a una tarea nueva.
5. `TaskService.crear` guarda la entidad con `TaskRepository.save`. Spring Data JPA y Hibernate persisten `Task` en la tabla `tasks`; la base de datos genera el identificador.
6. `TaskService.crear` devuelve la entidad a `TaskController.createTask`, que responde `201 Created` con `Location` apuntando a `/tasks/{id}` y el cuerpo obtenido mediante `TaskMapper.aResponse`.

El DTO limita lo que el cliente puede modificar: `TaskRequest` no acepta `id`, `status` ni `projectId`. El estado inicial y el proyecto quedan bajo control de la aplicación.

## Dónde viven las reglas de negocio

Las reglas propias de una entidad están en `Task`, no duplicadas en el controlador: su constructor valida las invariantes del título y que exista proyecto; `Task.crear` impide asignar al crear una fecha límite pasada; `Task.setStatus` prohíbe pasar a `DONE` sin responsable; y `Task.estaVencida` determina si la fecha ya pasó y la tarea sigue sin terminar. La diferencia entre crear y rehidratar permite leer tareas históricas vencidas sin admitir nuevas tareas con fechas pasadas.

`TaskService` coordina esas operaciones y traduce la excepción de transición inválida a `TaskStateException`. `GlobalExceptionHandler` distingue errores de validación (`400`), recurso inexistente (`404`) y transición no permitida (`422`). Las restricciones de forma del JSON se declaran en los DTOs, como `TaskRequest`, y se disparan en el límite HTTP con `@Valid`.

## Seguridad con JWT

`SecurityConfig` define una cadena sin sesión (`STATELESS`): registro e inicio de sesión bajo `/auth/**`, documentación, UI estática y `/info` son públicos; el resto de rutas, incluido `POST /projects/{projectId}/tasks`, requiere autenticación.

El usuario inicia sesión mediante `AuthController.login` y `AuthService.login`. `AuthenticationManager` valida las credenciales usando `JpaUserDetailsService`, que carga el usuario y sus roles desde `UserRepository`; `PasswordEncoder` verifica la contraseña almacenada con BCrypt. Si las credenciales son válidas, `JwtService.generateToken` firma un token con username y expiración.

En cada solicitud protegida, `JwtAuthenticationFilter` lee `Authorization: Bearer ...`, y `JwtService` verifica firma y expiración. El filtro vuelve a cargar el usuario y sus authorities desde la base de datos y coloca la autenticación en el `SecurityContext`; la autorización posterior usa esa identidad y roles. Un token ausente en una ruta protegida produce `401`; uno inválido o expirado también produce `401`. La regla de propietario o rol `ADMIN` para borrar un proyecto se aplica aparte mediante `@PreAuthorize` y `ProjectSecurity`.

## Organización de los tests

Los tests de la API están en `taskflow-api/src/test/java/com/taskflow/` y se agrupan por nivel:

- `unit`: pruebas aisladas de dominio y servicios, por ejemplo `TaskServiceTest` en `taskflow-api/src/test/java/com/taskflow/unit/TaskServiceTest.java` y `TaskValidationTest` en `taskflow-api/src/test/java/com/taskflow/unit/TaskValidationTest.java`. Usan JUnit y Mockito sin iniciar el contexto Spring.
- `slice`: pruebas enfocadas en una capa. `TaskControllerTest`, en `taskflow-api/src/test/java/com/taskflow/slice/TaskControllerTest.java`, usa `@WebMvcTest` y colaboradores simulados; `TaskRepositoryTest`, en `taskflow-api/src/test/java/com/taskflow/slice/TaskRepositoryTest.java`, usa `@DataJpaTest` para probar persistencia con una base embebida.
- `integration`: pruebas de integración con `@SpringBootTest`, como `FlujoCompletoE2ETest` en `taskflow-api/src/test/java/com/taskflow/integration/FlujoCompletoE2ETest.java`, que recorre autenticación, seguridad, controladores, servicios y persistencia. El perfil `test` configura H2 en memoria en `taskflow-api/src/main/resources/application-test.yml`.

Desde `taskflow-api/`, `mvn test` ejecuta la suite habitual. Para una clase concreta se puede usar `mvn -Dtest=TaskServiceTest test`. `TaskRepositoryPostgresIT`, en `taskflow-api/src/test/java/com/taskflow/integration/TaskRepositoryPostgresIT.java`, es una prueba adicional con Testcontainers y PostgreSQL real; se habilita con `mvn test -Ddocker.tests=true` y requiere Docker.
