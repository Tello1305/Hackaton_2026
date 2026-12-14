-- =====================================================================================
-- DATOS DE DEMO
-- =====================================================================================
-- Carga un proyecto de ejemplo, "BOSS" para el cliente IBR, para enseñar el sistema:
-- 6 requerimientos en distintos estados, 10 avances (tres con una captura de pantalla),
-- 3 riesgos, un cierre y un reporte de avance.
--
-- Qué conviene saber:
--   - Usa el proyecto "BOSS" si ya existe (el backend lo crea al arrancar) o lo crea si falta.
--   - Solo se carga una vez: si BOSS ya tiene estos requerimientos de demo, no hace nada.
--     No toca los requerimientos que ya haya.
--   - Las fechas se calculan hacia atrás desde el momento en que lo ejecutas: la demo siempre
--     parece reciente. Quedan avances posteriores al reporte, para generar uno nuevo en vivo.
--   - Crea dos cuentas, una de cliente y una del equipo técnico, miembros del proyecto, SIN contraseña válida:
--     nadie puede entrar con ellas hasta que un administrador les ponga una desde la pantalla
--     Usuarios ("Cambiar contraseña"). Tampoco tienen número de WhatsApp.
--   - Los nombres de personas y los requerimientos son inventados.
--
-- Para borrar TODOS los proyectos, requerimientos, avances, riesgos y reportes (los de demo y los
-- reales) y volver a empezar, ejecuta primero esta línea. Las cuentas de usuario no se borran.
--
--     truncate app.deploy_reports, app.evidence_contents, app.evidences, app.progress_updates,
--              app.risks, app.requirements, app.project_members, app.projects restart identity cascade;
-- =====================================================================================

do $demo$
declare
    ahora     timestamptz := date_trunc('second', now());
    cliente   bigint;
    tecnico   bigint;
    creador   bigint;
    boss      bigint;
    ventas    bigint;
    stock     bigint;
    caja      bigint;
    pdf       bigint;
    bancos    bigint;
    panel     bigint;
    avance    bigint;
    archivo   uuid;
    corte     timestamptz;
