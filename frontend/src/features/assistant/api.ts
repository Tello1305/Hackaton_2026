import { API_URL } from '@/config/app'
import { api, SESSION_EXPIRED_EVENT } from '@/lib/api'
import { ApiError } from '@/lib/api-error'
import { tokenStorage } from '@/lib/token-storage'

export interface AiStatus {
  provider: string
  model: string
  /** false cuando falta la clave de la IA en el backend. */
  configured: boolean
  hint: string | null
}

interface StreamHandlers {
  /** Identificador de la conversación (para que el asistente recuerde lo anterior). */
  onStart: (conversationId: string) => void
  /** Llega muchas veces: cada trozo de texto que la IA va escribiendo. */
  onToken: (text: string) => void
}

export const assistantApi = {
  status: () => api.get<AiStatus>('/ai/status'),
  clear: (conversationId: string) => api.delete(`/ai/chat/${conversationId}`),

  /**
   * Envía un mensaje y recibe la respuesta por partes (Server-Sent Events).
   * Se usa fetch en lugar de axios porque axios no entrega la respuesta mientras llega.
   */
  async streamChat(message: string, conversationId: string | null, handlers: StreamHandlers, signal: AbortSignal) {
    let response: Response
    try {
      response = await fetch(`${API_URL}/ai/chat/stream`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json', Authorization: `Bearer ${tokenStorage.get() ?? ''}` },
        body: JSON.stringify({ message, conversationId }),
        signal,
      })
    } catch (error) {
      if (signal.aborted) throw error
      throw new ApiError('No se pudo conectar con el servidor. Comprueba que el backend esté encendido', 0)
    }

    if (!response.ok || !response.body) {
      if (response.status === 401) {
        tokenStorage.clear()
        window.dispatchEvent(new Event(SESSION_EXPIRED_EVENT))
      }
      const body = (await response.json().catch(() => null)) as { message?: string } | null
      throw new ApiError(body?.message ?? 'El asistente no pudo responder', response.status)
    }

    const reader = response.body.pipeThrough(new TextDecoderStream()).getReader()
    let buffer = ''
    while (true) {
      const { value, done } = await reader.read()
      if (done) break
      buffer += value
      // Cada evento termina con una línea en blanco
      const events = buffer.split('\n\n')
      buffer = events.pop() ?? ''
      for (const raw of events) {
        const name = /^event:\s*(.*)$/m.exec(raw)?.[1]
        const data = /^data:\s*(.*)$/m.exec(raw)?.[1]
        if (!name || !data) continue
        const payload = JSON.parse(data) as { conversationId?: string; text?: string; message?: string }
        if (name === 'start' && payload.conversationId) handlers.onStart(payload.conversationId)
        if (name === 'token' && payload.text) handlers.onToken(payload.text)
        if (name === 'error') throw new ApiError(payload.message ?? 'El asistente no pudo responder', 503)
      }
    }
  },
}
