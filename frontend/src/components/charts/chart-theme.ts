/**
 * Colores de las series de los gráficos, en ORDEN FIJO.
 * La primera serie siempre es azul, la segunda naranja, etc. No los reordenes:
 * este orden está validado para que personas con daltonismo distingan series vecinas.
 * Si necesitas más de 8 series, agrupa las menores en "Otros".
 */
export const SERIES_COLORS = [
  'var(--color-chart-1)',
  'var(--color-chart-2)',
  'var(--color-chart-3)',
  'var(--color-chart-4)',
  'var(--color-chart-5)',
  'var(--color-chart-6)',
  'var(--color-chart-7)',
  'var(--color-chart-8)',
]

export function seriesColor(index: number) {
  return SERIES_COLORS[index % SERIES_COLORS.length]
}

/** Una serie de datos de un gráfico: qué campo leer y cómo llamarlo en la leyenda. */
export interface ChartSeries {
  /** Nombre del campo en los datos, por ejemplo "ventas". */
  key: string
  /** Nombre visible, por ejemplo "Ventas". */
  label: string
}

/** Estilo común de ejes y rejilla: discretos, para que destaquen los datos. */
export const AXIS_TICK = { fill: 'var(--color-muted)', fontSize: 12 }
export const GRID_STROKE = 'var(--color-line)'
