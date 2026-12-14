/**
 * Datos generales de la aplicación.
 * Cambia aquí el nombre del sistema: se actualiza en el menú, el login y el título.
 */
export const APP_NAME = 'BOSS'
export const APP_TAGLINE = 'El avance de cada requerimiento de BOSS, a la vista'

/** Dirección del backend. Se configura en el archivo .env (VITE_API_URL). */
export const API_URL = import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api'

/**
 * ¿Se muestran los proyectos en pantalla?
 * Hoy el sistema es solo para BOSS: hay un único proyecto y nadie necesita verlo ni elegirlo.
 * El backend ya trabaja por proyectos; para destaparlos basta con poner VITE_MULTI_PROJECT=true en frontend/.env
 * (aparecen la pantalla Proyectos, el filtro por proyecto y el nombre del proyecto en cada sitio).
 */
export const MULTI_PROJECT = import.meta.env.VITE_MULTI_PROJECT === 'true'

/**
 * Número de WhatsApp del bot de consultas (n8n), con código de país. Ejemplo: 51987654321
 * Se configura en frontend/.env (VITE_WHATSAPP_BOT_NUMBER). Sin él, la opción de WhatsApp de la burbuja de ayuda queda desactivada.
 */
export const WHATSAPP_BOT_NUMBER: string = import.meta.env.VITE_WHATSAPP_BOT_NUMBER ?? ''
