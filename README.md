# Trazabilidad de requerimientos: Spring Boot + React

Solución al reto "Trazabilidad de requerimientos en tiempo real para BOSS" (Waytech Perú, Hackathon UAI 2026).
El cliente registra sus requerimientos; el equipo registra cada avance con imágenes y videos, los riesgos y el cierre;
todos ven el porcentaje de avance al momento, filtran por fecha y exportan a Excel.
Todo se organiza por **proyectos**: cada persona ve solo los proyectos en los que participa.

Está construido sobre una base con inicio de sesión con roles, administración de usuarios y un asistente de IA.

| Parte | Tecnología | Carpeta |
|---|---|---|
| Backend | Java 21, Spring Boot 4.1, Spring Security + JWT, JPA, Spring AI 2.1 | `backend/` |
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
Necesita JDK 21 o posterior.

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

### Las tablas

| Tabla | Qué guarda |
|---|---|
| `users` | Las personas que entran al sistema, con su rol y su número de WhatsApp |
| `projects` | Los proyectos: el sistema que se construye para un cliente |
| `project_members` | Qué personas pueden ver cada proyecto |
| `requirements` | Los requerimientos de cada proyecto: prioridad, estado, porcentaje de avance y cierre |
| `progress_updates` | Los avances de cada requerimiento. Juntos son su historial |
| `evidences` | Las imágenes y videos: evidencias de un avance o adjuntos del pedido (nombre, tipo y tamaño). Si es un enlace, su dirección va en `external_url` |
| `evidence_contents` | El archivo de cada evidencia. Va aparte para no cargarlo al listar |
| `risks` | Los riesgos de cada requerimiento |
| `client_reviews` | Lo que responde el cliente cuando el equipo cierra un requerimiento: conformidad o devolución |
| `deploy_reports` | Los reportes de avance de cada proyecto, con su periodo y su resumen |
| `items` | Tabla de ejemplo de la plantilla; no forma parte del reto |

```
projects ──< requirements ──< progress_updates ──< evidences ──── evidence_contents
   │              │
   │              ├──< risks
   │              └──< client_reviews
   ├──< deploy_reports
   └──< project_members >── users
```

El backend crea y actualiza estas tablas solo, al arrancar. Además, la base completa está escrita en
[`backend/database/schema.sql`](backend/database/schema.sql): tablas, relaciones, restricciones, índices y una
descripción de cada tabla. Sirve para revisarla de un vistazo o para crearla a mano, por ejemplo pegándola en el
SQL Editor de Supabase. Se puede ejecutar las veces que haga falta: no borra datos.

Si cambias una entidad Java, actualiza también ese archivo.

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
- Las tablas las crea el backend a partir de las entidades, y coinciden con `backend/database/schema.sql`.
  Para la hackathon es suficiente; en un sistema real se sustituye por migraciones.

## Qué hace (lo que pide el reto)

| Pedido del reto | Dónde está |
|---|---|
| Registrar requerimientos y avances con texto, imágenes y videos | Pantalla **Requerimientos** > "Nuevo requerimiento" (el cliente puede adjuntar imágenes o videos de cómo está hoy); dentro de cada uno, el formulario "Registrar avance" (con archivos o con enlaces) |
| Ver el porcentaje de avance de cada requerimiento | En la lista (barra y número) y en grande dentro de cada requerimiento |
| Registrar riesgos y cierre | Dentro de cada requerimiento: tarjeta "Riesgos" y botón "Cerrar requerimiento". Después, el cliente da su conformidad o lo devuelve |
| Consultar y filtrar por fecha | Filtro "Desde / hasta" en **Requerimientos**, y pantalla **Seguimiento** (avances por fecha) |
| Exportar a Excel | Botón "Exportar a Excel": usa los mismos filtros que tengas aplicados en pantalla |

Reglas que el sistema hace cumplir:

