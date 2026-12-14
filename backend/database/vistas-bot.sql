-- =====================================================================================
-- VISTAS DE SOLO LECTURA PARA EL BOT (n8n)
-- =====================================================================================
-- Crea el esquema "bot" con vistas pensadas para leer desde n8n u otra herramienta externa:
--   - Nombres y valores en español ("En progreso", "Alta"), listos para mostrar.
--   - Fechas ya convertidas a hora de Lima.
--   - El código REQ-001 ya armado.
--   - Sin datos sensibles: no salen contraseñas, emails ni el contenido de los archivos.
--
-- También crea el usuario de base de datos "n8n_lector", que SOLO puede leer estas vistas:
-- no puede leer las tablas del esquema "app" ni escribir nada. Nace sin contraseña y sin poder
-- conectarse; se activa con la orden que está al final de este archivo.
--
-- El backend NO crea estas vistas: hay que ejecutar este archivo una vez (por ejemplo en el
-- SQL Editor de Supabase), después de que existan las tablas. Se puede ejecutar varias veces.
-- Si cambia una tabla, revisa aquí la vista correspondiente.
-- =====================================================================================

create schema if not exists bot;

-- Código visible de un requerimiento: 1 -> REQ-001, 1234 -> REQ-1234 (igual que en el backend)
create or replace function bot.codigo(id bigint) returns text
language sql immutable
set search_path = ''
as $$ select 'REQ-' || case when id < 1000 then lpad(id::text, 3, '0') else id::text end $$;

-- Una fecha del sistema en hora de Lima y sin fracciones de segundo, lista para mostrar
create or replace function bot.hora_lima(momento timestamptz) returns timestamp
language sql immutable
set search_path = ''
as $$ select date_trunc('second', momento at time zone 'America/Lima') $$;

-- Las vistas se vuelven a crear enteras para poder cambiar sus columnas sin errores
drop view if exists bot.resumen, bot.reportes, bot.riesgos, bot.evidencias, bot.avances, bot.requerimientos, bot.usuarios;

-- -------------------------------------------------------------------------------------
-- bot.usuarios: para reconocer por su número de WhatsApp a quien escribe
-- -------------------------------------------------------------------------------------
create view bot.usuarios as
select
    u.id,
    u.name   as nombre,
    case u.role when 'ADMIN' then 'Gerencia' when 'SUPERVISOR' then 'Equipo técnico' else 'Cliente' end as rol,
    u.phone  as telefono,
    u.active as activo
from app.users u;
comment on view bot.usuarios is 'Personas del sistema. telefono va como +51987654321. Solo deben atenderse las que tienen activo = true';

-- -------------------------------------------------------------------------------------
-- bot.requerimientos: un requerimiento por fila, con su avance y sus riesgos abiertos
-- -------------------------------------------------------------------------------------
create view bot.requerimientos as
select
    r.id,
    bot.codigo(r.id) as codigo,
    r.title          as titulo,
    r.description    as descripcion,
    case r.priority when 'HIGH' then 'Alta' when 'MEDIUM' then 'Media' else 'Baja' end as prioridad,
    case r.status when 'PENDING' then 'Pendiente' when 'IN_PROGRESS' then 'En progreso' else 'Cerrado' end as estado,
    r.progress       as avance,
    (select count(*) from app.progress_updates p where p.requirement_id = r.id)                 as total_avances,
    (select count(*) from app.risks k where k.requirement_id = r.id and k.status = 'OPEN')      as riesgos_abiertos,
    creator.name     as pedido_por,
    bot.hora_lima(r.created_at) as registrado,
    bot.hora_lima(r.updated_at) as ultima_actividad,
    bot.hora_lima(r.closed_at) as cerrado_el,
    closer.name      as cerrado_por,
    r.closure_note   as nota_de_cierre
from app.requirements r
join app.users creator on creator.id = r.created_by_id
left join app.users closer on closer.id = r.closed_by_id;
comment on view bot.requerimientos is 'Requerimientos del cliente. avance va de 0 a 100. Las fechas están en hora de Lima';

-- -------------------------------------------------------------------------------------
-- bot.avances: el historial de avances de todos los requerimientos
-- -------------------------------------------------------------------------------------
create view bot.avances as
select
    p.id,
    bot.hora_lima(p.created_at) as fecha,
    bot.codigo(r.id) as codigo,
    r.title          as requerimiento,
    p.percent        as queda_en,
    p.description    as descripcion,
    author.name      as autor,
    (select count(*) from app.evidences e where e.progress_update_id = p.id) as evidencias,
    r.id             as requerimiento_id
from app.progress_updates p
join app.requirements r on r.id = p.requirement_id
join app.users author on author.id = p.author_id;
comment on view bot.avances is 'Avances registrados. queda_en es el porcentaje en que quedó el requerimiento con ese avance';

