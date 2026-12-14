-- =====================================================================================
-- ACCESO DEL BOT DE WHATSAPP (n8n) A LOS DATOS
-- =====================================================================================
-- El bot solo puede hacer cuatro preguntas a la base de datos, y en todas dice QUIÉN pregunta:
--
--   bot.identificar(numero)            ¿de quién es este número de WhatsApp?
--   bot.contexto(usuario)              todo lo que esa persona puede ver, en un texto listo para la IA
--   bot.archivo(usuario, evidencia)    una foto o un video de sus requerimientos
--   bot.hoja(usuario, codigo)          las filas para la hoja de cálculo
--
-- La base de datos decide qué ve cada persona, igual que el sistema web:
--   - Un cliente: solo los requerimientos que registró él.
--   - El equipo técnico: los de sus proyectos.  - La gerencia: todos.
--
-- El bot NO puede leer tablas ni escribir nada: solo puede llamar a esas cuatro funciones, con el
-- usuario "n8n_lector". Los teléfonos, los correos y las contraseñas nunca salen de la base.
--
-- Se puede ejecutar las veces que haga falta. El backend no crea nada de esto: ejecútalo una vez
-- (por ejemplo en el SQL Editor de Supabase) cuando las tablas ya existan.
--
-- Activar el usuario (nace sin contraseña y sin poder conectarse):
--     alter role n8n_lector with login password 'UNA-CONTRASEÑA-LARGA-Y-NUEVA';
-- =====================================================================================

create schema if not exists bot;

-- Versiones anteriores daban al bot unas vistas con todos los datos. Ya no existen.
drop view if exists bot.conformidades, bot.hoja_de_avance, bot.resumen_por_proyecto, bot.resumen, bot.reportes, bot.riesgos,
    bot.evidencias, bot.avances, bot.requerimientos, bot.miembros, bot.proyectos, bot.usuarios;
drop function if exists bot.archivo(uuid);
drop function if exists bot.hora_lima(timestamptz);

-- REQ-001, REQ-012...
create or replace function bot.codigo(id bigint) returns text
language sql immutable
set search_path = ''
as $$ select 'REQ-' || case when id < 1000 then lpad(id::text, 3, '0') else id::text end $$;

-- Una fecha del sistema, en hora de Lima y como texto
create or replace function bot.fecha(momento timestamptz, con_hora boolean default true) returns text
language sql immutable
set search_path = ''
as $$ select to_char(momento at time zone 'America/Lima', case when con_hora then 'DD/MM/YYYY HH24:MI' else 'DD/MM/YYYY' end) $$;

-- LA REGLA DE ACCESO: los requerimientos que puede ver una persona. Las demás funciones pasan siempre por aquí.
-- Es la misma regla del backend (RequirementAccess y ProjectAccessService). Una cuenta desactivada no ve nada.
create or replace function bot.visibles(usuario bigint) returns setof bigint
language sql stable security definer
set search_path = ''
as $$
    select r.id
    from app.requirements r
    join app.users u on u.id = usuario and u.active
    where u.role = 'ADMIN'
       or (exists (select 1 from app.project_members m where m.project_id = r.project_id and m.user_id = u.id)
           and (u.role = 'SUPERVISOR' or r.created_by_id = u.id))
$$;

-- 1. QUIÉN ESCRIBE. Recibe el número tal como lo entrega WhatsApp (51987654321, +51 987 654 321, 51987654321@c.us)
-- y devuelve a la persona solo si está registrada con ese número y su cuenta está activa. Si no, nada.
create or replace function bot.identificar(numero text)
returns table (id bigint, nombre text, rol text)
language sql stable security definer
set search_path = ''
as $$
    select u.id, u.name::text,
           case u.role when 'ADMIN' then 'Gerencia' when 'SUPERVISOR' then 'Equipo técnico' else 'Cliente' end
    from app.users u
    where u.active
      and length(regexp_replace(coalesce(numero, ''), '\D', '', 'g')) >= 8
      and u.phone = '+' || regexp_replace(numero, '\D', '', 'g')
$$;

