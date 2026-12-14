-- =====================================================================================
-- DATOS DE DEMO
-- =====================================================================================
-- Deja el proyecto "BOSS" (cliente IBR) listo para enseñar el sistema, con un ejemplo de cada cosa:
--
--   - 7 requerimientos: 1 pendiente, 4 en progreso, 1 cerrado que espera la conformidad del cliente
--     y 1 cerrado y conforme (que el cliente devolvió una vez antes de aprobarlo).
--   - 13 avances, tres de ellos con una captura de pantalla.
--   - 1 pedido del cliente con una captura adjunta de cómo estaba antes.
--   - 3 riesgos abiertos, y un requerimiento que lleva días sin actividad.
--   - 1 reporte de avance, que cubre hasta hace tres días: lo posterior queda para generar otro en vivo.
--
-- Qué conviene saber:
--   - Usa el proyecto "BOSS" si ya existe (el backend lo crea al arrancar) o lo crea si falta.
--   - No borra ni duplica nada: si BOSS ya tiene un requerimiento con el título de uno de los tres de
--     partida (Panel de indicadores, Cierre de caja, Alertas de stock), ese se deja como está.
--   - Solo se carga una vez: si ya se cargó, no hace nada.
--   - Las fechas se calculan hacia atrás desde el momento en que lo ejecutas: la demo siempre parece reciente.
--   - Crea dos cuentas, una de cliente y una del equipo técnico, miembros del proyecto, SIN contraseña válida:
--     nadie puede entrar con ellas hasta que un administrador les ponga una desde la pantalla
--     Usuarios ("Cambiar contraseña"). Tampoco tienen número de WhatsApp.
--   - Los nombres de personas y los requerimientos son inventados.
--
-- Para borrar TODOS los proyectos, requerimientos, avances, riesgos, conformidades y reportes (los de demo
-- y los reales) y volver a empezar, ejecuta primero esta línea. Las cuentas de usuario no se borran.
--
--     truncate app.deploy_reports, app.client_reviews, app.evidence_contents, app.evidences, app.progress_updates,
--              app.risks, app.requirements, app.project_members, app.projects restart identity cascade;
-- =====================================================================================

do $demo$
declare
    ahora     timestamptz := date_trunc('second', now());
    boss      bigint;
    cliente   bigint;
    tecnico   bigint;
    creador   bigint;
    panel     bigint;
    caja      bigint;
    ventas    bigint;
    bancos    bigint;
    pdf       bigint;
    balanza   bigint;
    avance    bigint;
    archivo   uuid;
    corte     timestamptz;
    n_avances bigint; n_reqs bigint; n_cerrados bigint; n_nuevos bigint; n_riesgos bigint;
