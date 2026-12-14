import { api } from '@/lib/api'
import type { Item, ItemDraft, ItemFilters, ItemInput } from './types'

/** Llamadas al backend sobre Items. */
export const itemsApi = {
  list: (filters: ItemFilters) => api.get<Item[]>('/items', filters),
  create: (input: ItemInput) => api.post<Item>('/items', input),
  update: (id: number, input: ItemInput) => api.put<Item>(`/items/${id}`, input),
  remove: (id: number) => api.delete(`/items/${id}`),
  /** Envía una foto o PDF a la IA y recibe un borrador para rellenar el formulario. */
  extractFromFile: (file: File) => {
    const form = new FormData()
    form.append('file', file)
    return api.upload<ItemDraft>('/ai/extract/item', form)
  },
}
