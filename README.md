# Base para la hackathon: Spring Boot + React

Sistema base listo para construir encima: inicio de sesión con roles, administración de usuarios,
panel con gráficos, un CRUD de ejemplo y un asistente de IA que consulta y modifica los datos.

| Parte | Tecnología | Carpeta |
|---|---|---|
| Backend | Java 25, Spring Boot 4.1, Spring Security + JWT, JPA, Spring AI 2.1 | `backend/` |
| Frontend | React 19, TypeScript, Tailwind CSS 4, Vite | `frontend/` |
| Base de datos | PostgreSQL en local, Supabase al desplegar (o H2 en memoria, sin instalar nada) | — |

## Arrancar

**1. Base de datos**: PostgreSQL en tu PC. Elige una de las dos formas:

- **Instalado en el PC** (con pgAdmin): no hay que crear nada. Solo indica tu contraseña: copia `backend/.env.example`
  como `backend/.env` y cambia `DB_PASSWORD` por la que pusiste al instalar PostgreSQL.
- **Con Docker**, sin instalar PostgreSQL (usuario y contraseña `postgres`, que es lo que el backend usa por defecto):

  ```bash
  docker compose up -d
  ```

**2. Backend** (puerto 8080)

```bash
cd backend
./mvnw spring-boot:run
```

Al arrancar crea solo el esquema `app` y sus tablas. En Windows el comando es `mvnw.cmd` en lugar de `./mvnw`.
Si tu JDK es el 21, cambia `<java.version>` a `21` en `backend/pom.xml`.

**3. Frontend** (puerto 5173)

```bash
cd frontend
npm install
npm run dev
```

**4. Entrar** en http://localhost:5173 con el administrador inicial:
`admin@hackaton.com` / `admin123` (se crea solo la primera vez; se cambia en `application.properties`, sección "Administrador inicial").

## Base de datos

El backend puede usar tres bases de datos. Se elige al arrancar, sin tocar código:

| Dónde | Para qué | Cómo se arranca el backend |
|---|---|---|
| **PostgreSQL local** | Trabajar día a día | `./mvnw spring-boot:run` |
| **Supabase** | Desplegar, o compartir los mismos datos entre el equipo | `./mvnw spring-boot:run -Dspring-boot.run.profiles=supabase` |
| **H2 en memoria** | Probar sin instalar nada; los datos se borran al apagar | `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` |

Las tablas se guardan en un esquema llamado `app` (no en `public`), igual en local que en Supabase.
En pgAdmin están en: Bases de datos > postgres > Esquemas > app > Tablas.

### Pasar a Supabase

Supabase aloja **la base de datos**. El backend Java y el frontend se publican en otro servicio
(por ejemplo Railway o Render para el backend, y Vercel o Netlify para el frontend).

