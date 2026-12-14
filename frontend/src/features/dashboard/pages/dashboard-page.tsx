import { ClipboardList, Plus } from 'lucide-react'
import { useState } from 'react'
import { Link } from 'react-router'
import { EmptyState } from '@/components/data/empty-state'
import { ErrorState } from '@/components/data/error-state'
import { PageHeader } from '@/components/layout/page-header'
import { Button } from '@/components/ui/button'
import { Card } from '@/components/ui/card'
import { Skeleton } from '@/components/ui/skeleton'
import { useAuth } from '@/features/auth/auth-context'
import { errorMessage } from '@/lib/api-error'
import { RequirementFormDialog } from '@/features/requirements/components/requirement-form-dialog'
import { useDashboard } from '../hooks'
import { ClientDashboard } from '../views/client-dashboard'
import { ManagementDashboard } from '../views/management-dashboard'
import { TeamDashboard } from '../views/team-dashboard'

/**
 * Inicio: un tablero distinto para cada rol, con los mismos datos de fondo.
 *  - Gerencia: indicadores para decidir (estado, riesgos, tiempos, carga del equipo).
 *  - Equipo técnico: lo que hay que atender ahora.
 *  - Cliente: cómo va lo que pidió y qué espera su respuesta.
 */
export function DashboardPage() {
  const { user, hasRole } = useAuth()
  const dashboard = useDashboard()
  const [formOpen, setFormOpen] = useState(false)
  const isClient = hasRole('USER')
  const firstName = user?.name.split(' ')[0] ?? ''

  const header = hasRole('ADMIN')
    ? { title: 'Inicio', description: 'Cómo va BOSS hoy, qué necesita una decisión y cuánto tarda cada entrega.' }
    : isClient
      ? { title: `Hola, ${firstName}`, description: 'Así va lo que pediste.' }
      : { title: `Hola, ${firstName}`, description: 'Lo que hay por atender y cómo va el trabajo.' }

  const newRequirement = (
    <Button onClick={() => setFormOpen(true)}>
      <Plus />
      Nuevo requerimiento
    </Button>
  )

  return (
    <>
      <PageHeader
        title={header.title}
        description={header.description}
        actions={
          isClient ? (
            newRequirement
          ) : (
            <Button asChild variant="secondary">
              <Link to="/requerimientos">
                <ClipboardList />
                Ver requerimientos
              </Link>
            </Button>
          )
        }
      />

      {dashboard.isPending ? (
        <div className="grid gap-5">
          <div className="grid grid-cols-1 gap-5 sm:grid-cols-2 xl:grid-cols-4">
            {Array.from({ length: 4 }, (_, index) => (
              <Skeleton key={index} className="h-36 w-full rounded-card" />
            ))}
          </div>
          <Skeleton className="h-64 w-full rounded-card" />
        </div>
      ) : dashboard.isError ? (
        <Card>
          <ErrorState message={errorMessage(dashboard.error)} onRetry={() => dashboard.refetch()} />
        </Card>
      ) : dashboard.data.total === 0 ? (
        <Card>
          <EmptyState
            icon={ClipboardList}
            title={isClient ? 'Todavía no tienes requerimientos' : 'Todavía no hay requerimientos'}
            description={
              isClient
                ? 'Registra el primero: aquí verás cómo avanza, con sus evidencias, y cuándo espera tu conformidad.'
                : 'Cuando se registre el primero, aquí aparecerán los indicadores.'
            }
            action={newRequirement}
          />
        </Card>
      ) : hasRole('ADMIN') ? (
        <ManagementDashboard data={dashboard.data} />
      ) : isClient ? (
        <ClientDashboard data={dashboard.data} />
      ) : (
        <TeamDashboard data={dashboard.data} />
      )}

      <RequirementFormDialog open={formOpen} onOpenChange={setFormOpen} />
    </>
  )
}