begin
    select id into boss from app.projects where lower(name) = 'boss';
    if exists (select 1 from app.requirements where project_id = boss and title = 'Conciliación bancaria automática') then
        raise notice 'BOSS ya tiene los datos de demo: no se cargó nada.';
        return;
    end if;

    -- Personas de la demo: sin contraseña válida hasta que la gerencia les ponga una en la pantalla Usuarios
    insert into app.users (name, email, password, role, active, created_at, updated_at)
    values ('Lucía Ramos (IBR)', 'cliente.demo@example.com', '!sin-contraseña: defínela en la pantalla Usuarios', 'USER', true, ahora, ahora)
    on conflict (email) do nothing;
    insert into app.users (name, email, password, role, active, created_at, updated_at)
    values ('Diego Paredes', 'tecnico.demo@example.com', '!sin-contraseña: defínela en la pantalla Usuarios', 'SUPERVISOR', true, ahora, ahora)
    on conflict (email) do nothing;
    select id into cliente from app.users where email = 'cliente.demo@example.com';
    select id into tecnico from app.users where email = 'tecnico.demo@example.com';

    -- Proyecto: se usa BOSS si ya existe (el backend lo crea al arrancar); si no, se crea
    if boss is null then
        select coalesce((select id from app.users where role = 'ADMIN' order by id limit 1), tecnico) into creador;
        insert into app.projects (name, client, description, status, created_by_id, created_at, updated_at)
        values ('BOSS', 'IBR', 'Back Office Smart System: ventas, stock y caja de las tiendas de IBR.',
                'ACTIVE', creador, ahora - interval '15 days', ahora - interval '15 days')
        returning id into boss;
    end if;
    insert into app.project_members (project_id, user_id) values (boss, cliente), (boss, tecnico)
    on conflict do nothing;

    -- Tres requerimientos de partida. Si BOSS ya tiene uno con ese título, se deja como está.
    if not exists (select 1 from app.requirements where project_id = boss and title = 'Panel de indicadores para gerencia') then
        insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
        values (boss, 'Panel de indicadores para gerencia',
                'Una pantalla con las ventas, el margen y el stock crítico de la semana.',
                'HIGH', 'IN_PROGRESS', 60, cliente, ahora - interval '9 days', ahora - interval '3 hours')
        returning id into panel;
        insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
            (panel, 'Indicadores de ventas y margen de la semana.', 30, tecnico, ahora - interval '4 days', ahora - interval '4 days'),
            (panel, 'Añadido el stock crítico y la comparación con la semana anterior.', 60, tecnico, ahora - interval '3 hours', ahora - interval '3 hours');
        insert into app.risks (requirement_id, description, level, status, mitigation, created_by_id, created_at, updated_at)
        values (panel, 'La tienda de Arequipa envía sus ventas con un día de retraso.', 'MEDIUM', 'OPEN',
                'Pedir a IBR que esa tienda envíe sus ventas en línea.', tecnico, ahora - interval '2 days', ahora - interval '2 days');
    end if;
    if not exists (select 1 from app.requirements where project_id = boss and title = 'Cierre de caja diario') then
        insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
        values (boss, 'Cierre de caja diario',
                'Cuadre automático de cada caja al final del día, con el detalle de diferencias.',
                'HIGH', 'IN_PROGRESS', 25, cliente, ahora - interval '10 days', ahora - interval '1 day')
        returning id into caja;
        insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
            (caja, 'Modelo de datos del cierre y carga de los movimientos del día.', 25, tecnico, ahora - interval '1 day', ahora - interval '1 day');
    end if;
    if not exists (select 1 from app.requirements where project_id = boss and title = 'Alertas de stock mínimo') then
        insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
        values (boss, 'Alertas de stock mínimo',
                'Avisar cuando un producto baja de su stock mínimo, por tienda.',
                'MEDIUM', 'PENDING', 0, cliente, ahora - interval '2 days', ahora - interval '2 days');
    end if;

    -- Cierre de caja diario: un avance más, con captura, y un riesgo
    select id into caja from app.requirements
     where project_id = boss and title = 'Cierre de caja diario' and status <> 'CLOSED' and progress < 40
     order by id limit 1;
    if caja is not null then
        insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
        values (caja, 'Pantalla de cuadre con el detalle de diferencias por caja.', 40, tecnico, ahora - interval '5 hours', ahora - interval '5 hours')
        returning id into avance;
        insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
        values (gen_random_uuid(), avance, 'cierre-de-caja.png', 'image/png', 679, ahora - interval '5 hours')
        returning id into archivo;
        insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000012c0403000000e9d07d6900000018504c5445fffffff8f9fddfe5fcd8ddeac4291c1a7f2e0f22b010142e4e84f5070000024a4944415478daeddbc14d02411406e04137deadc0c40e080dec8116bc7ba205dbf06c1516c0611b30a104da30aec68313929d044864609799ef3fc889315fe60dbcddb7cc56a1aedc0460606060606060e00ba5299fb80e4d5bd30eaf43e8bb8ac0fdeecfb0a4df32ac7df73c41f0dfe6766d2d3bdc0f5e7c2d95972e79b5c3c0c0c0934e9bbcee1a8f951d2eeae2a8a9e70cb7c38a2e1fdc2417c1e57f4a2fc3e07ab8821b004bdfc3c0c0c0c0c053cdecde0e0303030303030303030303030303179ff446fc6371c29fed41f0f7a634f0dc19060606060606060606063ec7d552cc4b86a53f5fc3bf17dffbde931750d2c0c0c0c0c0c0e3257d4eeb61539a70be55d2c0c0c0c0c0c0c0c017497a4feb76519af0e730d81300ce303030303030303070a65e3a264747bdb74b5d9cf0de1042084fc717f87ab7c3c0c0c0c0c0c0938bf9b0920606060606060606ce14f3e1f27a69671818181818181818789c5e3ac67c5849030303030303e78ff9b0920606060606060606ce14f3e1f27a69671818181818181818789c5e3a66daf3e1e5f105face0e0303030303035f4be3f171ceff79f2e26b3b0c0c0c0c0c0c0c0c7c05ada5f9f0d5c77c181818181818181878a45e3ac6ef879534303030303070fef8fdb0920606060606060606ce14f3e1f27a69671818181818181818789c5e3ac67c5849030303030303e78ff9b0920606060606060606ce14f3e1f27a69671818181818181818181818181818181818181878caa9eebe74fa8c879206060606060606060606060606060606060606060606060606068ef905b2a15a008960cdfb0000000049454e44ae426082', 'hex'));
        insert into app.risks (requirement_id, description, level, status, mitigation, created_by_id, created_at, updated_at)
        values (caja, 'IBR aún no define cómo tratar los vales de descuento en el cuadre.', 'HIGH', 'OPEN',
                'Reunión con contabilidad de IBR esta semana.', tecnico, ahora - interval '4 hours', ahora - interval '4 hours');
        update app.requirements set progress = 40, status = 'IN_PROGRESS', updated_at = ahora - interval '4 hours' where id = caja;
    end if;

    -- Reporte de ventas por tienda: en progreso, 75 %
    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Reporte de ventas por tienda',
            E'Ver las ventas del día por tienda y por vendedor.\nDebe poder filtrarse por fecha y exportarse.',
            'HIGH', 'IN_PROGRESS', 75, cliente, ahora - interval '12 days', ahora - interval '1 day')
    returning id into ventas;
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (ventas, 'Diseño del reporte aprobado con IBR. Lista la consulta de ventas por tienda.', 25, tecnico, ahora - interval '10 days', ahora - interval '10 days');
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
    values (ventas, E'Listo el listado de ventas por tienda con totales.\nFalta el filtro por vendedor.', 50, tecnico, ahora - interval '6 days', ahora - interval '6 days')
    returning id into avance;
    insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
    values (gen_random_uuid(), avance, 'ventas-por-tienda.png', 'image/png', 578, ahora - interval '6 days')
    returning id into archivo;
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000012c0403000000e9d07d6900000012504c5445fffffff8f9fddfe5fcd8ddea0f22b010142e2760f51b000001eb4944415478daeddcc16dc2300005502762013688b2020b70606c0e1da113a08cd0012070404224b2106d23e3d8ef1f8884c4e1e93bc47130cd21d49536000303030303030327caa67ce229b45d4d0d9f4218878ac0e3e3653aa48f4b9c1efb0cc1f77287ae9686c7c9c165a9bc0cb3a386818181b34e373b3e261e070d17e56beb3987bbe9882e1fdcce94e57f4bf761723f5cc10240ef3a0c0c0c0c0c9c6b9aad8681818181818181818181818181818b4f74217ec14789e72f0d03030303030303035712cf968081818181334a74c5a37ff3c3cf5bdc340c0c0c0c0cec6e49c3c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c0c02bcf67ffb864177df7f2ad6160606060606060606060606060606060606060606060606060e0f4f9ebd3c3f8de90eb8f868181818181818181ff3bd34a96a5a7748634303030303030303030303070e2dbc33cd7ea0d696060606060606060606060606060606060606060e094892ec4aff6e7ee1a06060606060606ce7ea6b5b2fc6a626848030303030303030303030303030303030303030303030303030303030303030303030303030303030303030303030303030303030303bf4c33dbb8d717271c070d3b87818181818181818181818181818181818181818181818181818181818181818181818181818181818181814bcc0d7baf228a1c0faa1d0000000049454e44ae426082', 'hex'));
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (ventas, 'Filtro por vendedor terminado y probado en móvil. Queda la exportación.', 75, tecnico, ahora - interval '1 day', ahora - interval '1 day');

    -- Conciliación bancaria automática: el equipo lo cerró y espera la conformidad del cliente
    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at,
                                  closed_at, closed_by_id, closure_note)
    values (boss, 'Conciliación bancaria automática',
            'Cruzar los depósitos del banco con las ventas registradas y señalar lo que no cuadra.',
            'MEDIUM', 'CLOSED', 100, cliente, ahora - interval '11 days', ahora - interval '2 days',
            ahora - interval '2 days', tecnico, 'Listo para que IBR lo pruebe con el extracto de noviembre.')
    returning id into bancos;
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (bancos, 'Lectura del extracto del banco en formato Excel.', 40, tecnico, ahora - interval '8 days', ahora - interval '8 days');
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at)
    values (bancos, 'Cruce automático de depósitos y ventas. Lo que no cuadra sale marcado en rojo.', 100, tecnico, ahora - interval '2 days 1 hour', ahora - interval '2 days 1 hour')
    returning id into avance;
    insert into app.evidences (id, progress_update_id, file_name, content_type, size, created_at)
    values (gen_random_uuid(), avance, 'conciliacion-bancaria.png', 'image/png', 992, ahora - interval '2 days 1 hour')
    returning id into archivo;
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000012c0403000000e9d07d6900000018504c5445fffffff8f9fddfe5fcd8ddeac4291c1a7f2e0f22b010142e4e84f507000003834944415478daedddb16ddb401406e09342a7373240802019c0c8022a34801af7a9bc426670973a2bb8f1002ab440008f9011d206569c14140c91a10f827df72853df2b484001fcfbc33dea78f481995da5d3aa7902060606060606060eaa66fac4756a16a734c2eb94b69b13026f1f0fdd96fe5ee067bffd7284e07670378b5319e16de7645a9a5e6d7a67230c0c0c7cd4b5e89d1f6f3cae8cf0a41647cde95cc38b6e474f1fdcf416c1d3ff965ea6ce7af8041e002ccdc3c0c0c0c0c0c75ab373230c0c0c0c0c0c0c0c0c0c0c0c0c0c3cf9ea3f88ff5037eee1e7ff9fc546f6c17feeaaa65f0c7c161be91a06060606060606068eba97ded5d7c37fc2ef6f657e93a0482d0d0c0c0c0c0c7c74371ed7f1bfc9b5110606060606060606060606063ebae561c9ba4cf7b7c1aa4ce43c203c9dada2bd4f4756079f3d1ec22a1b591dbcda3b065536f2896bf8f3738286f61f9d754eb90a8a342d5569afd09ece479a876b7d735eb6e78f03fff629a534bc0dd39dd6eb19e1dd9dcfc5c030bebf7bfeb7f4f18df06def1c50f9482dddd68f62addc39e52a28721ed360a1cba56c6475f0fd81031c1559ff1abe49e1ebe15c6413121f5d376e3c8081818181818181818181818181831f00d801306aa41d00a56bb5770caa6ca41d00a6a512ed6507c0a4e7e1f68ab20360e2236c07c058915aba2d3b005ed860a1cba56ca41d00c5cb0e80346aa4c50330303030303030303030303070f210af462dd37613acca44ce03c23bffa5758cf7e9c879480b35f15ddb8c055eec1d832a1b597b074073f0574550a469a94a7b85f6743ed23c5c2b67d99edf0dcf2229a5bfbfdc69bde611deddf94c7f07c0a6770ea87ca4966eabd89fe3b79d53ae8222e7310d16ba5cca4656076f0f1ce0a8c8fad7f03a85af8773914d487c74addd780003030303030303030303030303073f00f00e805123bd03a074adf68e41958df40e00d35289f6f20e8049cfc3ed15e51d00131f61ef00182b524bb7e51d002f6cb0d0e55236d23b008a977700a451232d1e8081818181818181818181818193877835ca0e805123ed00285dabbd63506523ed00302d95682f3b00263d0fb757941d00131f613b00c68ad4d26dd901f0c2060b5d2e6523ed00285e7600a451232d1e808181818181818181818181818181818181818181818181810fadfe1fd3ded4dd6af130f0596ce4ec5c4b03030303030303030303030303030303030303030303030303030fd63fd84de557085adb4f0000000049454e44ae426082', 'hex'));

    -- Exportación de comprobantes a PDF: el cliente lo devolvió una vez y después dio su conformidad
    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at,
                                  closed_at, closed_by_id, closure_note, approved_at, approved_by_id)
    values (boss, 'Exportación de comprobantes a PDF',
            'Descargar boletas y facturas en PDF desde la consulta de ventas.',
            'LOW', 'CLOSED', 100, cliente, ahora - interval '13 days', ahora - interval '5 days',
            ahora - interval '6 days', tecnico, 'Corregido el RUC en la factura.', ahora - interval '5 days', cliente)
    returning id into pdf;
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (pdf, 'Plantilla de la boleta y de la factura en PDF.', 60, tecnico, ahora - interval '11 days', ahora - interval '11 days'),
        (pdf, 'Descarga disponible desde la consulta de ventas.', 100, tecnico, ahora - interval '9 days 2 hours', ahora - interval '9 days 2 hours'),
        (pdf, 'Añadido el RUC del cliente en la factura.', 100, tecnico, ahora - interval '7 days', ahora - interval '7 days');
    insert into app.client_reviews (requirement_id, decision, comment, author_id, created_at, updated_at) values
        (pdf, 'RETURNED', 'En la factura no aparece el RUC del cliente.', cliente, ahora - interval '8 days', ahora - interval '8 days'),
        (pdf, 'APPROVED', 'Probado con boletas y facturas, correcto.', cliente, ahora - interval '5 days', ahora - interval '5 days');

    -- Integración con la balanza de tienda: lleva días sin actividad, por un riesgo abierto
    insert into app.requirements (project_id, title, description, priority, status, progress, created_by_id, created_at, updated_at)
    values (boss, 'Integración con la balanza de tienda',
            'Que el peso de la balanza entre solo a la venta, sin digitarlo.',
            'MEDIUM', 'IN_PROGRESS', 20, cliente, ahora - interval '13 days', ahora - interval '12 days')
    returning id into balanza;
    insert into app.progress_updates (requirement_id, description, percent, author_id, created_at, updated_at) values
        (balanza, 'Prueba de conexión con la balanza del local piloto.', 20, tecnico, ahora - interval '12 days', ahora - interval '12 days');
    insert into app.risks (requirement_id, description, level, status, mitigation, created_by_id, created_at, updated_at)
    values (balanza, 'El proveedor de la balanza aún no entrega el manual de conexión.', 'MEDIUM', 'OPEN',
            'IBR reclamará el manual al proveedor.', tecnico, ahora - interval '12 days', ahora - interval '12 days');
    -- El cliente adjuntó al pedido una captura de cómo está hoy (el "antes")
    archivo := gen_random_uuid();
    insert into app.evidences (id, requirement_id, file_name, content_type, size, created_at)
    values (archivo, balanza, 'balanza-antes.png', 'image/png', 2826, ahora - interval '13 days');
    insert into app.evidence_contents (id, data) values (archivo, decode('89504e470d0a1a0a0000000d49484452000001e00000012c0403000000e9d07d6900000018504c5445fffffffdfcfcf9f9f9f8f9fdc1acba0f22b0242227211f24c73888bc00000aad4944415478daed9def6fdbc619c7bf77d4b46168c2a30d0c1be0d267cad08b61a82533af0a43613323af07147db70e5e10b8ff531a74c130f48f30524fe3f2d27694be3464ebac6a40d155e2c92a3ac0a5eff68294ed344edac45612d1cf1784f9f0241df8e17347de0fdf43f611ae96380898800998800998800998800998800998805f02d8242dfbf8316c029b000012d8fc235d4c0f7befa15ec3134f3ff1340008986203c30ec1b48010100060c06d0293b46cc73e063a09126d129844db04fd565e0ea619d8d180beae715d0316e0180ebd16d87b6c61b8043091300b0ff0ecd06b8d96b4d0530e9cfc1300668ef5cc7186a25527010400570360897001006e2781cb866c4a814b2775f8e6212030abc4ac120c604a6acf3300a0c5533ff13c0f4911eab00b2b14b4caef52f3c2cdad2100584f0fb323175abbae15d35ea44778dcc2bb49eddda4965d00884400807b4d03567b960140c244228e9f083da5c0ec678e5a2a993fafa7bda5424dcbe74816e50291870998800998800998800998800998804924128944229148241289442291485754ecd40cdea2d332ea72cfea34bfd21976f1f600f7cf39d58b489e58344c4bc0044cc0044cc0044cc0044cc0044cc0130566eed3871a40be5860da809db09e1b7942d66b9c0dc50b7e77286a0030a3a7d1c3dbdd73fa926c6e6be1a9d4a79de9e79d573995455a3bde284c42811a6aa370383b0a47e007acebc0b1619d856eb8046fa9eee6f628d4f081911b861303befdc9fa2a80723e68c1d7ef641b70bbb47e178b6b3f3ba7d2396942dbc6ceea9e0300fece7cbfb1b3f2044a2801f0bdafc4e6ad3d07c9b7f5c3bdafc466b4c71a3b510bb08d2ff79c89f965a37c74d6497cb7946de0926f9411a517010e53ad8d8172ae01f0074a1a7332f2c52b95cda8d577ae0196572a9bd1977deb1b808177f25f4c4ae5f46efa0fbef628dafde5ef3e5765aeca5c95c1156479f7617411e0ed93db15ece94897d452438b2f3cb72bf211a7ccf6b22ff2fcfb13ac7dbb252ceefbf7fff2f9515997916db79aa66aa070a1220d807348a7cf383873c1b985994f7c2d66b57454b27aecf40120b319e700c7f1c297d2194c14581dc27fb81efc70366d0e7cb77409cfe178f96105e8d6102f2b275e7e04dbbb0153415a99bbbedaaecc0118db7ebcdc8402e2772a78994bfd0a1a4022fdb4034064eb7e052ffd356a7df9520d8853b3225efcd5a1fbfccf9cbe00731d755995b87f72e56466958fca78bf148bdf2f3ef8f3e7bffe6ea5d45c2935574a0f51c6fbe50dac3d78717e52fd44913e4f2fe0c5b1005031fd49fa37ada6f87631beb3813ffdbd9a9a6a6aaa2900533513f2f0ebd4331ebea04e73a1ce030113300113300113300113300113300113300113f0d46851161cb8b47ef7a9e3a8e81ebeb5113fc598aa57cde9ccecc8ccafb294e5df7e3d4eaae596634f0f1d7b9250fb7a5280ffd3632b0b36f8c1e6b0516bad7dffe1b5ea07df7dd8ff6ef5bff55266271f2d3dfee9fc4e4316fef4ece11fc3e8cd7bd8645136fdfb72aed9f82c4abf51a97f5fce35fdcf16777b172ed27a148ad9fa28d4c02814839d2414365cc2a88e512800160a607669b60eccd6510f050ba3d9fa6be10eeeb2de9c3100d00aeeb2de9c7fac94ba30b0f0b7e45cb7b11301fe968428eda1b4d743a3057f4b02684be0b86762c0c4c096b43b2d134ffa61c2018ef4d3cee662ee95ccb62f5b99cf9d3d2c0569efd818004190da79284728e79a310882340f8ba71c13f4a182be61c0cc1e0b263a068fae2cab80833bc142dcc89c94d9a5e8a8bc7b410f6f3f49b70f06d97c7fba7dc00fcedc1cb70f805236d21f2920526080f545a426ebe1cddb117a6b88ef6cfea711df690218dbedeadc453d0c70368fec427226a1211d2d9d3ee7e04cb600550724330cc8268e7907864d1638bdc71b1b0076a1805de001b09bdbf72ee1391c2fffabd788979b60f1727366f99d0ad2ca1ce21ae2e526707d35011cbf7753b3de4d0dc0a92c65c644efd3cdcbc987e696a8f340c0044cc0044cc0044cc0044cc0afa6677b4be11b3d9fe3167978d21e7ed90ee6a5aafc31d5e1ab095cfed1cc03d68aeee17bddc9d5e1b753cd6ab45bf6e3a8998f5156d355b551e43a1ce5b30e2bf97937babb85f6f07a5a0a7ee8cd1963505aeb1e35799babef8b0c7c0f77fe76f3d19a0190decf4ba6f8a6d08f25ee041fc79ce727fcc322a42cf673389f6978941dd978a55ae43a7c743ad390e901f64db9d08fa567554daf1670fa6a6d7e6a4b1370f1fbc39916655b2dca7649b64bb2adceae572ea8876553423665b65d050f1b0318936f008fba72ee41913d3c6f25e6adcc3660c6c8e695ba69d59afe71b18bf4015338608a33c599ba0a8f25ce213947b601ada8eb14dbc32a6a4b15b54b51bb14b581015751b181db6d28b4916f47d8bcb5d9b85a2dadee2d55680f9fe7726a4b13f0a474fb93f5285be9b00694d6efe083c917e937aa2cda52dea6e71b556e8b5fa4abeb8bbfa9decd669576f815a8c38dcf56bef163a009b3fa87570ffa333dc0c664efaa57489b8b50a5bbb7a302d7e15c510c008b6d2edbe9fda27b987330c300092ec741070b0d1cdf69fea277539622ecdf5e31af9ccdb414e923ec66cb1bee03e9bde2af3dfcb19ad4b42460027eee4d6bfd4d9ecf317978e21edea63a4cc0044cc0044cc0044cc0044cc0044cc0044cc08023507b2671784e1ab234e7e4cfb9df99020f9f1765c62d78911e7a9a79aee70175d7f3ace73a605ee27940dd4b3c8f79aee762e861e809c07a02f0dca1070c3dd43dc1bcdad09b22602d20b5e4fbdc2a00875671cb01e8c0aa7cc7f7b9e5901a7200801b09582ebb80ec020369b592dde9f2b06fa4090e99d4b09cc943b50f181330a9b3dd2038545df80672c68ee36b75950494846180564a4e11b0650060213a5a00e86881ac8066c7e868377fad184cc2009e4df44805c8717cadcb0919f4fa3cdce56ab8ef4b01c04861a40770be2f45be1beefbd24797a3cb00700540fa3ec66f12e30cfe64df4474c9c01a4a2811ec3303c03063980120f64f76d9674a400905733db000335da90fba5203e0ccedcac3b714f865e369d55aafe5b4289ed61b6b5ab6ae1a30751e08988009988009988009f81281cf5f9ee490870b045c0fc528ac395e1e2a5e64a1e1510f93f1fba567eb40bd1e8a2c46fc28d453eee12dd9d801acbf25e7bafe96cc43c363e7d65ecc3717f77a3031807fb7651623beb1134d37b0613006d0c10ddb3b0e6e5804372c006378251a442da5a02460dc613e8665cc9417e9f1a040ba7d305848b70fb2d0f000f0c58edb15c8e2c3338c63c417e1a6c5b300f1f3efc59c4970260170aee4cca82da53c09099fc788e776ea81e31ace848a8f979b10c0727bfc7ee97148f86c1f2f3f9a1ee0e78c69797ae999b18dd7349c05e00d8c69f1658562ea396b1efae7bc98a35508606a6911300113300113300113300113300113300113300113300113300113300113300113300113300113300113f05503e6c10290adc21bff27082bb687f78700928201bf30aea5e672706816d8805fe7b6b3c006dc6583c3f94e61ebb098df17003a42770707404768351099cf0b091c5c6701006b01cc48589b2db5d5852dd2fb9eabc4d8ceaaef34fd93e12b1469c6d81858e48bfa87c5be69616190593eb70300986766ca815f76fdf06b12ad1fa6a625011330011330011330011330011330011330011330011330011330011330014fa5ce4cb5d8b7721e940797918b018944229148241289442291482412a930fa3f512cd94308fe3c230000000049454e44ae426082', 'hex'));

    -- El cliente ya vio los avances de sus requerimientos que tienen más de un día: los abrió entre 8 y 32 minutos
    -- después de que se registraran. Los más recientes quedan sin ver, hasta que entre con su cuenta.
    update app.progress_updates p
       set seen_by_client_at = p.created_at + (interval '1 minute' * (8 + (p.id % 5) * 6))
     where p.requirement_id in (ventas, bancos, pdf, balanza)
       and p.created_at < ahora - interval '1 day';

    -- Reporte de avance: cubre desde el inicio hasta hace tres días. Lo posterior queda para generar uno nuevo en vivo.
    corte := ahora - interval '3 days';
    select count(*), count(distinct p.requirement_id) into n_avances, n_reqs
      from app.progress_updates p join app.requirements r on r.id = p.requirement_id
     where r.project_id = boss and p.created_at < corte;
    select count(*) into n_cerrados from app.requirements where project_id = boss and closed_at < corte;
    select count(*) into n_nuevos from app.requirements where project_id = boss and created_at < corte;
    select count(*) into n_riesgos from app.risks k join app.requirements q on q.id = k.requirement_id
     where q.project_id = boss and k.created_at < corte and (k.mitigated_at is null or k.mitigated_at >= corte)
       and (q.closed_at is null or q.closed_at >= corte);
    insert into app.deploy_reports (project_id, name, period_start, period_end, summary, ai_generated,
                                    updates_count, requirements_count, closed_count, open_risks_count,
                                    created_by_id, created_at, updated_at)
    values (boss, 'Despliegue 1.4', null, corte,
            format('En este periodo se registraron %s avances en %s requerimientos.', n_avances, n_reqs)
            || case n_cerrados when 0 then '' when 1 then ' Se cerró 1 requerimiento.' else format(' Se cerraron %s requerimientos.', n_cerrados) end
            || case n_nuevos when 0 then '' when 1 then ' Se registró 1 requerimiento nuevo.' else format(' Se registraron %s requerimientos nuevos.', n_nuevos) end
            || case n_riesgos when 0 then ' No quedan riesgos abiertos.' when 1 then ' Queda 1 riesgo abierto.' else format(' Quedan %s riesgos abiertos.', n_riesgos) end
            || coalesce(E'\n' || (select string_agg(format('- REQ-%s %s: pasó de 0%% a %s%%', lpad(r.id::text, 3, '0'), r.title,
                                         (select p.percent from app.progress_updates p
                                           where p.requirement_id = r.id and p.created_at < corte
                                           order by p.created_at desc, p.id desc limit 1)), E'\n' order by r.id)
                                    from app.requirements r
                                   where r.project_id = boss
                                     and exists (select 1 from app.progress_updates p where p.requirement_id = r.id and p.created_at < corte)), ''),
            false, n_avances, n_reqs, n_cerrados, n_riesgos, tecnico, corte, corte);

    raise notice 'Datos de demo cargados en BOSS: requerimientos en todos los estados, 3 capturas, 2 respuestas del cliente y 1 reporte.';
end
$demo$;
