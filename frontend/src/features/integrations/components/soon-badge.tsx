import { Clock } from 'lucide-react'
import { Badge } from '@/components/ui/badge'

/** Etiqueta de lo que está diseñado pero todavía no se puede activar. */
export function SoonBadge() {
  return (
    <Badge tone="warning">
      <Clock aria-hidden />
      Próximamente
    </Badge>
  )
}
