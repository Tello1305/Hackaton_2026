import { format } from 'date-fns'
import { FileSpreadsheet } from 'lucide-react'
import { useState } from 'react'
import { toast } from 'sonner'
import { Button } from '@/components/ui/button'
import { errorMessage } from '@/lib/api-error'
import { saveBlob } from '@/lib/files'
import { requirementsApi } from '../api'
import type { RequirementFilters } from '../types'

/** Descarga el Excel con los filtros que están aplicados en pantalla. */
export function ExportButton({ filters }: { filters: Omit<RequirementFilters, 'page' | 'size' | 'sort'> }) {
  const [exporting, setExporting] = useState(false)

  const exportExcel = async () => {
    setExporting(true)
    try {
      const blob = await requirementsApi.exportExcel(filters)
      saveBlob(blob, `requerimientos-${format(new Date(), 'yyyy-MM-dd')}.xlsx`)
      toast.success('Excel descargado')
    } catch (error) {
      toast.error(errorMessage(error, 'No se pudo generar el Excel'))
    } finally {
      setExporting(false)
    }
  }

  return (
    <Button variant="secondary" loading={exporting} onClick={exportExcel}>
      {!exporting && <FileSpreadsheet />}
      Exportar a Excel
    </Button>
  )
}
