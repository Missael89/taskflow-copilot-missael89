# Proyecto final · Semana 3 · GitHub Copilot

**Alumno:** `MISAEL LÓPEZ ORTIZ` · **Usuario de GitHub:** `Missael89`

## 1. Qué construí

| | Feature | Especificación |
|---|---|---|
| [ x ] | `GET /reports/progress` — avance por proyecto | [`specs/progress.md`](../specs/progress.md) |

## 2. El pull request

- **URL del PR (mergeado):** `https://github.com/Missael89/taskflow-copilot-missael89/pull/6`
- **Commit del merge en `main`:** `b93c839 (HEAD -> main, origin/main, origin/HEAD) Merge pull request #6 from Missael89/feature/progress`
- **Comentarios de Copilot code review:** `1`

## 3. Cómo lo hice

| Paso | Qué hice | Evidencia |
|---|---|---|
| Rama y spec | `git switch -c feature/progress` y copié la spec a `specs/` | `git log --oneline main..feature/progress` (antes del merge) |
| Implementación | `copilot -p "/crear-endpoint-taskflow …"` con `gpt-6-luna` | `semana3/sesion-implementacion.md` (tiene la línea `Skill "crear-endpoint-taskflow" loaded successfully`) |
| Revisión | agente `revisor` sobre `semana3/proyecto-final.diff` | `semana3/revision.md` (termina con `Veredicto:`) |
| Tests | `mvn test` en verde | `Tests run: 86, Failures: 0, Errors: 0, Skipped: 0` |
| Comprobación REST | `verificar.ps1` con `casos-progress.ps1` | sección 5 de este documento |
| Code review | Copilot en el PR | la pestaña *Files changed* del PR |

## 4. Qué hizo el agente y qué corregí yo

| # | Qué hizo mal el agente (archivo) | Quién lo detectó | Cómo quedó corregido |
|---|---|---|---|
| 1 | `Creo archivos fuera de directorios por tener "\" al estar en un SO Mac` | `yo` | `cambio a mano, y commit` |

**Lo que el agente hizo bien a la primera** (una o dos líneas): `Construir correctamente los controladores para endpoints`

## 5. Comprobaciones REST

```text
Repositorio: /Users/misaellopezortiz/taskflow-copilot-missael89
URL de la app: http://127.0.0.1:8080
Empaquetando con Maven (mvn -q package -DskipTests), tarda unos segundos...
App arrancando (PID 84529). Esperando a que /info responda...
App lista en 4 s.
[OK]    GET /tasks/overdue devuelve solo la tarea 7
[OK]    GET /tasks/unassigned devuelve las tareas 4 y 6
[OK]    GET /projects/1/summary
[OK]    GET /projects/2/summary
[OK]    GET /projects/3/summary
[OK]    GET /projects/99/summary responde 404
[OK]    GET /projects/1/summary sin token responde 401
[OK]    GET /reports/progress devuelve los 3 proyectos con la semilla
[OK]    El proyecto 1 se llama «Plataforma TaskFlow»
[OK]    Tras pasar la tarea 1 a DONE, el proyecto 1 queda en 2/5 = 40
[OK]    GET /reports/progress sin token responde 401
App detenida (PID 84529).
[OK]    App apagada: el puerto 8080 ya no responde
RESULTADO: 12/12 OK
```

## 6. Créditos de la semana

| Qué | AI credits |
|---|---|
| Usados en diciembre según github.com (incluye semanas anteriores si usaste Copilot antes) | `303` |
| Implementación con la skill (`AI Credits` del PF-2) | `19.71` |
| Revisión del `revisor` (`AI Credits` del PF-3) | `6.29` |
| Correcciones del PF-4 y del PF-6, si hubo (`AI Credits`) | `0` |
