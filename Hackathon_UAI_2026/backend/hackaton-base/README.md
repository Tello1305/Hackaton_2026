# hackaton-base: Backend Spring Boot + MySQL + JWT

Spring Boot 4.1 · Java 25 · JPA · MySQL (o H2) · Spring Security + JWT · Lombok

## Arrancar

1. Ten MySQL corriendo en `localhost:3306`.
2. Ajusta el usuario y la clave en `src/main/resources/application.properties` (por defecto `root` / `root`).
   La base `hackaton_db` y las tablas se crean solas.
3. Ejecuta:
   ```bash
   ./mvnw spring-boot:run            # Windows: mvnw.cmd spring-boot:run
   ```
4. Comprueba: http://localhost:8080/api/health

Sin MySQL (base en memoria H2):

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

## Formato de respuesta (todas las rutas)

```json
{ "success": true, "message": "...", "data": { ... }, "timestamp": "..." }
{ "success": false, "message": "Error de validación", "data": { "name": "El nombre es obligatorio" } }
```

## Endpoints

| Método | Ruta                                           | Descripción                                           |
| ------ | ---------------------------------------------- | ----------------------------------------------------- |
| GET    | `/api/health`                                  | Estado del backend (público)                          |
| POST   | `/api/auth/register`                           | `{name, email, password}` → token + usuario (público) |
| POST   | `/api/auth/login`                              | `{email, password}` → token + usuario (público)       |
| GET    | `/api/auth/me`                                 | Usuario del token                                     |
| GET    | `/api/items?name=&status=`                     | Lista con filtros opcionales                          |
| GET    | `/api/items/page?page=0&size=10&sort=name,asc` | Lista paginada                                        |
| GET    | `/api/items/{id}`                              | Obtener uno                                           |
| POST   | `/api/items`                                   | Crear `{name, description, status}`                   |
| PUT    | `/api/items/{id}`                              | Actualizar                                            |
| DELETE | `/api/items/{id}`                              | Eliminar                                              |

## Seguridad

- `app.security.enabled=false` (por defecto): API abierta para desarrollar rápido.
- `app.security.enabled=true`: todo exige `Authorization: Bearer <token>` salvo health, login y register.
- Para restringir por rol, pon `@PreAuthorize("hasRole('ADMIN')")` en un método del controller.

## CORS

Se configura **solo** en `config/CorsConfig.java`. Los orígenes van en `app.cors.allowed-origins`
(por defecto `http://localhost:5173` y `http://localhost:3000`; acepta patrones como `http://localhost:*`).

## Estructura

```
config/      CorsConfig, SecurityConfig, WebConfig
controller/  AuthController, HealthController, ItemController
dto/         ApiResponse, ItemRequest, ItemResponse, auth/*
entity/      BaseEntity (id, createdAt, updatedAt), Item, User, Role
exception/   GlobalExceptionHandler, ResourceNotFoundException, BadRequestException
repository/  ItemRepository, UserRepository
security/    JwtService, JwtAuthenticationFilter, CustomUserDetailsService
service/     BaseCrudService (plantilla CRUD), ItemService, AuthService
```

## Nueva entidad (ej. `Producto`) en 5 archivos

1. `entity/Producto.java`: `extends BaseEntity`, con `@Entity` y `@Table(name = "productos")`.
2. `dto/ProductoRequest.java` + `dto/ProductoResponse.java` (records, como los de Item).
3. `repository/ProductoRepository.java`: `extends JpaRepository<Producto, Long>`.
4. `service/ProductoService.java`: `extends BaseCrudService<Producto, Long, ProductoRequest, ProductoResponse>`
   e implementa `toEntity`, `applyUpdate` y `toResponse`. El CRUD ya viene hecho.
5. `controller/ProductoController.java`: copia ItemController y cambia la ruta a `/api/productos`.
