import { MULTI_PROJECT } from '@/config/app'
import { PRIORITY_LABELS, RISK_LEVEL_LABELS } from '@/features/requirements/types'
import { fileUrl } from '@/lib/files'
import { formatDateTime } from '@/lib/format'
import type { ReportDetail } from './types'

/** "Desde el inicio hasta el 14 dic 2026, 16:05" o "Del 10 dic 2026, 09:00 al 14 dic 2026, 16:05" */
export function formatPeriod(periodStart: string | null, periodEnd: string) {
  return periodStart ? `Del ${formatDateTime(periodStart)} al ${formatDateTime(periodEnd)}` : `Desde el inicio hasta el ${formatDateTime(periodEnd)}`
}

/** "pasó de 40% a 75%" o "se mantiene en 75%" */
export function movement(percentBefore: number, percentAfter: number) {
  return percentBefore === percentAfter ? `se mantiene en ${percentAfter}%` : `pasó de ${percentBefore}% a ${percentAfter}%`
}

/** 1 -> "1 avance", 3 -> "3 avances" */
export function count(amount: number, singular: string, plural: string) {
  return `${amount} ${amount === 1 ? singular : plural}`
}

/** El reporte completo en texto plano, listo para pegar en un correo o en WhatsApp. */
export function reportToText(report: ReportDetail) {
  const title = MULTI_PROJECT && report.project ? `${report.project.name}: ${report.name}` : report.name
  const lines: string[] = [title, formatPeriod(report.periodStart, report.periodEnd), '', report.summary]

  if (report.progress.length > 0) {
    lines.push('', 'AVANCE POR REQUERIMIENTO')
    for (const item of report.progress) {
      lines.push('', `${item.code} ${item.title}: ${movement(item.percentBefore, item.percentAfter)}`)
      for (const update of item.updates) {
        lines.push(`- ${formatDateTime(update.createdAt)}, ${update.author.name} (${update.percent}%): ${update.description}`)
        for (const evidence of update.evidences) lines.push(`  Evidencia: ${fileUrl(evidence.url)}`)
      }
    }
  }
  if (report.closed.length > 0) {
    lines.push('', 'CERRADOS EN ESTE PERIODO')
    for (const item of report.closed) {
      lines.push(`- ${item.code} ${item.title}, cerrado con ${item.progress}% el ${formatDateTime(item.closedAt)}${item.closureNote ? `. ${item.closureNote}` : ''}`)
    }
  }
  if (report.openRisks.length > 0) {
    lines.push('', 'RIESGOS ABIERTOS')
    for (const risk of report.openRisks) {
      lines.push(`- ${risk.code} ${risk.title} (nivel ${RISK_LEVEL_LABELS[risk.level].toLowerCase()}): ${risk.description}${risk.mitigation ? ` Plan: ${risk.mitigation}` : ''}`)
    }
  }
  if (report.created.length > 0) {
    lines.push('', 'REQUERIMIENTOS NUEVOS')
    for (const item of report.created) {
      lines.push(`- ${item.code} ${item.title} (prioridad ${PRIORITY_LABELS[item.priority].toLowerCase()}), pedido por ${item.createdBy.name}`)
    }
  }
  return lines.join('\n')
}
