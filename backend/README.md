# Backend: Spring Boot + PostgreSQL + JWT + Spring AI

Spring Boot 4.1 · Java 21 · JPA · PostgreSQL (local o Supabase) · Spring Security + JWT · Spring AI 2.1 · Lombok

La guía completa del proyecto (estructura, base de datos, roles, IA y recetas) está en el [README de la raíz](../README.md).

## Arrancar

1. Ten PostgreSQL corriendo en `localhost:5432` (instalado en el PC, o con `docker compose up -d` desde la raíz).
   Usuario y contraseña por defecto: `postgres` / `postgres`. Si los tuyos son otros, copia `.env.example` como `.env`
   y cámbialos ahí. El esquema `app` y las tablas se crean solos.
2. Ejecuta:
   ```bash
   ./mvnw spring-boot:run            # Windows: mvnw.cmd spring-boot:run
   ```
3. Comprueba: http://localhost:8080/api/health

Otras bases de datos (se eligen con un perfil):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=supabase   # Supabase: necesita SUPABASE_DB_URL y SUPABASE_DB_PASSWORD
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2         # H2 en memoria, sin instalar nada
```

Al arrancar se crea el administrador inicial: `admin@hackaton.com` / `admin123`.

## Formato de respuesta (todas las rutas)

```json
{ "success": true, "message": "...", "data": { ... }, "timestamp": "..." }
{ "success": false, "message": "Error de validación", "data": { "name": "El nombre es obligatorio" }, "timestamp": "..." }
```

## Endpoints

Todas las rutas exigen `Authorization: Bearer <token>`, salvo las marcadas como públicas.
Las de requerimientos, avances, riesgos y reportes trabajan solo sobre los proyectos que la persona puede ver;
pedir algo de otro proyecto devuelve 403.

| Método | Ruta | Descripción |
| ------ | ---- | ----------- |
| GET    | `/api/health` | Estado del backend (pública) |
| POST   | `/api/auth/register` | `{name, email, password}` → token + usuario con rol USER (pública) |
| POST   | `/api/auth/login` | `{email, password}` → token + usuario (pública) |
| GET    | `/api/auth/me` | Usuario del token |
| PUT    | `/api/auth/me` | Editar mi nombre y mi número de WhatsApp `{name, phone}` |
| PUT    | `/api/auth/me/password` | Cambiar mi contraseña `{currentPassword, newPassword}` |
| GET    | `/api/users?search=&role=&page=0&size=10` | Lista paginada de usuarios; `search` busca en nombre, email y número (ADMIN) |
| POST   | `/api/users` | Crear usuario `{name, email, password, role, phone?}` (ADMIN) |
| PUT    | `/api/users/{id}` | Editar `{name, email, role, active, phone}`; `phone` vacío quita el número (ADMIN) |
| PUT    | `/api/users/{id}/password` | Restablecer contraseña `{password}` (ADMIN) |
| DELETE | `/api/users/{id}` | Eliminar usuario (ADMIN) |
| GET    | `/api/projects` | Los proyectos que la persona puede ver (la gerencia, todos), con sus miembros |
| GET    | `/api/projects/{id}` | Un proyecto |
| POST   | `/api/projects` | Crear `{name, client?, description?, memberIds?}` (ADMIN) |
| PUT    | `/api/projects/{id}` | Editar `{name, client?, description?, memberIds?, archived?}` (ADMIN) |
| GET    | `/api/requirements?projectId=&search=&status=&priority=&awaitingApproval=&from=&to=&page=0&size=10` | Lista paginada de requerimientos de los proyectos visibles. `awaitingApproval=true` deja solo los cerrados que esperan la conformidad del cliente. `from` y `to` son fechas (`2026-12-14`); `search` busca en título, descripción y código (`REQ-012`) |
| GET    | `/api/dashboard` | Indicadores del tablero de inicio, calculados con lo que la persona puede ver: totales por estado, avance promedio, riesgos, tiempos de cierre y de conformidad, actividad por día, trabajo del equipo y lo que necesita atención |
| GET    | `/api/requirements/overview?projectId=` | Cifras de un proyecto, o de todos los visibles sumados: totales por estado, avance promedio y riesgos abiertos |
| GET    | `/api/requirements/overview/projects` | Las mismas cifras, una fila por proyecto visible |
| GET    | `/api/requirements/{id}` | Un requerimiento con sus avances, evidencias, riesgos y cierre. Un cliente (USER) solo ve los que registró; en la lista, el seguimiento, el resumen y el Excel pasa lo mismo |
| POST   | `/api/requirements` | Registrar `{projectId, title, description, priority}`; `priority` es `HIGH`, `MEDIUM` o `LOW` |
| DELETE | `/api/requirements/{id}` | Eliminar con sus avances, evidencias y riesgos (ADMIN) |
| PUT    | `/api/requirements/{id}` | Editar (el equipo o quien lo registró; no si está cerrado) |
| POST   | `/api/requirements/{id}/attachments` | Adjuntar al pedido imágenes o videos de cómo está hoy. Formulario multipart: `files`. Quien lo registró o el equipo, mientras siga abierto |
| POST   | `/api/requirements/{id}/progress` | Registrar un avance. Formulario multipart: `description`, `percent` (0 a 100), `files` (imágenes o videos) y `links` (direcciones http o https de evidencias que ya están en internet) (ADMIN y SUPERVISOR) |
| POST   | `/api/requirements/{id}/risks` | Registrar un riesgo `{description, level, mitigation?}` (ADMIN y SUPERVISOR) |
| PUT    | `/api/risks/{id}/mitigate` | Marcar un riesgo como mitigado `{mitigation?}` (ADMIN y SUPERVISOR) |
| DELETE | `/api/progress/{id}` | Eliminar un avance con sus evidencias; el requerimiento vuelve al porcentaje del avance anterior. No si está cerrado (ADMIN) |
| DELETE | `/api/risks/{id}` | Eliminar un riesgo. No si el requerimiento está cerrado (ADMIN) |
| POST   | `/api/requirements/{id}/close` | Cerrar `{note?}`; queda esperando la conformidad del cliente (ADMIN y SUPERVISOR) |
| POST   | `/api/requirements/{id}/approve` | Dar la conformidad a un requerimiento cerrado `{comment?}`. Una sola vez (USER y ADMIN) |
| POST   | `/api/requirements/{id}/return` | Devolverlo al equipo `{reason}`; vuelve a estar en progreso (USER y ADMIN) |
| GET    | `/api/progress?projectId=&from=&to=&page=0&size=20` | Avances de los proyectos visibles entre dos fechas |
| GET    | `/api/requirements/export?projectId=&search=&status=&priority=&from=&to=` | Excel (.xlsx) con los mismos filtros que la lista |
| GET    | `/api/reports?projectId=&page=0&size=10` | Reportes de avance de los proyectos visibles, del más reciente al más antiguo (ADMIN y SUPERVISOR) |
| GET    | `/api/reports/{id}` | Un reporte: resumen, cifras, avance por requerimiento, cierres, requerimientos nuevos y riesgos abiertos (ADMIN y SUPERVISOR) |
| GET    | `/api/reports/preview?projectId=&from=&to=` | Qué cubriría un reporte de ese proyecto generado ahora; sin fechas, desde su último reporte (ADMIN y SUPERVISOR) |
| POST   | `/api/reports` | Generar `{projectId, name?, from?, to?}`; sin fechas cubre desde el último reporte del proyecto. La IA redacta el resumen (ADMIN y SUPERVISOR) |
| POST   | `/api/reports/{id}/summary` | Volver a redactar el resumen con la IA (ADMIN y SUPERVISOR) |
| DELETE | `/api/reports/{id}` | Eliminar un reporte (ADMIN y SUPERVISOR) |
| GET    | `/api/files/{id}` | Imagen o video de una evidencia (pública: la protege su identificador aleatorio) |
| GET    | `/api/items?name=&status=` | Lista con filtros opcionales |
| GET    | `/api/items/page?page=0&size=10&sort=name,asc` | Lista paginada |
| GET    | `/api/items/{id}` | Obtener uno |
| POST   | `/api/items` | Crear `{name, description, status}` |
| PUT    | `/api/items/{id}` | Actualizar |
| DELETE | `/api/items/{id}` | Eliminar (ADMIN y SUPERVISOR) |
| GET    | `/api/ai/status` | ¿Está configurada la IA? |
| POST   | `/api/ai/chat` | `{message, conversationId?}` → respuesta completa |
| POST   | `/api/ai/chat/stream` | Igual, pero la respuesta llega por partes (Server-Sent Events) |
| DELETE | `/api/ai/chat/{conversationId}` | Olvidar una conversación |
| POST   | `/api/ai/extract/item` | Archivo `file` (imagen o PDF) → borrador de item |

## Variables de entorno

Se pueden definir en el sistema o en un archivo `.env` dentro de esta carpeta (copia `.env.example`). El `.env` no se sube a GitHub.

| Variable | Para qué | Por defecto |
| -------- | -------- | ----------- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a PostgreSQL local | `jdbc:postgresql://localhost:5432/postgres`, `postgres`, `postgres` |
| `DB_SCHEMA` | Esquema donde se crean las tablas | `app` |
| `SUPABASE_DB_URL`, `SUPABASE_DB_PASSWORD` | Conexión a Supabase (perfil `supabase`): la cadena JDBC del panel y la contraseña | sin valor |
| `DB_POOL_SIZE` | Conexiones con Supabase, todas abiertas desde el arranque y mantenidas vivas | `5` |
| `DB_DDL_AUTO` | Con Supabase: `none` arranca más rápido cuando las tablas ya existen (no las compara con las entidades) | `update` |
| `CORS_ORIGINS` | Direcciones desde las que puede llamar el frontend. Al desplegar, la dirección real del frontend | `http://localhost:*,http://127.0.0.1:*` (cualquier puerto de este equipo) |
| `DEFAULT_PROJECT`, `DEFAULT_PROJECT_CLIENT` | Proyecto por defecto: se crea al arrancar si no hay ninguno | `BOSS`, `IBR` |
| `PROJECTS_AUTO_JOIN` | `true` = cada cuenta nueva entra sola en el proyecto por defecto. Con varios proyectos, `false` | `true` |
| `APP_TIMEZONE` | Zona horaria del negocio: dónde empieza y termina un día en los filtros por fecha y en el Excel | `America/Lima` |
| `EVIDENCE_MAX_FILE_MB` | Tamaño máximo de cada imagen o video de evidencia, en MB | `25` |
| `SECURITY_ENABLED` | `false` abre la API sin token (solo pruebas) | `true` |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) | valor de ejemplo |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Administrador inicial | `admin@hackaton.com`, `admin123` |
| `ADMIN_PHONE` | Número de WhatsApp del administrador inicial, con código de país | sin número |
| `ANTHROPIC_API_KEY` | Clave de Claude para el asistente | sin configurar |
| `AI_PROVIDER` | `anthropic` u `ollama` | `anthropic` |
| `AI_MODEL` | Modelo de Claude | `claude-sonnet-5-5` |
