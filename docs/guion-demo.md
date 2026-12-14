# Guion del pitch y de la demo

Para presentar BOSS ante el jurado del 1.er Hackathon de Sistemas UAI 2026. Está pensado para **unos 10 minutos**:
4 de diapositivas, 5 de demo y 1 de cierre. Si el tiempo asignado es otro, la sección
[Si hay menos tiempo](#si-hay-menos-tiempo) dice qué recortar.

El texto que se dice en cada diapositiva está en las notas del orador de la presentación. Este documento cubre lo
que no cabe ahí: la preparación, la demo paso a paso y qué hacer si algo falla.

## La idea que debe quedar

> Hoy el reporte completo llega a IBR entre 1 y 4 días después de cada despliegue. En BOSS el avance se registra una
> sola vez, en el mismo lugar donde el cliente lo ve.

Todo lo demás (tablero, IA, WhatsApp) apoya esa frase. Si el jurado se queda con una sola cosa, que sea esa.

## Reparto

| Quién | Qué hace |
|---|---|
| Presentador | Habla y pasa las diapositivas. No toca el sistema |
| Operador | Maneja las tres sesiones del sistema durante la demo |
| Apoyo | Tiene el teléfono con WhatsApp y el plan B abierto |

Si son dos, el presentador también lleva el teléfono.

## Antes de subir (15 minutos)

1. **Sistema arriba y al día.** `git pull origin main`, backend con el perfil `supabase` y frontend con `npm run dev`.
   Entrar una vez con cada cuenta para confirmar que funciona.
2. **Tres sesiones abiertas**, cada una en una ventana distinta para que no se pisen:
   - Ventana normal: la cuenta de **cliente** (Lucía Ramos, IBR).
   - Ventana de incógnito: la cuenta de **equipo técnico** (Diego Paredes).
   - Otro navegador: la cuenta de **gerencia**.
   Poner la del cliente y la del técnico lado a lado: el momento clave de la demo es ver las dos a la vez.
3. **Archivos a mano en el escritorio:** una captura para el "antes" (`antes.png`) y otra para la evidencia
   (`despues.png`). Si se va a mostrar la evidencia por enlace, tener la dirección copiada.
4. **Excel instalado** en la máquina de la demo, para abrir el archivo exportado.
5. **IA:** `ANTHROPIC_API_KEY` en `backend/.env`. Generar un reporte y pulsar "Redactar con IA" una vez antes de
   subir: si responde, ya queda uno de respaldo.
6. **WhatsApp:** el número del teléfono de la demo registrado en la cuenta de cliente (pantalla Usuarios), y el flujo
   de n8n activo. Enviar un "hola" de prueba.
7. **Limpiar los ensayos.** Con la cuenta de gerencia, eliminar el requerimiento creado en el ensayo, para que la demo
   empiece igual que la ensayaron.
8. **Zoom del navegador al 125 %**, y notificaciones del equipo apagadas.

## Las diapositivas (4 minutos)

| # | Diapositiva | Tiempo | Qué debe quedar |
|---|---|---|---|
| 1 | Portada | 0:15 | Quiénes somos |
| 2 | El problema | 0:40 | De 1 a 4 días, y que redactar solo toma 20 minutos |
| 3 | La idea | 0:20 | Quitamos el paso de reportar |
| 4 | Del pedido a la conformidad | 0:40 | Cinco pasos, todo unido al requerimiento |
| 5 | Tres personas, tres pantallas | 0:30 | Cada rol ve lo suyo |
| 6 | Gerencia decide con datos del día | 0:30 | El tablero y el mapa de calor en vivo |
| 7 | Lo que pidió el reto | 0:25 | Los cinco requisitos y Java |
| 8 | Más allá de lo obligatorio | 0:25 | Conformidad, reporte con IA, WhatsApp |
| 9 | Con qué está construido | 0:15 | Java 21, Spring Boot, 102 pruebas |
| 10 | Lo que verán en la demo | 0:10 | Pasamos al sistema |

## La demo (5 minutos)

Sigue los cinco criterios de aceptación del reto, en orden. El presentador nombra cada criterio en voz alta al
empezarlo: así el jurado puede marcarlo.

### CA01. Crear un requerimiento y registrar evidencia (1:15)

1. **Cliente:** Requerimientos > "Nuevo requerimiento".
   - Título: `El ticket de venta sale sin el RUC del cliente`
   - Descripción: `Al imprimir una boleta con RUC, el dato sale vacío.`
   - Prioridad: Alta. Adjuntar `antes.png`. "Registrar requerimiento".
2. **Técnico:** abrir ese requerimiento. Se ve la tarjeta "Adjuntos del pedido" con la captura del cliente.
3. **Técnico:** en "Registrar avance": `Corregido el RUC en el ticket. Falta probarlo en tienda.`, mover el avance
   a 60 %, adjuntar `despues.png` (o pegar el enlace en "Evidencia por enlace"). "Registrar avance".

> "Criterio uno. El cliente pide y adjunta cómo está hoy. El equipo responde con el avance y su evidencia. Texto,
> imagen, video o un enlace."

### CA02. Consultar el porcentaje de avance (0:30)

1. Señalar la ventana del **cliente**, sin tocarla. En menos de 15 segundos el requerimiento pasa a 60 % y aparece
   el avance con su evidencia.

> "Criterio dos. Nadie recargó la página ni envió un correo. Esto es lo que hoy tarda de uno a cuatro días."

Es el momento más importante de la demo: hacer una pausa y dejar que se vea.

### CA03. Riesgos y cierre (1:00)

1. **Técnico:** "Registrar riesgo": `Falta validar con la impresora de la tienda piloto`, nivel Medio, con su plan.
2. **Técnico:** "Cerrar requerimiento", con la nota `Listo para que IBR lo pruebe`.
3. **Cliente:** aparece el aviso "Este requerimiento espera tu conformidad". Pulsar "Dar conformidad".

> "Criterio tres. El riesgo queda registrado con su plan. El equipo cierra, y el cliente da su conformidad aquí
> mismo. Si no estuviera conforme, lo devuelve diciendo qué falta."

### CA04. Filtrar por fecha (0:30)

1. **Gerencia:** Seguimiento. Elegir el rango de hoy: quedan solo los avances de hoy.
2. Cambiar a los últimos 7 días para que se vea que la lista cambia.

> "Criterio cuatro. Solo los registros del rango de fechas."

### CA05. Exportar a Excel (0:30)

1. **Gerencia:** Requerimientos > "Exportar a Excel". Abrir el archivo.
2. Mostrar la hoja Resumen y la hoja Avances, con el enlace a cada evidencia.

> "Criterio cinco. El mismo seguimiento, con los mismos filtros de la pantalla, abierto en Excel."

### Lo que añadimos (1:15)

1. **Gerencia:** Inicio. Señalar los indicadores de arriba, "Necesita atención" y el mapa de calor.
2. **Gerencia:** Reportes > "Generar reporte" > "Redactar con IA" > "Imprimir". Mostrar el documento.
3. **Teléfono:** enviar por WhatsApp `¿Cómo va mi requerimiento del ticket?` y mostrar la respuesta.

> "El tablero le dice a gerencia qué necesita una decisión hoy. El reporte de despliegue se arma solo: el sistema
> reúne los hechos y la IA solo redacta el resumen. Y el cliente puede preguntar por WhatsApp sin entrar al sistema."

Volver a la presentación para el cierre (diapositiva 11).

## Si algo falla

| Qué falla | Qué hacer | Qué decir |
|---|---|---|
| La pantalla del cliente no cambia sola | Esperar 15 segundos; si no, recargar | "Se actualiza cada 15 segundos" |
| "Redactar con IA" no responde | Mostrar el reporte generado antes de subir | "El reporte se genera igual, con un resumen automático, si la IA no está disponible" |
| El bot de WhatsApp no responde | Abrir el Asistente dentro del sistema y hacer la misma pregunta | "La misma consulta está dentro del sistema" |
| No abre el Excel | Mostrar el archivo descargado y pasar a lo siguiente | No detenerse |
| Se cae el internet | Mostrar las capturas de la presentación (diapositiva 6) | "Les mostramos el flujo con capturas" |
| No se puede entrar con una cuenta | Usar la de gerencia, que ve todo | No detenerse |

Regla general: si algo tarda más de 10 segundos, se nombra el plan B y se sigue. No depurar en vivo.

## Preguntas que pueden hacer

- **¿Cómo miden el tiempo hasta que el cliente ve un avance?** Desde que se registra el avance hasta que una cuenta
  de cliente abre el requerimiento o el seguimiento. No medimos el despliegue ni enviamos avisos todavía; ese es el
  siguiente paso. Las cifras que se ven hoy salen de datos de demostración.
- **¿Un cliente puede ver lo de otro?** No. La regla está en el backend y también en la base de datos que consulta
  el bot: cada cliente ve solo lo que registró.
- **¿Dónde se guardan las imágenes y los videos?** En la base de datos, hasta 25 MB por archivo. Para volúmenes
  mayores, el siguiente paso sería un almacenamiento de archivos.
- **¿Qué pasa si la IA se equivoca?** La IA solo redacta el resumen. Las cifras, los porcentajes y el detalle salen
  de la base de datos, no de la IA.
- **¿Y si la IA no está disponible?** El reporte se genera con un resumen automático y el resto del sistema no
  depende de ella.
- **¿Sirve para más proyectos que BOSS?** Sí: el sistema ya maneja proyectos y miembros. Para el reto lo dejamos
  enfocado en BOSS.
- **¿Qué falta?** Avisar al cliente apenas hay un avance y registrar avances automáticamente desde cada despliegue.

## Si hay menos tiempo

- **7 minutos:** quitar las diapositivas 5 y 9, y en la demo dejar solo un extra (el tablero).
- **5 minutos:** diapositivas 1, 2, 3 y 7; demo de CA01, CA02 y CA05; cierre.
- **3 minutos:** diapositivas 2 y 3, y la demo de CA01 y CA02. Lo demás, en las preguntas.
