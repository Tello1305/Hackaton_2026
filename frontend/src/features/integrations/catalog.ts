import { Bell, GitBranch, Mail, MessageCircle, Webhook, type LucideIcon } from 'lucide-react'

/**
 * Estado de cada integración.
 * - soon: diseñada, todavía no se puede activar (se muestra como "Próximamente").
 * - available: se puede configurar y usar.
 */
export type IntegrationStatus = 'soon' | 'available'

export type IntegrationCategory = 'code' | 'notifications'

export interface Integration {
  id: string
  name: string
  description: string
  category: IntegrationCategory
  status: IntegrationStatus
  /** Icono genérico. GitHub usa su propio logo (components/github-logo.tsx). */
  icon: LucideIcon
  /** Qué hará, en frases cortas, para la tarjeta. */
  highlights: string[]
}

export const CATEGORY_LABELS: Record<IntegrationCategory, { title: string; description: string }> = {
  code: {
    title: 'Código y despliegues',
    description: 'Que el trabajo del repositorio llegue solo al historial de cada requerimiento. GitHub es el primero, no el único.',
  },
  notifications: {
    title: 'Notificaciones',
    description: 'Avisar a cada persona cuando hay un avance, un riesgo o un cierre que le importa, sin que tenga que entrar a mirar.',
  },
}

/**
 * CATÁLOGO DE INTEGRACIONES
 * Hoy todas están en preparación: la pantalla muestra cómo funcionarán, pero no conecta nada.
 * Para habilitar una, cambia su status a 'available' y añade su configuración real (backend + pantalla).
 */
export const INTEGRATIONS: Integration[] = [
  {
    id: 'github',
    name: 'GitHub',
    description: 'Vincula un repositorio: los pull requests, commits y releases que mencionen un requerimiento se registran como avances.',
    category: 'code',
    status: 'soon',
    icon: GitBranch,
    highlights: ['PR fusionado → avance con evidencia', 'Release → despliegue y reporte', 'Commits en el historial'],
  },
  {
    id: 'gitlab',
    name: 'GitLab',
    description: 'Lo mismo que GitHub para equipos que trabajan en GitLab: merge requests, pipelines y releases.',
    category: 'code',
    status: 'soon',
    icon: GitBranch,
    highlights: ['Merge requests', 'Pipelines'],
  },
  {
    id: 'bitbucket',
    name: 'Bitbucket',
    description: 'Para repositorios en Bitbucket o Azure DevOps: los pull requests fusionados se registran como avances.',
    category: 'code',
    status: 'soon',
    icon: GitBranch,
    highlights: ['Pull requests', 'Despliegues'],
  },
  {
    id: 'deploy-webhook',
    name: 'Webhook de despliegue',
    description: 'Para cualquier otra herramienta (Jenkins, Vercel, Render, un script propio): una dirección que, al recibir un aviso de despliegue, lo registra.',
    category: 'code',
    status: 'soon',
    icon: Webhook,
    highlights: ['Cualquier CI/CD', 'Sin depender de un proveedor'],
  },
  {
    id: 'email',
    name: 'Correo electrónico',
    description: 'Un correo al cliente cuando su requerimiento avanza o se cierra, y un resumen semanal para la gerencia.',
    category: 'notifications',
    status: 'soon',
    icon: Mail,
    highlights: ['Avances y cierres', 'Resumen semanal'],
  },
  {
    id: 'whatsapp',
    name: 'Avisos por WhatsApp',
    description: 'El bot ya responde consultas. El siguiente paso: que escriba él primero cuando hay un avance o un riesgo nuevo.',
    category: 'notifications',
    status: 'soon',
    icon: MessageCircle,
    highlights: ['Usa el bot de n8n', 'Al número de cada persona'],
  },
  {
    id: 'in-app',
    name: 'Avisos en el sistema',
    description: 'Una campana con lo nuevo desde la última visita: avances, riesgos abiertos y requerimientos devueltos.',
    category: 'notifications',
    status: 'soon',
    icon: Bell,
    highlights: ['Sin salir de BOSS', 'Marcar como leído'],
  },
]