-- 2. LO QUE ESA PERSONA PUEDE VER, en un texto que se le pasa a la IA tal cual. La IA no consulta la base:
-- solo conoce lo que hay en este texto, así que no puede contar nada de requerimientos ajenos.
create or replace function bot.contexto(usuario bigint) returns text
language sql stable security definer
set search_path = ''
as $$
with persona as (
    select u.id, u.name, u.role from app.users u where u.id = usuario and u.active
),
reqs as (
    select r.* from app.requirements r where r.id in (select bot.visibles(usuario))
),
fichas as (
    select r.id,
        bot.codigo(r.id) || ' ' || r.title
        || E'\n  Estado: ' || case
               when r.status = 'PENDING' then 'Pendiente (sin avances todavía)'
               when r.status = 'IN_PROGRESS' then 'En progreso'
               when r.approved_at is null then 'Cerrado por el equipo; espera la conformidad del cliente'
               else 'Cerrado y conforme (conformidad de ' || approver.name || ' el ' || bot.fecha(r.approved_at, false) || ')'
           end
        || ' | Avance: ' || r.progress || ' %'
        || ' | Prioridad: ' || case r.priority when 'HIGH' then 'alta' when 'MEDIUM' then 'media' else 'baja' end
        || E'\n  Pedido por ' || creator.name || ' el ' || bot.fecha(r.created_at, false)
        || ' | Última actividad: ' || bot.fecha(r.updated_at)
        || coalesce(E'\n  Qué se pidió: ' || left(r.description, 400), '')
        || coalesce(E'\n  Cierre: ' || closer.name || ', ' || bot.fecha(r.closed_at) || coalesce('. Nota: ' || r.closure_note, ''), '')
        || coalesce((
               select E'\n  Avances (' || (select count(*) from app.progress_updates p3 where p3.requirement_id = r.id)
                      || ' en total; primero el más reciente):'
                      || string_agg(E'\n   - ' || bot.fecha(p.created_at) || ' | quedó en ' || p.percent || ' % | ' || author.name || ': '
                                    || left(p.description, 300)
                                    || coalesce((select ' [' || string_agg(
                                                     case when e.content_type like 'video/%' then 'video ' else 'foto ' end
                                                     || e.file_name || ', evidencia_id ' || e.id, '; ' order by e.file_name) || ']'
                                                 from app.evidences e where e.progress_update_id = p.id), ''),
                                    '' order by p.created_at desc, p.id desc)
               from (select * from app.progress_updates p2 where p2.requirement_id = r.id
                      order by p2.created_at desc, p2.id desc limit 6) p
               join app.users author on author.id = p.author_id
               group by ()
           ), E'\n  Avances: ninguno')
        || coalesce((
               select E'\n  Riesgos abiertos:' || string_agg(E'\n   - Nivel '
                          || case k.level when 'HIGH' then 'alto' when 'MEDIUM' then 'medio' else 'bajo' end || ': ' || k.description
                          || coalesce(' Plan: ' || k.mitigation, ''), '' order by k.created_at)
               from app.risks k where k.requirement_id = r.id and k.status = 'OPEN'
           ), E'\n  Riesgos abiertos: ninguno')
        || coalesce((
               select E'\n  Respuestas del cliente:' || string_agg(E'\n   - ' || bot.fecha(c.created_at) || ' | '
                          || case c.decision when 'APPROVED' then 'dio su conformidad' else 'lo devolvió al equipo' end
                          || ' (' || reviewer.name || ')' || coalesce(': ' || c.comment, ''), '' order by c.created_at)
               from app.client_reviews c join app.users reviewer on reviewer.id = c.author_id
               where c.requirement_id = r.id
           ), '') as texto
    from reqs r
    join app.users creator on creator.id = r.created_by_id
    left join app.users closer on closer.id = r.closed_by_id
    left join app.users approver on approver.id = r.approved_by_id
)
select 'Hoy es ' || bot.fecha(now(), false) || E'.\n'
       || 'Persona: ' || p.name || ' ('
       || case p.role when 'ADMIN' then 'Gerencia' when 'SUPERVISOR' then 'Equipo técnico' else 'Cliente' end || '). '
       || case when p.role = 'USER' then 'Solo puede ver los requerimientos que registró.' else 'Puede ver todos los requerimientos.' end
       || E'\n' || coalesce((
              select 'Resumen: requerimientos ' || count(*)
                     || ' | pendientes ' || count(*) filter (where status = 'PENDING')
                     || ' | en progreso ' || count(*) filter (where status = 'IN_PROGRESS')
                     || ' | cerrados que esperan conformidad ' || count(*) filter (where status = 'CLOSED' and approved_at is null)
                     || ' | cerrados y conformes ' || count(*) filter (where approved_at is not null)
                     || ' | riesgos abiertos ' || (select count(*) from app.risks k where k.status = 'OPEN' and k.requirement_id in (select id from reqs))
              from reqs having count(*) > 0), 'Todavía no tiene requerimientos registrados.')
       || coalesce(E'\n\n' || (select string_agg(texto, E'\n\n' order by id) from fichas), '')
