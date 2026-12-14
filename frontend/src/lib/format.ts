import { format, formatDistanceToNow } from 'date-fns'
import { es } from 'date-fns/locale'

/**
 * Formatos de fechas y números, para usar igual en todo el sistema.
 * LOCALE define el país: separadores de miles y decimales, y la moneda por defecto.
 */
const LOCALE = 'es-PE'
const CURRENCY = 'PEN'

const numberFormat = new Intl.NumberFormat(LOCALE)
const compactFormat = new Intl.NumberFormat(LOCALE, { notation: 'compact', maximumFractionDigits: 1 })

/** 1234567 -> "1,234,567" */
export function formatNumber(value: number) {
  return numberFormat.format(value)
}

/** 1234567 -> "1.2 M" */
export function formatCompact(value: number) {
  return compactFormat.format(value)
}

/** 1234.5 -> "S/ 1,234.50" (cambia la moneda con el segundo parámetro) */
export function formatCurrency(value: number, currency = CURRENCY) {
  return new Intl.NumberFormat(LOCALE, { style: 'currency', currency }).format(value)
}

/** 0.256 -> "25.6 %" */
export function formatPercent(value: number, digits = 0) {
  return new Intl.NumberFormat(LOCALE, { style: 'percent', maximumFractionDigits: digits }).format(value)
}

/** "2026-12-13T10:00:00Z" -> "13 dic 2026" */
export function formatDate(value: string | Date) {
  return format(new Date(value), 'd MMM yyyy', { locale: es })
}

/** "2026-12-13T10:00:00Z" -> "13 dic 2026, 10:00" */
export function formatDateTime(value: string | Date) {
  return format(new Date(value), 'd MMM yyyy, HH:mm', { locale: es })
}

/** "hace 5 minutos" */
export function formatRelative(value: string | Date) {
  return formatDistanceToNow(new Date(value), { addSuffix: true, locale: es })
}
