import { CircleAlert, Sparkles } from 'lucide-react'
import Markdown from 'react-markdown'
import remarkGfm from 'remark-gfm'
import type { ChatMessage as Message } from '../use-chat'

/** Un mensaje de la conversación. Las respuestas del asistente se muestran con formato (listas, tablas, negritas). */
export function ChatMessage({ message, streaming }: { message: Message; streaming: boolean }) {
  if (message.role === 'user') {
    return (
      <li className="flex justify-end">
        <p className="max-w-[85%] rounded-2xl rounded-br-md bg-ink px-4 py-2.5 text-sm whitespace-pre-wrap text-white">{message.content}</p>
      </li>
    )
  }

  return (
    <li className="flex gap-3">
      <span className="mt-0.5 flex size-8 shrink-0 items-center justify-center rounded-full bg-brand-soft text-brand-strong">
        <Sparkles className="size-4" aria-hidden />
      </span>
      <div className="min-w-0 max-w-[85%] flex-1">
        {message.error ? (
          <p role="alert" className="flex items-start gap-2 rounded-2xl rounded-tl-md bg-danger-soft px-4 py-2.5 text-sm">
            <CircleAlert className="mt-0.5 size-4 shrink-0 text-danger" aria-hidden />
            {message.error}
          </p>
        ) : message.content === '' ? (
          <p className="py-2 text-sm text-muted">
            Pensando
            <span className="animate-blink">…</span>
          </p>
        ) : (
          <div className="assistant-text rounded-2xl rounded-tl-md bg-raised px-4 py-2.5 text-sm ring-1 ring-line">
            <Markdown remarkPlugins={[remarkGfm]}>{message.content}</Markdown>
            {streaming && <span className="ml-0.5 inline-block h-4 w-0.5 animate-blink bg-ink align-text-bottom" aria-hidden />}
          </div>
        )}
      </div>
    </li>
  )
}
