/** Item: la entidad de EJEMPLO. Copia esta carpeta para crear el módulo de tu entidad real. */
export interface Item {
  id: number
  name: string
  description: string | null
  status: string
  createdAt: string
  updatedAt: string
}

export interface ItemInput {
  name: string
  description?: string
  status?: string
}

export interface ItemFilters {
  name?: string
  status?: string
}

/** Estados disponibles y cómo se muestran. */
export const ITEM_STATUSES = [
  { value: 'ACTIVE', label: 'Activo', tone: 'success' },
  { value: 'INACTIVE', label: 'Inactivo', tone: 'neutral' },
] as const

/** Borrador que propone la IA al leer una foto o un PDF. */
export interface ItemDraft {
  name: string | null
  description: string | null
}