begin
    select id into boss from app.projects where lower(name) = 'boss';
    if exists (select 1 from app.requirements where project_id = boss and title = 'Conciliación bancaria automática') then
        raise notice 'El proyecto BOSS ya tiene los datos de demo: no se cargó nada.';
        return;
    end if;

    -- ----------------------------------------------------------------- Personas
    insert into app.users (name, email, password, role, active, created_at, updated_at)
    values ('Lucía Ramos (IBR)', 'cliente.demo@example.com', '!sin-contraseña: defínela en la pantalla Usuarios', 'USER', true, ahora, ahora)
    on conflict (email) do nothing;
    insert into app.users (name, email, password, role, active, created_at, updated_at)
    values ('Diego Paredes', 'tecnico.demo@example.com', '!sin-contraseña: defínela en la pantalla Usuarios', 'SUPERVISOR', true, ahora, ahora)
    on conflict (email) do nothing;
    select id into cliente from app.users where email = 'cliente.demo@example.com';
    select id into tecnico from app.users where email = 'tecnico.demo@example.com';

    -- ----------------------------------------------------------------- Proyecto
    -- Lo crea un usuario de la gerencia si existe; si no, el técnico de demo.
    select coalesce((select id from app.users where role = 'ADMIN' order by id limit 1), tecnico) into creador;
    if boss is null then
        insert into app.projects (name, client, description, status, created_by_id, created_at, updated_at)
        values ('BOSS', 'IBR', 'Back Office Smart System: ventas, stock y caja de las tiendas de IBR.',
                'ACTIVE', creador, ahora - interval '15 days', ahora - interval '15 days')
        returning id into boss;
    end if;
    insert into app.project_members (project_id, user_id) values (boss, cliente), (boss, tecnico)
    on conflict do nothing;

    -- ----------------------------------------------------------------- Requerimientos
    -- El porcentaje, el estado y la última actividad coinciden con sus avances de más abajo.
    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Reporte de ventas por tienda',
            E'Ver las ventas del día por tienda y por vendedor.\nDebe poder filtrarse por fecha y exportarse.',
            'HIGH', 'IN_PROGRESS', 75, cliente, ahora - interval '14 days', ahora - interval '1 day')
    returning id into ventas;

    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at,
                                  closed_at, closed_by_id, closure_note)
    values (boss, 'Alertas de stock mínimo',
            'Avisar cuando un producto baja de su stock mínimo, por tienda.',
            'MEDIUM', 'CLOSED', 100, cliente, ahora - interval '14 days' + interval '20 minutes', ahora - interval '7 days',
            ahora - interval '7 days', tecnico, 'IBR validó las alertas en producción con las tres tiendas piloto.')
    returning id into stock;

    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Cierre de caja diario',
            'Cuadre automático de cada caja al final del día, con el detalle de diferencias.',
            'HIGH', 'IN_PROGRESS', 40, cliente, ahora - interval '10 days', ahora - interval '2 days')
    returning id into caja;

    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Conciliación bancaria automática',
            'Cruzar los depósitos del banco con las ventas registradas y señalar lo que no cuadra.',
            'MEDIUM', 'IN_PROGRESS', 20, cliente, ahora - interval '13 days', ahora - interval '12 days')
    returning id into bancos;

    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Panel de indicadores para gerencia',
            'Una pantalla con las ventas, el margen y el stock crítico de la semana.',
            'MEDIUM', 'IN_PROGRESS', 60, cliente, ahora - interval '9 days', ahora - interval '3 hours')
    returning id into panel;

    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Exportación de comprobantes a PDF',
            'Descargar boletas y facturas en PDF desde la consulta de ventas.',
            'LOW', 'PENDING', 0, cliente, ahora - interval '2 days 20 hours', ahora - interval '2 days 20 hours')
    returning id into pdf;

    -- ----------------------------------------------------------------- Avances
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (ventas, 'Diseño del reporte aprobado con IBR. Lista la consulta de ventas por tienda.', 25, tecnico, ahora - interval '12 days', ahora - interval '12 days');

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
    values (ventas, E'Listo el listado de ventas por tienda con totales.\nFalta el filtro por vendedor.', 50, tecnico, ahora - interval '6 days', ahora - interval '6 days')
    returning id into avance;
    insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
    values (gen_random_uuid(), avance, 'ventas-por-tienda.png', 'image/png', 615, ahora - interval '6 days')
    returning id into archivo;
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000010e0403000000a3b4d95400000012504c5445fffffff6f1ecfaded0e2dad0e85d2f1d1b1ac8be605f000002104944415478daeddbcd4dc3401006d0cf08ee760bb4400b14c0852a69820690a820a283a400c01ca220394a229b6c7ef0be39e0130a4f3324bbf341f39cbaea26c0c0c0c0c0c0c097aadbf9139769da9a3abc4cfa5545e0fef7cb70a45f4ef162774f9707af9bbb6a6be9703f78f8589a5fadb69e3a0c0c0c7cd5d56e3d75786ed50c1e499ab9af69d71787ae9e37ad66d8e00a7e87bb0ceec3152c003a9fc3c0c0c0c0c0c0d772f2ea74181818181818181818181878446db696cbd94b3b230d0c0c0c0c0c0c0c7c9ea3e591f57895b8cf571dae7ea41f267df3d7bb0e030303030303030303ef395abee930f03fafcd1fa6c9968c3430303030303030303030f08105c05febfe423ffef7870e031f1c6971a99106060606060606062e74b41497025b002449163a0c0c0c0c0c0c0c0c0c0c0cecb6b4a3ce14972e741878e2488b4b8d343030303030303070a1a3a5b814d802a0d4cd5c87818181818181818181818167785b2a18974eff87511d06de3fd2e252230d0c0c0c0c0c0c0c5ce868292e05b60048222e0506060606060606060606765bda5dc7c4a527ce478d74dd232d2e35d2c0c0c0c0c0c0c0c0858e96e252600b8024e2526060606060606060606060b7a5dd35362e3d6f34aac3465a5c6aa481818181818181814b1d2dc5a5c0160049c4a5c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c04992a6d36160606060606060606060e011f5035d333450740779030000000049454e44ae426082', 'hex'));

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (ventas, 'Filtro por vendedor terminado y probado en móvil. Queda la exportación.', 75, tecnico, ahora - interval '1 day', ahora - interval '1 day');

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
    values (stock, 'Cálculo del stock mínimo por tienda y pantalla de alertas.', 60, tecnico, ahora - interval '11 days', ahora - interval '11 days')
    returning id into avance;
    insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
    values (gen_random_uuid(), avance, 'alertas-de-stock.png', 'image/png', 630, ahora - interval '11 days')
    returning id into archivo;
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000010e0403000000a3b4d9540000001b504c5445fffffff6f1ecfaded0e2dad0d4ecded99a06e85d2f2f8f5f1d1b1a55e739c5000002164944415478daedddbd4dc3401806603ba2a0241b585e212bb0022bb0029494948cc0088cc002484c6079036afe2c0a2b105b3239c219cef6f316588acca147dfc5b99f88cbafb365659501030303030303ff578ee64facb255b1a40a5759d6d40b02379f3fba5dfaf2b70d1f5fa5096e8b5b174ba970d3b9f8589a5feade5585818181934ed1bbaaf04c7d5fcc7ceecbb4edc4a15cce436bd553ceff3d5c669df9f00216004a9fc3c0c0c0c0c0c089245fab30303030303030303030307040b6ab964f91e622276937a64b030303030303030303471f4bb7d984fdd2fb63c85d6936a64b03030303030303038f95ed773c2cd3ead2c0c0c0c0c0c0c0c0c0c0dfa6bb2e7d3670d7ebdd014d9f0fbcfe727b40631703af3fdfa830303030303030303030303030303030303030303030303030f048f14d3c5d1a181818181818181818181818181818181818181818181838344ef20006060606060606068e94c8e73c249cb52e0d0c0c0c0c0c0c0c0c3cca587aa229f7dfd2d42abc93cddffef5b0533cbc878181818181818181a738b47c5061d3c3a452a930303030303030303030b0c94348ec2dfdb4c2f6963cb48081818181818181230d2ded2d991ea6157b4bc0c0c0c0c0c0c0c0c0c0260f4139dd7fcbdbbd0aefc4de9287163030303030303070a4a1a5bda5d925f2c99609c7bf880306060606060606060606060606060606069e469c99060c0c0c0c0c0c0c0c0c0c1c940f332839d49ed2df820000000049454e44ae426082', 'hex'));

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (stock, 'Avisos por correo activados. Entregado para la validación de IBR.', 100, tecnico, ahora - interval '8 days', ahora - interval '8 days'),
        (caja, 'Modelo de datos del cierre y carga de los movimientos del día.', 20, tecnico, ahora - interval '5 days', ahora - interval '5 days');

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
    values (caja, 'Pantalla de cuadre con el detalle de diferencias por caja.', 40, tecnico, ahora - interval '2 days', ahora - interval '2 days')
    returning id into avance;
    insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
    values (gen_random_uuid(), avance, 'cierre-de-caja.png', 'image/png', 612, ahora - interval '2 days')
    returning id into archivo;
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000010e0403000000a3b4d95400000012504c5445fffffff6f1ecfaded0e2dad0e85d2f1d1b1ac8be605f0000020d4944415478daeddccb6d83401000d0214aeed0425a480b29201757e94b4a48039652423a807b3ee480b00c911c47267c76df1cbc1c2cd0d3cc9a653da2d8455e7113c0c0c0c0c0c0c04bc56dfac43a8a32a70cd7116d9311b83d7e0c4b7a3fc9d9ef9e5607ee92db94b964b81d0c6e4be945331a6518181878d5518e46194e2d8ac1101145eadbb4dd834395cf8f56314c700673b88ac1f370061b0095fb303030303030f05a565e950c03030303030303030303035f10fdae653de7034b39f715238e9b974a1a181818181818181818181818387e74f13cfcfd0c9faf179f61f4551906060606060606064e2afa3e2d7fb5286960606060606060606060606060606060e095c6a6dff2f07872fcf122c3c0e6b01e0f250d0c0c0c0c0c0c0c3cd9d2f270f5090f320c0c0c0c0c0c0c0c0c0c0c0cbcfdc7c3b5c4fdc9f1d79b0c03030303030303a7b0d2da7c8fc7af4b34250d0c0c0c0c0c0c0c3cd3d2528f879206def61c5e714cb437afa48181818181818181818181818181818181b716dee3a1a481939ac38bc4ffb5bfcb30303030f0b66f4b7a3c94343030303030303030303030303030303030303030f09431798fc7eecc57df9f651818181818181818389ba5e5f51d1a7b190606060606060606060606060606065e3a8aaa1beb39af59ce7dc588884a49030303030303030303030303030303032712fd9e960c03030303030303030303039f8d6ffc133c6edeadf99c0000000049454e44ae426082', 'hex'));

    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (bancos, 'Lectura del extracto del banco en formato Excel.', 20, tecnico, ahora - interval '12 days' + interval '2 hours', ahora - interval '12 days' + interval '2 hours'),
        (panel, 'Indicadores de ventas y margen de la semana.', 35, tecnico, ahora - interval '4 days', ahora - interval '4 days'),
        (panel, 'Añadido el stock crítico y la comparación con la semana anterior.', 60, tecnico, ahora - interval '3 hours', ahora - interval '3 hours');

    -- ----------------------------------------------------------------- Riesgos
    insert into app.risks (requirement_id, description, level, status, mitigation, mitigated_at, created_by_id, created_at, updated_at) values
        (ventas, 'La tienda de Arequipa envía sus ventas con un día de retraso.', 'MEDIUM', 'OPEN',
         'Pedir a IBR que esa tienda envíe sus ventas en línea.', null, tecnico, ahora - interval '5 days', ahora - interval '5 days'),
        (stock, 'El catálogo de productos tenía códigos duplicados.', 'LOW', 'MITIGATED',
         'IBR depuró el catálogo y se volvió a cargar.', ahora - interval '9 days', tecnico, ahora - interval '10 days', ahora - interval '9 days'),
        (caja, 'IBR aún no define cómo tratar los vales de descuento en el cuadre.', 'HIGH', 'OPEN',
         'Reunión con contabilidad de IBR esta semana.', null, tecnico, ahora - interval '2 days' + interval '1 hour', ahora - interval '2 days' + interval '1 hour');

    -- ----------------------------------------------------------------- Reporte de avance
    -- Cubre desde el inicio hasta hace tres días. Sus cifras se calculan con los datos de arriba.
    corte := ahora - interval '3 days';
    insert into app.deploy_reports (project_id, name, period_start, period_end, summary, ai_generated,
                                    updates_count, requirements_count, closed_count, open_risks_count,
                                    created_by_id, created_at, updated_at)
    select boss, 'Despliegue 1.4', null, corte,
           format(E'En este periodo se registraron %s avances en %s requerimientos. Se cerró 1 requerimiento. Se registraron %s requerimientos nuevos. Queda 1 riesgo abierto.\n%s',
                  (select count(*) from app.progress_updates p join app.requirements r on r.id = p.requirement_id where r.project_id = boss and p.created_at < corte),
                  (select count(distinct p.requirement_id) from app.progress_updates p join app.requirements r on r.id = p.requirement_id where r.project_id = boss and p.created_at < corte),
                  (select count(*) from app.requirements where project_id = boss and created_at < corte),
                  (select string_agg(format('- REQ-%s %s: pasó de 0%% a %s%%', lpad(r.id::text, 3, '0'), r.title,
                                            (select p.percent from app.progress_updates p
                                              where p.requirement_id = r.id and p.created_at < corte
                                              order by p.created_at desc, p.id desc limit 1)), E'\n' order by r.id)
                     from app.requirements r
                    where r.project_id = boss
                      and exists (select 1 from app.progress_updates p where p.requirement_id = r.id and p.created_at < corte))),
           false,
           (select count(*) from app.progress_updates p join app.requirements r on r.id = p.requirement_id where r.project_id = boss and p.created_at < corte),
           (select count(distinct p.requirement_id) from app.progress_updates p join app.requirements r on r.id = p.requirement_id where r.project_id = boss and p.created_at < corte),
           (select count(*) from app.requirements where project_id = boss and closed_at < corte),
           (select count(*) from app.risks k join app.requirements q on q.id = k.requirement_id
             where q.project_id = boss and k.created_at < corte and (k.mitigated_at is null or k.mitigated_at >= corte)
               and (q.closed_at is null or q.closed_at >= corte)),
           tecnico, corte, corte;

    raise notice 'Datos de demo cargados: proyecto BOSS con 6 requerimientos, 10 avances, 3 riesgos y 1 reporte.';
end
$demo$;
