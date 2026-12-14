/**
 * Muestra el resumen de un reporte. El texto llega plano: los párrafos van separados por saltos de línea
 * y las líneas que empiezan con "- " se dibujan como una lista.
 */
export function SummaryText({ text }: { text: string }) {
  const blocks: ({ kind: 'paragraph'; text: string } | { kind: 'list'; items: string[] })[] = []
  for (const raw of text.split('\n')) {
    const line = raw.trim()
    if (line === '') continue
    const bullet = /^[-•*]\s+(.*)$/.exec(line)
    const last = blocks[blocks.length - 1]
    if (bullet) {
      if (last?.kind === 'list') last.items.push(bullet[1])
      else blocks.push({ kind: 'list', items: [bullet[1]] })
    } else {
      blocks.push({ kind: 'paragraph', text: line })
    }
  }

  return (
    <div className="max-w-prose space-y-3 text-lg leading-relaxed">
      {blocks.map((block, index) =>
        block.kind === 'paragraph' ? (
          <p key={index}>{block.text}</p>
        ) : (
          <ul key={index} className="list-disc space-y-1.5 pl-5 text-base marker:text-brand">
            {block.items.map((item, position) => (
              <li key={position}>{item}</li>
            ))}
          </ul>
        ),
      )}
    </div>
  )
}
