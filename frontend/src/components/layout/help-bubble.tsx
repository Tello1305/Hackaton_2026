import { MessageCircleQuestion, Sparkles, X } from 'lucide-react'
import { Popover } from 'radix-ui'
import { useState } from 'react'
import { Link, useLocation } from 'react-router'
import { WHATSAPP_BOT_NUMBER } from '@/config/app'
import { cn } from '@/lib/utils'

/** Mensaje con el que se abre la conversación con el bot. */
const GREETING = 'Hola, quiero consultar mis requerimientos'

/** Enlace que abre WhatsApp (app o web) con el chat del bot y el saludo ya escrito. */
function whatsappLink(number: string) {
  return `https://wa.me/${number.replace(/\D/g, '')}?text=${encodeURIComponent(GREETING)}`
}

/**
 * Burbuja flotante de ayuda, abajo a la derecha en todas las pantallas con sesión.
 * Ofrece dos caminos para consultar: el bot de WhatsApp o el asistente de IA del sistema.
 * El número del bot se configura en frontend/.env (VITE_WHATSAPP_BOT_NUMBER).
 */
export function HelpBubble() {
  const [open, setOpen] = useState(false)
  const { pathname } = useLocation()
  // En la pantalla del asistente estorbaría a la caja de escritura del chat
  if (pathname.startsWith('/asistente')) return null

  return (
    <Popover.Root open={open} onOpenChange={setOpen}>
      <Popover.Trigger asChild>
        <button
          type="button"
          aria-label={open ? 'Cerrar la ayuda' : '¿Necesitas ayuda? Consulta por WhatsApp o con la IA'}
          className={cn(
            'fixed right-5 bottom-5 z-40 flex size-14 items-center justify-center rounded-full text-white shadow-lg ring-4 ring-white/60 transition-transform hover:scale-105 focus-visible:outline-none focus-visible:ring-brand sm:right-8 sm:bottom-8 print:hidden',
            open ? 'bg-ink' : 'bg-brand-strong',
          )}
        >
          {open ? <X className="size-6" aria-hidden /> : <MessageCircleQuestion className="size-6" aria-hidden />}
        </button>
      </Popover.Trigger>
      <Popover.Portal>
        <Popover.Content side="top" align="end" sideOffset={12} className="z-50 w-72 animate-fade-in rounded-card bg-raised p-2 shadow-xl ring-1 ring-line">
          <p className="px-3 pt-2 pb-1 font-display text-base font-semibold">¿Tienes una consulta?</p>
          <p className="px-3 pb-2 text-sm text-muted">Pregunta por el avance de tus requerimientos donde prefieras.</p>
          <ul className="space-y-1">
            <li>
              {WHATSAPP_BOT_NUMBER ? (
                <a
                  href={whatsappLink(WHATSAPP_BOT_NUMBER)}
                  target="_blank"
                  rel="noopener noreferrer"
                  onClick={() => setOpen(false)}
                  className="flex items-center gap-3 rounded-control p-3 hover:bg-canvas"
                >
                  <WhatsappIcon />
                  <span>
                    <span className="block text-sm font-medium">Escribir por WhatsApp</span>
                    <span className="block text-xs text-muted">Consulta con el bot desde tu celular</span>
                  </span>
                </a>
              ) : (
                <div className="flex items-center gap-3 rounded-control p-3 opacity-60" aria-disabled="true">
                  <WhatsappIcon />
                  <span>
                    <span className="block text-sm font-medium">Escribir por WhatsApp</span>
                    <span className="block text-xs text-muted">Falta configurar el número del bot</span>
                  </span>
                </div>
              )}
            </li>
            <li>
              <Link to="/asistente" onClick={() => setOpen(false)} className="flex items-center gap-3 rounded-control p-3 hover:bg-canvas">
                <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-brand-strong text-white">
                  <Sparkles className="size-5" aria-hidden />
                </span>
                <span>
                  <span className="block text-sm font-medium">Preguntar a la IA</span>
                  <span className="block text-xs text-muted">El asistente, aquí mismo en el sistema</span>
                </span>
              </Link>
            </li>
          </ul>
        </Popover.Content>
      </Popover.Portal>
    </Popover.Root>
  )
}

/** Logo de WhatsApp en su círculo verde. */
function WhatsappIcon() {
  return (
    <span className="flex size-10 shrink-0 items-center justify-center rounded-full bg-[#25D366] text-white">
      <svg viewBox="0 0 24 24" fill="currentColor" aria-hidden className="size-5">
        <path d="M17.47 14.38c-.3-.15-1.76-.87-2.03-.97-.27-.1-.47-.15-.67.15-.2.3-.77.97-.94 1.17-.17.2-.35.22-.64.07-.3-.15-1.26-.46-2.39-1.47-.88-.79-1.48-1.76-1.65-2.06-.17-.3-.02-.46.13-.61.13-.13.3-.35.45-.52.15-.17.2-.3.3-.5.1-.2.05-.37-.02-.52-.08-.15-.67-1.61-.92-2.21-.24-.58-.49-.5-.67-.51h-.57c-.2 0-.52.07-.79.37-.27.3-1.04 1.02-1.04 2.48 0 1.46 1.07 2.88 1.21 3.08.15.2 2.1 3.2 5.08 4.49.71.31 1.26.49 1.69.63.71.23 1.36.2 1.87.12.57-.09 1.76-.72 2.01-1.41.25-.7.25-1.29.17-1.41-.07-.12-.27-.2-.57-.35M12.05 21.5h-.01a9.4 9.4 0 0 1-4.8-1.31l-.34-.2-3.57.93.95-3.48-.22-.36a9.4 9.4 0 0 1-1.44-5.02c0-5.2 4.23-9.43 9.44-9.43 2.52 0 4.89.98 6.67 2.77a9.37 9.37 0 0 1 2.76 6.67c0 5.2-4.24 9.43-9.44 9.43m8.03-17.46A11.3 11.3 0 0 0 12.05.72C5.8.72.7 5.8.7 12.07c0 2 .52 3.95 1.52 5.67L.6 23.6l6-1.57a11.3 11.3 0 0 0 5.43 1.38h.01c6.25 0 11.34-5.09 11.35-11.35a11.28 11.28 0 0 0-3.31-8.02" />
      </svg>
    </span>
  )
}