- Cada avance pertenece a un requerimiento, y su porcentaje (de 0 a 100) pasa a ser el avance actual.
- Los avances y los riesgos no se editan: un riesgo resuelto queda como "mitigado". Solo la gerencia puede eliminar
  uno registrado por error (ver "Borrar" en [Roles](#roles)).
- La lista de requerimientos abre con un resumen: avance promedio, cuántos hay en cada estado, riesgos abiertos y los
  que llevan 7 días sin actividad.
- Un requerimiento cerrado ya no admite avances, riesgos ni cambios; conserva su cierre, su historial y sus riesgos.
- Al cerrarlo el equipo, queda **esperando la conformidad del cliente** (ver más abajo).
- Las pantallas se vuelven a consultar solas cada 15 segundos: el cliente ve un avance nuevo sin recargar.

### Inicio: un tablero para cada rol

Al entrar, cada persona ve un tablero con indicadores calculados con los datos reales (se actualiza solo). No ven
lo mismo, porque no deciden lo mismo:

| Rol | Qué ve |
|---|---|
| **Gerencia** | Arriba, lo que responde al problema: **cuánto tarda el cliente en ver un avance desde que se registra** (antes: de 1 a 4 días, por correo) y **qué parte de los avances lleva foto o video**; junto a cuántos esperan conformidad y los riesgos abiertos y altos. Después la lista "Necesita atención", el estado de los requerimientos (dona con el total al centro), la actividad por día (mapa de calor de cinco semanas, con botón para verla en barras) y la carga de trabajo del equipo. Abajo: avance promedio, avances de los últimos 7 días frente a los 7 anteriores, cuántos están parados, **cuánto se tarda del pedido al cierre y del cierre a la conformidad** y qué parte de las entregas devuelve el cliente |
| **Equipo técnico** | Lo que hay que hacer ahora: en progreso, pendientes, devueltos por el cliente y riesgos; la lista "Por atender" (primero lo devuelto y los riesgos altos) y, aparte, lo que ya solo espera al cliente |
| **Cliente** | Cómo va lo que pidió: sus requerimientos con su avance, los últimos avances con sus evidencias y, destacado, lo que espera su conformidad |

Cómo se mide "cuánto tarda el cliente en ver un avance": el sistema anota la primera vez que una cuenta de cliente
abre el requerimiento o el seguimiento después de registrarse el avance (columna `seen_by_client_at`). El promedio
solo cuenta los avances que el cliente ya vio; los que aún no ha abierto no entran.

El menú también cambia: el cliente solo tiene Inicio, Requerimientos y Asistente; el equipo añade Seguimiento y
Reportes; la gerencia, además, Usuarios.

Los cálculos están en un solo sitio (`DashboardService`) y respetan lo que puede ver cada persona.

### Conformidad del cliente

Cerrar un requerimiento no es el final: falta que el cliente diga si lo entregado cumple lo que pidió.

1. El equipo cierra el requerimiento. En la lista pasa a "Espera conformidad", y el resumen de arriba avisa de
   cuántos hay así (con un enlace para verlos).
2. El cliente lo abre y ve el aviso "Este requerimiento espera tu conformidad", con dos botones:
   - **Dar conformidad** (comentario opcional): queda "Conforme", con su nombre y la fecha. Es definitivo.
   - **Devolver al equipo** (motivo obligatorio): vuelve a "En progreso" y el equipo ve qué falta. Cuando lo
     corrija y lo cierre de nuevo, vuelve a esperar la conformidad.
3. Cada respuesta queda en la tarjeta "Conformidad del cliente" del requerimiento: quién, cuándo y qué dijo.

La conformidad la da el **cliente**. La gerencia puede registrarla en su nombre (por ejemplo, si llegó por
correo). El equipo técnico no: quien hizo el trabajo no lo aprueba. El Excel lleva tres columnas más
(conformidad, fecha y quién la dio) y el asistente también lo sabe responder.

El Excel trae cinco hojas: **Resumen** (portada con los filtros usados, la fecha en que se generó y las cifras
principales), **Requerimientos** (con barra de avance), **Avances** (con el enlace a cada evidencia), **Riesgos** y
**Actividad por día** (cuántos avances hubo cada día, más oscuro cuantos más cambios). Sale con los colores de BOSS,
encabezados fijos, filtros y listo para imprimir en horizontal con número de página.

Imágenes y videos, en los dos sentidos:

- **El "antes", del cliente.** Al registrar un requerimiento se pueden adjuntar imágenes o videos del problema.
  Aparecen en la tarjeta "Adjuntos del pedido", y quien lo registró o el equipo pueden añadir más mientras siga
  abierto. No cuentan como avance: el porcentaje no cambia.
- **El "después", del equipo.** Cada avance lleva sus evidencias: archivos subidos o **enlaces** a una imagen o
  video que ya está en internet (útil para pruebas rápidas). Un enlace no guarda ningún archivo en el sistema;
  si su dirección no es una imagen que el navegador pueda mostrar, queda como "Abrir el enlace".
  Solo se aceptan direcciones `http://` o `https://`.

Detalles que conviene saber:

- **Evidencias:** imágenes PNG, JPG, WEBP o GIF y videos MP4, WEBM o MOV; hasta 6 por avance y 25 MB cada una
  (`EVIDENCE_MAX_FILE_MB` en `backend/.env`). Se guardan en la base de datos, así todo el equipo ve las mismas.
  Cada archivo se abre con un enlace de identificador aleatorio que no pide sesión (por eso funciona desde el Excel).
- **Fechas:** un día empieza y termina en hora de Lima (`APP_TIMEZONE`). Con fechas, la lista muestra los
  requerimientos registrados o con algún avance en esos días.
- **Si agregas una prioridad, un estado o un nivel de riesgo nuevo** y las tablas ya existen, PostgreSQL recuerda
  la lista antigua. Borra la restricción correspondiente: `requirements_priority_check`, `requirements_status_check`,
  `risks_level_check` o `risks_status_check` (por ejemplo `alter table app.risks drop constraint risks_level_check;`).

## Reporte de despliegue en un clic

Es la respuesta al problema central del reto: el reporte que hoy tarda de 1 a 4 días en llegar.

- En **Reportes**, el equipo pulsa "Generar reporte". Por defecto cubre **desde el último reporte**, así ningún avance
  queda fuera ni se repite; también se pueden elegir las fechas. Antes de confirmar se ve qué periodo y cuánta actividad cubrirá.
- El sistema reúne los hechos del periodo desde la base de datos (avance de cada requerimiento con sus evidencias,
  cierres, requerimientos nuevos y riesgos abiertos) y **la IA redacta solo el resumen** para el cliente.
  Las cifras y el detalle nunca salen de la IA.
- Si la IA no está configurada o no responde en 60 segundos, el reporte se genera igual con un resumen automático,
  y después se puede pulsar "Redactar con IA".
- El reporte es para el equipo: resume todos los requerimientos del proyecto, y un cliente solo ve los suyos. Para
  enviárselo al cliente se copia como texto (correo, WhatsApp), se imprime o se guarda como PDF; también se puede
  bajar el Excel de esas fechas.
- Al imprimir o guardar como PDF no sale la pantalla: sale un **documento formal** en A4 con membrete de BOSS,
  número de reporte, datos del periodo, secciones numeradas (resumen, cifras, avance por requerimiento, cierres,
  nuevos y riesgos), miniaturas de las evidencias, espacio para firmas y número de página.
- Un reporte guardado no cambia aunque el proyecto siga: se arma con el historial, que nunca se modifica.

Las instrucciones de redacción de la IA están en `backend/src/main/resources/prompts/reporte.txt`.

## Proyectos

Un proyecto es el sistema que se construye para un cliente (por ejemplo, BOSS para IBR). Agrupa sus requerimientos
y sus reportes, y tiene **miembros**: las personas que pueden verlo.

- **Quién ve qué:** la gerencia ve todos los proyectos. El equipo técnico y los clientes ven solo los proyectos de los
  que son miembros: el equipo, todo lo que hay dentro; un cliente, solo los requerimientos que registró (ver [Roles](#roles)).
  Lo de otros proyectos no aparece en las listas, ni en el Excel, ni en el asistente, y abrirlo por su dirección
  devuelve "acceso denegado".
- **Quién los gestiona:** la gerencia los crea, los edita, elige sus miembros y los archiva, desde la pantalla Proyectos
  (oculta mientras el sistema se use con un solo proyecto; ver más abajo).
- **Un proyecto archivado** se sigue pudiendo consultar, pero ya no admite requerimientos nuevos.
- **Cada reporte es de un proyecto.** "Desde el último reporte" significa el último de ese proyecto.
- **Hoy el sistema es solo de BOSS (cliente IBR) y los proyectos no se ven en pantalla:** no hay pantalla Proyectos
  en el menú, ni filtro, ni columna, ni selector de proyecto en los formularios. El backend crea BOSS al arrancar,
  cada cuenta nueva entra sola como miembro, y todo lo que se registra va a BOSS.
- **Para pasar a varios proyectos no hay que tocar código:**
  1. En `frontend/.env` pon `VITE_MULTI_PROJECT=true` y reinicia el frontend: vuelve la pantalla Proyectos (pasa a
     ser el inicio, con el avance de cada proyecto), el filtro y el selector de proyecto.
  2. Crea los demás proyectos en esa pantalla y elige sus miembros.
  3. En `backend/.env` pon `PROJECTS_AUTO_JOIN=false` para que las cuentas nuevas ya no entren solas en BOSS.

La regla de acceso está en un solo sitio: `modules/projects/application/ProjectAccessService.java`.

## Roles

**Quién ve qué:** la gerencia y el equipo técnico ven **todos** los requerimientos. Un cliente ve **solo los que
registró él**, con sus avances, evidencias, riesgos y conformidad; lo de otros clientes no aparece en la lista, ni en
el seguimiento, ni en el Excel, ni en el asistente, ni en el bot de WhatsApp, y abrirlo por su dirección devuelve
"acceso denegado". La regla está en un solo sitio: `modules/requirements/application/RequirementAccess.java`.

Lo que registra la gerencia o el equipo técnico no lo ve ningún cliente.

| Rol | En pantalla | Puede |
|---|---|---|
| `ADMIN` | Gerencia | Todo, en todos los proyectos: crear proyectos y elegir sus miembros, registrar avances, riesgos y cierres, registrar la conformidad en nombre del cliente, **eliminar requerimientos** y administrar usuarios |
| `SUPERVISOR` | Equipo técnico | En sus proyectos: ver todo y registrar avances, riesgos, cierres y reportes. No crea proyectos ni administra usuarios |
| `USER` | Cliente | Registrar requerimientos y, **solo sobre los que registró**: editarlos, ver sus avances, riesgos y cierre, y **dar su conformidad o devolver** lo que el equipo cerró. No ve los reportes. Es el rol de quien se registra por su cuenta |

Una cuenta nueva entra sola en el proyecto BOSS. Con `PROJECTS_AUTO_JOIN=false`, no ve nada hasta que la gerencia
la añade a un proyecto.

**Borrar** es solo para la gerencia, siempre con confirmación, y está pensado para pruebas y para lo registrado por error:

| Qué | Dónde | Qué pasa |
|---|---|---|
| Un requerimiento | Dentro del requerimiento, botón "Eliminar" | Se va con sus avances, evidencias y riesgos. También si está cerrado |
| Un avance | Debajo de cada avance, "Eliminar avance" | Se va con sus evidencias; el requerimiento vuelve al porcentaje del avance anterior (o a 0 y "pendiente") |
| Un riesgo | En la tarjeta Riesgos, "Eliminar riesgo" | Deja de contar como abierto |
| Un reporte | Dentro del reporte (también el equipo técnico) | Los avances que cubría no se tocan |
| Un usuario | Pantalla Usuarios | No se puede si ya registró requerimientos, avances o riesgos: desactívalo |

En un requerimiento **cerrado** no se borran avances ni riesgos sueltos: su historial se conserva entero.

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

## Bot de WhatsApp (n8n)

El bot lee los datos directamente de la base, y a cada persona le cuenta **solo lo que puede ver en el sistema**:
un cliente, los requerimientos que registró; el equipo técnico y la gerencia, todos.

**El flujo completo de n8n (nodo por nodo) y el prompt del agente están en
[`docs/bot-whatsapp-n8n.md`](docs/bot-whatsapp-n8n.md).**

El bot solo puede llamar a estas funciones de la base, y en todas dice quién pregunta:

| Función | Para qué |
|---|---|
| `bot.identificar(numero)` | Saber de quién es un número de WhatsApp: devuelve `id`, `nombre` y `rol` si está registrado y la cuenta activa; si no, nada |
| `bot.lista(usuario)` | Sus requerimientos, una línea cada uno |
| `bot.estado(usuario, codigo)` | Estado, prioridad, avance y conformidad de un requerimiento |
| `bot.avances(usuario, codigo)` | Los últimos avances de un requerimiento |
| `bot.riesgos(usuario, codigo)` | Sus riesgos abiertos |
| `bot.fotos(usuario, codigo)` | Las fotos y videos que se pueden enviar, con su `evidencia_id` |
| `bot.contexto(usuario)` | El resumen completo, en un texto listo para la IA |
| `bot.archivo(usuario, evidencia)` | Una foto o un video en base64, solo si es de un requerimiento suyo (hasta 16 MB) |
| `bot.hoja(usuario, codigo)` | Las filas para la hoja de cálculo, ya ordenadas |

`codigo` es el de un requerimiento (`REQ-003`, `req 3` o `3`) o `TODOS`.

Cada consulta suelta es una herramienta del agente, para que responda justo lo que le preguntan. Son consultas
fijas: la IA solo elige cuál usar y escribe el código; quién pregunta lo pone el flujo. Así no puede contar nada de
requerimientos ajenos aunque se lo pidan.

**Crearlo:** ejecuta una vez [`backend/database/bot.sql`](backend/database/bot.sql) (por ejemplo en el SQL Editor de
Supabase), cuando las tablas ya existan. El backend no lo crea.

**Activar el usuario de lectura:** nace sin contraseña y sin poder conectarse. Actívalo en el SQL Editor de Supabase:

```sql
alter role n8n_lector with login password 'UNA-CONTRASEÑA-LARGA-Y-NUEVA';
```

**Credencial en n8n** (nodo **Postgres**; el nodo "Supabase" no sirve, porque usa la API pública):

| Campo | Valor |
|---|---|
| Host y puerto | Los del **Session pooler** del panel de Supabase (botón Connect), puerto `5432` |
| Database | `postgres` |
| User | `n8n_lector.REFERENCIA-DEL-PROYECTO` (igual que `postgres.REFERENCIA`, cambiando el nombre) |
| Password | La que pusiste al activarlo |
| SSL | Activado (`require`) |

Para probarlo a mano en el SQL Editor (7 es el `id` que devuelve la primera consulta):

```sql
select id, nombre, rol from bot.identificar('51987654321');
select * from bot.lista(7);
select * from bot.estado(7, 'REQ-003');
select * from bot.hoja(7, 'TODOS');
```

A tener en cuenta:

- `n8n_lector` no lee tablas ni escribe: solo puede llamar a esas funciones. Cada consulta se corta a los 15 segundos.
- La regla de quién ve qué está en la función `bot.visibles` y es la misma del backend. Si cambias una, cambia la otra.
- Si cambias el tipo o el tamaño de una columna en una entidad Java, vuelve a ejecutar `bot.sql`.
- Para cortar el acceso: `alter role n8n_lector with nologin;`.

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
| Consultas que el asistente hace sobre los requerimientos | `modules/ai/application/tools/RequirementTools.java` |
| Resumen del reporte de despliegue | `modules/reports/application/ReportWriter.java` y `prompts/reporte.txt` |
| Leer una foto o PDF y devolver datos ordenados | `modules/ai/application/ExtractionService.java` |

### Qué sabe responder el asistente

El asistente contesta con los datos reales del sistema. Solo consulta: no registra ni cambia nada. Cada consulta se
hace en nombre de quien conversa, así que solo responde sobre los proyectos que esa persona puede ver.
Casi todas aceptan el nombre de un proyecto para quedarse solo con ese. Tiene siete consultas:

| Pregunta de ejemplo | Consulta que usa |
|---|---|
| "¿Qué proyectos tengo?" | `misProyectos`: cada proyecto con su cliente y sus cifras |
| "¿Cómo va BOSS?" | `resumenDelProyecto`: totales por estado, avance promedio, riesgos abiertos y requerimientos sin actividad en 7 días |
| "¿Cuáles están pendientes?", "busca el de ventas" | `buscarRequerimientos`: por texto, estado, prioridad o fechas |
| "¿Cómo va REQ-012?" | `verRequerimiento`: detalle, últimos avances, riesgos y cierre |
| "¿Qué se avanzó esta semana?" | `avancesPorFecha`: por rango; sin fechas, los últimos 7 días |
| "¿Qué riesgos siguen abiertos?" | `riesgosAbiertos` |
| "¿Cuál fue el último reporte?" | `ultimosReportes` |

Si el bot puede llamar al backend, basta con pasarle al asistente el mensaje de la persona (`POST /api/ai/chat`).
Si no (por ejemplo, n8n en la nube y el backend en una PC), n8n lee las vistas del esquema `bot` (ver más arriba).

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
  time/                 rangos de fechas en la zona horaria del negocio
  validation/           validaciones reutilizables (números de teléfono)
modules/                un módulo por tema
  auth/                 registro, inicio de sesión, mi perfil
  users/                administración de usuarios y roles
  projects/             proyectos, sus miembros y la regla de quién ve qué
  requirements/         requerimientos, avances con evidencias, riesgos, cierre y Excel
  reports/              reportes de avance por periodo, con el resumen redactado por la IA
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
  projects/             pantalla de proyectos (el inicio) y el filtro por proyecto de las demás
  requirements/         requerimientos, detalle con avances y evidencias, seguimiento por fecha
  reports/              lista de reportes, generación y vista del reporte
  items/                CRUD DE EJEMPLO (plantilla para copiar), en /items
  dashboard/            Inicio: el tablero con indicadores reales, distinto para cada rol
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

La pantalla `/componentes` muestra todas las piezas funcionando, con la ruta del archivo de cada una.
Esa pantalla y `/items` son de ejemplo: siguen existiendo, pero ya no están en el menú.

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

Añade un método con `@Tool` en `modules/ai/application/tools/RequirementTools.java`, o crea otra clase igual para
otro tema: cada método con `@Tool` es una consulta o una acción que la IA decide cuándo usar, y su `description`
es lo que la IA lee para saber para qué sirve. Si es una clase nueva, agrégala en el constructor de
`AssistantService`, en `.defaultTools(...)`. `ItemTools.java` es un ejemplo con acciones que sí modifican datos.

### Añadir un indicador al tablero

1. Calcúlalo en `backend/.../modules/requirements/application/DashboardService.java` y añade el campo a `DashboardResponse`.
2. Añade el mismo campo en `frontend/src/features/dashboard/types.ts`.
3. Muéstralo con `<StatCard>` (o un gráfico de `components/charts/`) en la vista del rol que lo necesite, dentro de
   `features/dashboard/views/`.

### Cambiar el nombre y los colores

El sistema lleva la marca de BOSS (logo y azul).

- Nombre y lema: `frontend/src/config/app.ts`.
- Logo: `frontend/src/assets/brand/` (versión blanca para fondos azules y azul para fondos claros) y `frontend/public/favicon.png`.
- Colores y tipografías: `frontend/src/styles/index.css` (bloque `@theme`).

## Comprobar que todo funciona

```bash
cd backend && ./mvnw test        # pruebas de sesión, permisos, requerimientos, fechas, Excel, reportes y asistente
cd frontend && npm run build     # comprueba tipos y genera la versión final
```

## Burbuja de ayuda

Abajo a la derecha de cada pantalla hay una burbuja con dos opciones para hacer consultas:
**Escribir por WhatsApp** (abre el chat con el bot de n8n con un saludo ya escrito) y **Preguntar a la IA** (el asistente del sistema).
El número del bot va en `frontend/.env`, con código de país: `VITE_WHATSAPP_BOT_NUMBER=51987654321`.
Sin él, la opción de WhatsApp aparece desactivada.

## Próximamente: integraciones

La pantalla **Integraciones** (menú lateral, solo gerencia y equipo técnico, con la etiqueta "Pronto") muestra el diseño
de lo que viene, sin conectar nada todavía:

- **GitHub**: vincular un repositorio para que un pull request fusionado que mencione un código (`REQ-012`) se registre
  como avance, y cada release como despliegue. La configuración ya está diseñada, bloqueada.
- **Otros orígenes de despliegue**: GitLab, Bitbucket / Azure DevOps y un webhook genérico para cualquier CI/CD.
- **Notificaciones**: correo, avisos por WhatsApp (el bot de n8n escribiendo primero) y avisos dentro del sistema.

El catálogo está en `frontend/src/features/integrations/catalog.ts`: para habilitar una, cambia su `status` a
`available` y añade su configuración real en el backend.

## Antes de la demo

- Cambia la clave de los tokens y la contraseña del administrador inicial (`JWT_SECRET` y `ADMIN_PASSWORD` en `backend/.env` o en las variables del servidor).
- Define `ANTHROPIC_API_KEY` y prueba el asistente y "Generar reporte" con internet del lugar; ten Ollama listo como plan B.
  Sin clave, los reportes se generan con el resumen automático.
- Si el frontend se publica en internet, pon su dirección en `CORS_ORIGINS` (por ejemplo `https://mi-app.vercel.app`).
  En tu PC no hace falta: el backend acepta el frontend en cualquier puerto local.
- Crea las cuentas de la demo desde la pantalla Usuarios (una de Equipo técnico y una de Cliente), para mostrar
  qué ve cada rol. Entran solas en el proyecto BOSS.
- Para no enseñar pantallas vacías, `backend/database/datos-demo.sql` deja BOSS con un ejemplo de cada cosa:
  requerimientos en todos los estados (uno esperando la conformidad del cliente y otro ya conforme), avances con
  capturas, riesgos y un reporte. No borra ni duplica lo que ya exista, y solo se carga una vez.
  Crea dos cuentas de demo (Lucía Ramos, cliente, y Diego Paredes, equipo técnico) **sin contraseña**: para entrar
  con ellas, ponles una desde la pantalla Usuarios.