from persona p
$$;
comment on function bot.contexto(bigint) is 'Texto con todo lo que esa persona puede ver (sus requerimientos, avances, evidencias, riesgos y conformidades). Sin filas si la cuenta no existe o está desactivada';

-- 3. UNA FOTO O UN VIDEO, solo si es de un requerimiento que esa persona puede ver. Tope de 16 MB (el de WhatsApp).
create or replace function bot.archivo(usuario bigint, evidencia uuid)
returns table (id uuid, archivo text, tipo_de_contenido text, tamano_en_bytes bigint, base64 text)
language sql stable security definer
set search_path = ''
as $$
    select e.id, e.file_name::text, e.content_type::text, e.size, translate(encode(c.data, 'base64'), E'\n', '')
    from app.evidences e
    join app.evidence_contents c on c.id = e.id
    join app.progress_updates p on p.id = e.progress_update_id
    where e.id = evidencia
      and e.size <= 16 * 1024 * 1024
      and p.requirement_id in (select bot.visibles(usuario))
$$;

-- 4. LAS FILAS PARA LA HOJA DE CÁLCULO: una por avance, ya ordenadas, solo de lo que esa persona puede ver.
-- codigo = 'TODOS' o el código de un requerimiento (REQ-003).
create or replace function bot.hoja(usuario bigint, codigo text default 'TODOS')
returns table (codigo text, requerimiento text, prioridad text, estado text, avance_actual integer, fecha_del_avance text,
               quedo_en integer, detalle_del_avance text, registrado_por text, riesgos_abiertos bigint)
language sql stable security definer
set search_path = ''
as $$
    select
        bot.codigo(r.id),
        r.title::text,
        case r.priority when 'HIGH' then 'Alta' when 'MEDIUM' then 'Media' else 'Baja' end,
        case when r.status = 'PENDING' then 'Pendiente' when r.status = 'IN_PROGRESS' then 'En progreso'
             when r.approved_at is null then 'Espera conformidad' else 'Conforme' end,
        r.progress,
        coalesce(to_char(p.created_at at time zone 'America/Lima', 'YYYY-MM-DD HH24:MI'), ''),
        p.percent,
        coalesce(p.description, 'Sin avances registrados')::text,
        coalesce(author.name, '')::text,
        (select count(*) from app.risks k where k.requirement_id = r.id and k.status = 'OPEN')
    from app.requirements r
    left join app.progress_updates p on p.requirement_id = r.id
    left join app.users author on author.id = p.author_id
    where r.id in (select bot.visibles(usuario))
      and (upper(coalesce(nullif(trim(hoja.codigo), ''), 'TODOS')) = 'TODOS' or bot.codigo(r.id) = upper(trim(hoja.codigo)))
    order by r.id, p.created_at, p.id
$$;

-- ---------------------------------------------------------------- Permisos
do $$
begin
    if not exists (select 1 from pg_roles where rolname = 'n8n_lector') then
        create role n8n_lector nologin;
    end if;
end $$;

-- Cada consulta del bot se corta a los 15 segundos
alter role n8n_lector set statement_timeout = '15s';

-- Las funciones nacen ejecutables por cualquiera: se le quita a todos y se le dan al bot solo las cuatro que usa
revoke all on all functions in schema bot from public;
revoke all on all tables in schema bot from n8n_lector;
revoke all on schema app from n8n_lector;
grant usage on schema bot to n8n_lector;
grant execute on function bot.identificar(text), bot.contexto(bigint), bot.archivo(bigint, uuid), bot.hoja(bigint, text) to n8n_lector;
