# Backend: Spring Boot + MySQL + JWT + Spring AI

Spring Boot 4.1 · Java 25 · JPA · MySQL (o H2) · Spring Security + JWT · Spring AI 2.1 · Lombok

La guía completa del proyecto (estructura, roles, IA y recetas) está en el [README de la raíz](../README.md).

## Arrancar

1. Ten MySQL corriendo en `localhost:3306` y ajusta usuario y clave en `src/main/resources/application.properties`
   (por defecto `root` / `root`). La base `hackaton_db` y las tablas se crean solas.
2. Ejecuta:
   ```bash
   ./mvnw spring-boot:run            # Windows: mvnw.cmd spring-boot:run
   ```
3. Comprueba: http://localhost:8080/api/health

Sin MySQL (base en memoria H2):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

Al arrancar se crea el administrador inicial: `admin@hackaton.com` / `admin123`.

## Formato de respuesta (todas las rutas)

```json
{ "success": true, "message": "...", "data": { ... }, "timestamp": "..." }
{ "success": false, "message": "Error de validación", "data": { "name": "El nombre es obligatorio" }, "timestamp": "..." }
```

## Endpoints

Todas las rutas exigen `Authorization: Bearer <token>`, salvo las marcadas como públicas.

| Método | Ruta | Descripción |
| ------ | ---- | ----------- |
| GET    | `/api/health` | Estado del backend (pública) |
| POST   | `/api/auth/register` | `{name, email, password}` → token + usuario con rol USER (pública) |
| POST   | `/api/auth/login` | `{email, password}` → token + usuario (pública) |
| GET    | `/api/auth/me` | Usuario del token |
| PUT    | `/api/auth/me` | Editar mi nombre `{name}` |
| PUT    | `/api/auth/me/password` | Cambiar mi contraseña `{currentPassword, newPassword}` |
| GET    | `/api/users?search=&role=&page=0&size=10` | Lista paginada de usuarios (ADMIN) |
| POST   | `/api/users` | Crear usuario `{name, email, password, role}` (ADMIN) |
| PUT    | `/api/users/{id}` | Editar `{name, email, role, active}` (ADMIN) |
| PUT    | `/api/users/{id}/password` | Restablecer contraseña `{password}` (ADMIN) |
| DELETE | `/api/users/{id}` | Eliminar usuario (ADMIN) |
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

| Variable | Para qué | Por defecto |
| -------- | -------- | ----------- |
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Conexión a MySQL | `localhost:3306/hackaton_db`, `root`, `root` |
| `CORS_ORIGINS` | Orígenes del frontend permitidos | `http://localhost:5173,http://localhost:3000` |
| `SECURITY_ENABLED` | `false` abre la API sin token (solo pruebas) | `true` |
| `JWT_SECRET` | Clave para firmar los tokens (mínimo 32 caracteres) | valor de ejemplo |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Administrador inicial | `admin@hackaton.com`, `admin123` |
| `ANTHROPIC_API_KEY` | Clave de Claude para el asistente | sin configurar |
| `AI_PROVIDER` | `anthropic` u `ollama` | `anthropic` |
| `AI_MODEL` | Modelo de Claude | `claude-sonnet-5-5` |
