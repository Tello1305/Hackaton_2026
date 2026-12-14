# Base para la hackathon: Spring Boot + React

Sistema base listo para construir encima: inicio de sesión con roles, administración de usuarios,
panel con gráficos, un CRUD de ejemplo y un asistente de IA que consulta y modifica los datos.

| Parte | Tecnología | Carpeta |
|---|---|---|
| Backend | Java 25, Spring Boot 4.1, Spring Security + JWT, JPA, Spring AI 2.1 | `backend/` |
| Frontend | React 19, TypeScript, Tailwind CSS 4, Vite | `frontend/` |
| Base de datos | MySQL (o H2 en memoria, sin instalar nada) | — |

## Arrancar

**1. Backend** (puerto 8080)

```bash
cd backend
./mvnw spring-boot:run
```

Sin MySQL instalado, usa la base en memoria:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```

En Windows el comando es `mvnw.cmd` en lugar de `./mvnw`. Si tu JDK es el 21, cambia `<java.version>` a `21` en `backend/pom.xml`.

**2. Frontend** (puerto 5173)

```bash
cd frontend
npm install
npm run dev
```

**3. Entrar** en http://localhost:5173 con el administrador inicial:
`admin@hackaton.com` / `admin123` (se crea solo la primera vez; se cambia en `application.properties`, sección "Administrador inicial").

## Roles

| Rol | Puede |
|---|---|
| `ADMIN` | Todo, incluida la pantalla de Usuarios (crear, cambiar rol, desactivar, restablecer contraseña, eliminar) |
| `SUPERVISOR` | Usar el sistema y eliminar items; no administra usuarios |
| `USER` | Usar el sistema; no elimina items. Es el rol de quien se registra por su cuenta |

- En el **backend** un permiso se pone con `@PreAuthorize("hasRole('ADMIN')")` sobre el controller o el método.
- En el **frontend** una ruta se protege con `<ProtectedRoute roles={['ADMIN']} />` y un botón se oculta con `<Can roles={[...]}>`.
- Para agregar un rol: `backend/.../modules/users/domain/Role.java` y `frontend/src/features/auth/types.ts`.

## Inteligencia artificial

El asistente necesita una clave de Anthropic (Claude). Se define como variable de entorno antes de arrancar el backend:

```bash
export ANTHROPIC_API_KEY=tu-clave        # Windows PowerShell: $env:ANTHROPIC_API_KEY="tu-clave"
```

Sin clave, todo lo demás funciona y la pantalla del asistente avisa de que falta configurarlo.

Plan B sin internet: instala [Ollama](https://ollama.com), ejecuta `ollama pull llama3.2` y arranca el backend con `AI_PROVIDER=ollama`.

Qué hace hoy la IA y dónde está:

| Capacidad | Archivo |
|---|---|
| Personalidad e instrucciones del asistente | `backend/src/main/resources/prompts/asistente.txt` |
| Chat con memoria y respuesta en streaming | `modules/ai/application/AssistantService.java` |
| Acciones que la IA puede ejecutar sobre los datos | `modules/ai/application/tools/ItemTools.java` |
| Leer una foto o PDF y devolver datos ordenados | `modules/ai/application/ExtractionService.java` |

## Cómo está organizado

Las dos partes siguen la misma idea: **una carpeta por módulo del sistema** y, dentro, las mismas capas siempre.

### Backend: `backend/src/main/java/com/uai/hackaton_base/`

```
shared/                 lo común a todo el sistema
  api/                  formato único de respuesta (ApiResponse)
  application/          plantilla de CRUD reutilizable (BaseCrudService)
  config/               CORS y paginación
  domain/               base de todas las entidades (id y fechas)
  exception/            traduce cualquier error a una respuesta clara
  security/             JWT y reglas de acceso
modules/                un módulo por tema
  auth/                 registro, inicio de sesión, mi perfil
  users/                administración de usuarios y roles
  items/                CRUD DE EJEMPLO (plantilla para copiar)
  ai/                   asistente, herramientas y lectura de archivos
  health/               comprobación de que el backend está vivo