-- -------------------------------------------------------------------------------------
-- bot.evidencias: los archivos de cada avance (solo sus datos, no el archivo)
-- -------------------------------------------------------------------------------------
create view bot.evidencias as
select
    e.progress_update_id as avance_id,
    bot.codigo(p.requirement_id) as codigo,
    e.file_name          as archivo,
    case when e.content_type like 'video/%' then 'Video' else 'Imagen' end as tipo,
    e.size               as tamano_en_bytes,
    '/api/files/' || e.id as ruta
from app.evidences e
join app.progress_updates p on p.id = e.progress_update_id;
comment on view bot.evidencias is 'Imágenes y videos de cada avance. ruta se abre añadiéndola a la dirección del backend';

-- -------------------------------------------------------------------------------------
-- bot.riesgos: todos los riesgos, abiertos y mitigados
-- -------------------------------------------------------------------------------------
create view bot.riesgos as
select
    k.id,
    bot.codigo(r.id) as codigo,
    r.title          as requerimiento,
    k.description    as descripcion,
    case k.level when 'HIGH' then 'Alto' when 'MEDIUM' then 'Medio' else 'Bajo' end as nivel,
    case k.status when 'OPEN' then 'Abierto' else 'Mitigado' end as estado,
    k.mitigation     as plan_de_mitigacion,
    creator.name     as registrado_por,
    bot.hora_lima(k.created_at) as registrado,
    bot.hora_lima(k.mitigated_at) as mitigado_el,
    (r.status = 'CLOSED') as requerimiento_cerrado
from app.risks k
join app.requirements r on r.id = k.requirement_id
join app.users creator on creator.id = k.created_by_id;
comment on view bot.riesgos is 'Riesgos. Los que necesitan atención son estado = Abierto con requerimiento_cerrado = false';

-- -------------------------------------------------------------------------------------
-- bot.reportes: los reportes de avance generados, con su resumen
-- -------------------------------------------------------------------------------------
create view bot.reportes as
select
    d.id,
    d.name                as nombre,
    bot.hora_lima(d.period_start) as desde,
    bot.hora_lima(d.period_end) as hasta,
    d.summary             as resumen,
    d.ai_generated        as redactado_con_ia,
    d.updates_count       as avances,
    d.requirements_count  as requerimientos_con_avance,
    d.closed_count        as cerrados,
    d.open_risks_count    as riesgos_abiertos,
    creator.name          as generado_por,
    bot.hora_lima(d.created_at) as generado
from app.deploy_reports d
join app.users creator on creator.id = d.created_by_id;
comment on view bot.reportes is 'Reportes de avance. desde vacío significa "desde el inicio del proyecto"';

-- -------------------------------------------------------------------------------------
-- bot.resumen: una sola fila con el panorama del proyecto ahora mismo
-- -------------------------------------------------------------------------------------
create view bot.resumen as
select
    (now() at time zone 'America/Lima')::date                              as hoy,
    count(*)                                                               as total,
    count(*) filter (where r.status = 'PENDING')                           as pendientes,
    count(*) filter (where r.status = 'IN_PROGRESS')                       as en_progreso,
    count(*) filter (where r.status = 'CLOSED')                            as cerrados,
    coalesce(round(avg(r.progress) filter (where r.status <> 'CLOSED')), 0)::int as avance_promedio_de_los_abiertos,
    (select count(*) from app.risks k join app.requirements q on q.id = k.requirement_id
      where k.status = 'OPEN' and q.status <> 'CLOSED')                    as riesgos_abiertos,
    bot.hora_lima(max(r.updated_at))                                       as ultima_actividad
from app.requirements r;
comment on view bot.resumen is 'Una fila: cuántos requerimientos hay en cada estado, avance promedio y riesgos abiertos';

-- -------------------------------------------------------------------------------------
-- Usuario de solo lectura para n8n
-- -------------------------------------------------------------------------------------
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'n8n_lector') then
        create role n8n_lector nologin;
    end if;
end $$;

-- Cada consulta se corta a los 15 segundos, para que una consulta mal escrita no sature la base
alter role n8n_lector set statement_timeout = '15s';

grant usage on schema bot to n8n_lector;
grant select on all tables in schema bot to n8n_lector;
grant execute on function bot.codigo(bigint), bot.hora_lima(timestamptz) to n8n_lector;
-- Sin acceso a las tablas originales (por si alguien se lo hubiera dado antes)
revoke all on schema app from n8n_lector;

-- -------------------------------------------------------------------------------------
-- PARA ACTIVAR EL USUARIO (hazlo tú, una sola vez, en el SQL Editor de Supabase):
--
--     alter role n8n_lector with login password 'UNA-CONTRASEÑA-LARGA-Y-NUEVA';
--
-- No guardes esa contraseña en este repositorio: va solo en la credencial de n8n.
-- Para desactivarlo:  alter role n8n_lector with nologin;
-- -------------------------------------------------------------------------------------
