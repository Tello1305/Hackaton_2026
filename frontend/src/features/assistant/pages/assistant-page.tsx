import { useQuery } from '@tanstack/react-query'
import { ArrowUp, MessageSquarePlus, Sparkles, Square } from 'lucide-react'
import { useEffect, useRef, useState, type FormEvent, type KeyboardEvent } from 'react'
import { PageHeader } from '@/components/layout/page-header'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { assistantApi } from '../api'
import { ChatMessage } from '../components/chat-message'
import { useChat } from '../use-chat'

/** Preguntas de ejemplo. Cada una usa una de las consultas del asistente (backend: modules/ai/application/tools). */
const SUGGESTIONS = ['¿Cómo van mis proyectos?', '¿Qué se avanzó esta semana?', '¿Qué riesgos siguen abiertos?', '¿Cómo va REQ-001?']

export function AssistantPage() {
  const { messages, sending, send, stop, reset } = useChat()
  const [draft, setDraft] = useState('')
  const status = useQuery({ queryKey: ['ai-status'], queryFn: assistantApi.status })
  const endOfList = useRef<HTMLDivElement>(null)

  // Mantiene a la vista lo último que se escribió
  useEffect(() => {
    endOfList.current?.scrollIntoView({ block: 'end' })
  }, [messages])

  const submit = (event?: FormEvent) => {
    event?.preventDefault()
    if (!draft.trim() || sending) return
    send(draft)
    setDraft('')
  }

  const onKeyDown = (event: KeyboardEvent<HTMLTextAreaElement>) => {
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault()
      submit()
    }
  }

  return (
    <>
      <PageHeader
        title="Asistente"
        description="Pregunta cómo va cualquier requerimiento, qué se avanzó o qué riesgos hay, con tus propias palabras."
        actions={
          messages.length > 0 && (
            <Button variant="secondary" onClick={reset}>
              <MessageSquarePlus />
              Nueva conversación
            </Button>
          )
        }
      />

      {status.data && !status.data.configured && (
        <Alert tone="warning" title="El asistente todavía no está configurado" className="mb-5">
          {status.data.hint}
        </Alert>
      )}

      <Card className="flex h-[calc(100dvh-15rem)] min-h-96 flex-col p-0">
        <div className="flex-1 overflow-y-auto px-5 py-5" aria-live="polite">
          {messages.length === 0 ? (
            <div className="flex h-full flex-col items-center justify-center text-center">
              <span className="flex size-12 items-center justify-center rounded-full bg-brand-soft text-brand-strong">
                <Sparkles className="size-5" aria-hidden />
              </span>
              <p className="mt-4 font-display text-xl font-semibold">¿Qué quieres saber?</p>
              <p className="mt-1 max-w-md text-sm text-muted">El asistente responde con los datos reales de tus proyectos: requerimientos, avances, riesgos y reportes. Solo consulta; no registra ni cambia nada.</p>
              <ul className="mt-6 flex flex-wrap justify-center gap-2">
                {SUGGESTIONS.map((suggestion) => (
                  <li key={suggestion}>
                    <button type="button" onClick={() => send(suggestion)} className="rounded-full bg-raised px-4 py-2 text-sm ring-1 ring-line hover:bg-canvas">
                      {suggestion}
                    </button>
                  </li>
                ))}
              </ul>
            </div>
          ) : (
            <ul className="mx-auto max-w-3xl space-y-5">
              {messages.map((message, index) => (
                <ChatMessage key={message.id} message={message} streaming={sending && index === messages.length - 1} />
              ))}
            </ul>
          )}
          <div ref={endOfList} />
        </div>

        <form onSubmit={submit} className="border-t border-line p-4">
          <div className="mx-auto flex max-w-3xl items-end gap-2 rounded-3xl bg-raised p-2 pl-4 ring-1 ring-line focus-within:ring-2 focus-within:ring-brand">
            <textarea
              value={draft}
              onChange={(event) => setDraft(event.target.value)}
              onKeyDown={onKeyDown}
              rows={1}
              maxLength={4000}
              aria-label="Mensaje para el asistente"
              placeholder="Escribe tu pregunta"
              className="max-h-40 min-h-10 flex-1 resize-none bg-transparent py-2 text-sm [field-sizing:content] placeholder:text-muted/70 focus:outline-none"
            />
            {sending ? (
              <Button size="icon" variant="secondary" aria-label="Detener la respuesta" onClick={stop}>
                <Square className="fill-current" />
              </Button>
            ) : (
              <Button type="submit" size="icon" variant="brand" aria-label="Enviar mensaje" disabled={!draft.trim()}>
                <ArrowUp />
              </Button>
            )}
          </div>
          <p className="mx-auto mt-2 max-w-3xl px-2 text-xs text-muted">Enter envía el mensaje. Mayús + Enter añade una línea.</p>
        </form>
      </Card>
    </>
  )
}