1. Crea un proyecto en [supabase.com](https://supabase.com) y guarda la contraseña de la base de datos que te pide.
2. En el panel, pulsa **Connect**, elige **Session pooler** y la pestaña **JDBC**.
3. Copia `backend/.env.example` como `backend/.env` y rellena dos datos: la cadena del panel pegada tal cual
   (deja `[YOUR-DATABASE-PASSWORD]` como está) y, en la otra línea, la contraseña.

   ```
   SUPABASE_DB_URL=jdbc:postgresql://aws-0-REGION.pooler.supabase.com:5432/postgres?user=postgres.REFERENCIA&password=[YOUR-DATABASE-PASSWORD]
   SUPABASE_DB_PASSWORD=tu-contraseña
   ```

4. Arranca con el perfil `supabase`. El backend crea el esquema `app`, las tablas y el administrador inicial.

Si algún dato falta o está mal copiado, el backend no arranca y dice cuál corregir.

Al desplegar el backend, define esas mismas dos variables en el servicio donde lo publiques, junto con
`SPRING_PROFILES_ACTIVE=supabase`, `JWT_SECRET`, `ADMIN_PASSWORD`, `ANTHROPIC_API_KEY` y `CORS_ORIGINS`
(la dirección pública del frontend).

Detalles que evitan problemas:

- Usa **Session pooler** (puerto 5432). El "Transaction pooler" (puerto 6543) no funciona con este backend.
- El plan gratuito admite pocas conexiones: el backend usa 5 como máximo. Si todo el equipo se conecta
  a Supabase a la vez desde sus PC, pueden agotarse; para el día a día usen PostgreSQL local.
- Los datos de PostgreSQL local **no se copian** a Supabase: allí la base empieza vacía.
- Las tablas las crea el backend a partir de las entidades. Para la hackathon es suficiente; en un sistema
  real se sustituye por migraciones.

## Roles

| Rol | Puede |
|---|---|
| `ADMIN` | Todo, incluida la pantalla de Usuarios (crear, cambiar rol, desactivar, restablecer contraseña, eliminar) |
| `SUPERVISOR` | Usar el sistema y eliminar items; no administra usuarios |
| `USER` | Usar el sistema; no elimina items. Es el rol de quien se registra por su cuenta |

- En el **backend** un permiso se pone con `@PreAuthorize("hasRole('ADMIN')")` sobre el controller o el método.
- En el **frontend** una ruta se protege con `<ProtectedRoute roles={['ADMIN']} />` y un botón se oculta con `<Can roles={[...]}>`.
- Para agregar un rol: `backend/.../modules/users/domain/Role.java` y `frontend/src/features/auth/types.ts`.
  Si la tabla de usuarios ya existe, ejecuta además en la base de datos
  `alter table app.users drop constraint users_role_check;` porque PostgreSQL recuerda la lista de roles antigua.

## Número de WhatsApp de cada usuario

Cada usuario puede tener un número de WhatsApp (columna `phone` de la tabla `app.users`). Es opcional, no se
repite entre cuentas y se guarda siempre igual: `+`, código de país y número, sin espacios (`+51987654321`).

- **Dónde se escribe:** en la pantalla de Usuarios (al crear o editar) y en "Mi perfil". Se puede escribir con
  espacios o guiones; el sistema lo limpia. Sin código de país no se acepta.
- **Administrador inicial:** la línea `ADMIN_PHONE=+51987654321` en `backend/.env` le pone número cuando se crea
  por primera vez. Si el administrador ya existe, se cambia desde la pantalla de Usuarios.
- **Para el bot de WhatsApp:** el bot recibe el número de quien escribe y pregunta al sistema quién es.

  ```java
  // userService es UserService (modules/users/application)
  Optional<User> persona = userService.findByPhone(remitente);
  ```

  `remitente` se pasa tal como lo entrega WhatsApp: `51987654321`, `whatsapp:+51987654321` o `51987654321@c.us`.
  Si nadie tiene ese número, o su cuenta está desactivada, devuelve vacío y el bot no debe responder con datos.
  Con la persona en la mano, su rol (`persona.getRole()`) dice qué puede consultar.
- **En otra entidad** (por ejemplo, el teléfono de un cliente): anota el campo del DTO con `@Phone` y guarda
  `PhoneNumbers.normalize(valor)`. Están en `shared/validation`.

## Inteligencia artificial

El asistente necesita una clave de Anthropic (Claude). Se define como variable de entorno antes de arrancar el backend:

```bash
export ANTHROPIC_API_KEY=tu-clave        # Windows PowerShell: $env:ANTHROPIC_API_KEY="tu-clave"
```

También puedes escribirla en `backend/.env` (línea `ANTHROPIC_API_KEY=tu-clave`); ese archivo no se sube a GitHub.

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
  validation/           validaciones reutilizables (números de teléfono)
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

En las consultas escritas a mano (`@Query`) no pases parámetros vacíos (`null`): PostgreSQL las rechaza.
Mira `UserRepository.search` como ejemplo de filtros opcionales.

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

- Cambia la clave de los tokens y la contraseña del administrador inicial (`JWT_SECRET` y `ADMIN_PASSWORD` en `backend/.env` o en las variables del servidor).
- Define `ANTHROPIC_API_KEY` y prueba el asistente con internet del lugar; ten Ollama listo como plan B.
- Si el frontend se publica en internet, pon su dirección en `CORS_ORIGINS` (por ejemplo `https://mi-app.vercel.app`).
  En tu PC no hace falta: el backend acepta el frontend en cualquier puerto local.
- Quita "Componentes" del menú (`config/navigation.ts`) si no quieres mostrarlo.
