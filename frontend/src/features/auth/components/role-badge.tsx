import { Badge, type BadgeTone } from '@/components/ui/badge'
import { ROLE_LABELS, type Role } from '../types'

const tones: Record<Role, BadgeTone> = { ADMIN: 'brand', SUPERVISOR: 'info', USER: 'neutral' }

/** Etiqueta con el nombre del rol. */
export function RoleBadge({ role }: { role: Role }) {
  return <Badge tone={tones[role]}>{ROLE_LABELS[role]}</Badge>
}