```

Cada módulo tiene hasta cuatro capas, y cada capa solo conoce a las de abajo:

| Capa | Qué contiene | Pregunta que responde |
|---|---|---|
| `web/` | Controllers | ¿Cómo se llama desde fuera? |
| `application/` | Services y DTOs | ¿Qué hace el sistema? |
| `infrastructure/` | Repositorios | ¿Dónde se guardan los datos? |
| `domain/` | Entidades y enums | ¿Qué es cada cosa? |

### Frontend: `frontend/src/`

```
app/                    arranque: rutas (router.tsx) y servicios globales (providers.tsx)
config/                 nombre del sistema (app.ts) y menú lateral (navigation.ts)
features/               un módulo por tema, igual que en el backend
  auth/                 sesión, login, registro, perfil, protección por rol
  users/                pantalla de usuarios
  items/                CRUD DE EJEMPLO (plantilla para copiar)
  dashboard/            panel con indicadores y gráficos (datos de ejemplo)
  assistant/            chat con la IA
  showcase/             catálogo de componentes
components/
  ui/                   piezas básicas: botón, campo, modal, pestañas, avisos...
  data/                 tabla, tarjeta de indicador, buscador, estados vacíos y de error
  charts/               gráficos: evolución, barras, dona, medidor, sparkline...
  layout/               menú lateral, marco de las pantallas, encabezado
lib/                    cliente de la API, formatos de fecha y número
styles/index.css        colores, tipografías y radios de todo el sistema
```

Dentro de cada módulo de `features/`: `types.ts` (datos), `api.ts` (llamadas al backend), `hooks.ts` (consultas con caché), `components/` y `pages/`.

La pantalla **Componentes** del menú muestra todas las piezas funcionando, con la ruta del archivo de cada una.

## Recetas para el día de la hackathon

### Agregar una entidad nueva (por ejemplo, `Equipo`)

**Backend:** copia la carpeta `modules/items` como `modules/equipos` y renombra:

1. `domain/Equipo.java`: los campos de la entidad (`extends BaseEntity`).
2. `infrastructure/EquipoRepository.java`.
3. `application/dto/EquipoRequest.java` y `EquipoResponse.java`.
4. `application/EquipoService.java` (`extends BaseCrudService`: solo 3 métodos de mapeo).
5. `web/EquipoController.java` con la ruta `/api/equipos`.

Al reiniciar, la tabla se crea sola.

**Frontend:** copia la carpeta `features/items` como `features/equipos`, ajusta `types.ts` y `api.ts`, y después:

1. Añade la ruta en `app/router.tsx`.
2. Añade la opción al menú en `config/navigation.ts`.

### Darle una capacidad nueva al asistente

Crea `modules/ai/application/tools/EquipoTools.java` copiando `ItemTools.java`: cada método con `@Tool` es una acción
que la IA decide cuándo usar. Después agrégala en el constructor de `AssistantService`, en `.defaultTools(...)`.

### Conectar el panel a datos reales

El panel usa datos inventados de `features/dashboard/data/demo-data.ts`. Sustituye cada bloque por una consulta
al backend (mira `features/items/hooks.ts` como ejemplo) y quita la etiqueta "Datos de ejemplo".

### Cambiar el nombre y los colores

- Nombre y lema: `frontend/src/config/app.ts`.
- Colores y tipografías: `frontend/src/styles/index.css` (bloque `@theme`).

## Comprobar que todo funciona

```bash
cd backend && ./mvnw test        # pruebas de sesión, permisos por rol y asistente
cd frontend && npm run build     # comprueba tipos y genera la versión final
```

## Antes de la demo

- Cambia `app.jwt.secret` y la contraseña del administrador inicial (`application.properties` o variables de entorno `JWT_SECRET`, `ADMIN_PASSWORD`).
- Define `ANTHROPIC_API_KEY` y prueba el asistente con internet del lugar; ten Ollama listo como plan B.
- Quita "Componentes" del menú (`config/navigation.ts`) si no quieres mostrarlo.
