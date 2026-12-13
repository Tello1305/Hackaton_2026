import { useQueryClient } from '@tanstack/react-query'
import { useCallback, useRef, useState } from 'react'
import { errorMessage } from '@/lib/api-error'
import { assistantApi } from './api'

export interface ChatMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
  /** Mensaje de error si la respuesta falló. */
  error?: string
}

/**
 * Estado de una conversación con el asistente.
 *   const { messages, sending, send, stop, reset } = useChat()
 */
export function useChat() {
  const queryClient = useQueryClient()
  const [messages, setMessages] = useState<ChatMessage[]>([])
  const [sending, setSending] = useState(false)
  const conversationId = useRef<string | null>(null)
  const abort = useRef<AbortController | null>(null)
  const nextId = useRef(1)

  const send = useCallback(
    async (text: string) => {
      const message = text.trim()
      if (!message || sending) return

      const replyId = nextId.current + 1
      setMessages((current) => [...current, { id: nextId.current, role: 'user', content: message }, { id: replyId, role: 'assistant', content: '' }])
      nextId.current += 2
      setSending(true)

      const patchReply = (patch: (reply: ChatMessage) => ChatMessage) => setMessages((current) => current.map((item) => (item.id === replyId ? patch(item) : item)))

      const controller = new AbortController()
      abort.current = controller
      try {
        await assistantApi.streamChat(
          message,
          conversationId.current,
          {
            onStart: (id) => (conversationId.current = id),
            onToken: (token) => patchReply((reply) => ({ ...reply, content: reply.content + token })),
          },
          controller.signal,
        )
      } catch (error) {
        if (!controller.signal.aborted) patchReply((reply) => ({ ...reply, error: errorMessage(error) }))
      } finally {
        setSending(false)
        abort.current = null
        // El asistente pudo crear o cambiar datos: se refrescan las listas del sistema
        queryClient.invalidateQueries({ queryKey: ['items'] })
      }
    },
    [sending, queryClient],
  )

  /** Detiene la respuesta en curso. */
  const stop = useCallback(() => abort.current?.abort(), [])

  /** Empieza una conversación nueva (el asistente olvida la anterior). */
  const reset = useCallback(() => {
    abort.current?.abort()
    if (conversationId.current) assistantApi.clear(conversationId.current).catch(() => undefined)
    conversationId.current = null
    setMessages([])
  }, [])

  return { messages, sending, send, stop, reset }
}
