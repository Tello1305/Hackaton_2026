import { zodResolver } from '@hookform/resolvers/zod'
import { useQuery } from '@tanstack/react-query'
import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Checkbox } from '@/components/ui/checkbox'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { Skeleton } from '@/components/ui/skeleton'
import { Switch } from '@/components/ui/switch'
import { RoleBadge } from '@/features/auth/components/role-badge'
import { usersApi } from '@/features/users/api'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { useProjectMutations } from '../hooks'
import type { Project } from '../types'

const schema = z.object({
  name: z.string().trim().min(1, 'Escribe el nombre del proyecto').max(150, 'Usa 150 caracteres como máximo'),
  client: z.string().max(150, 'Usa 150 caracteres como máximo'),
  description: z.string().max(1000, 'Usa 1000 caracteres como máximo'),
  archived: z.boolean(),
  memberIds: z.array(z.number()),
})
type FormValues = z.infer<typeof schema>

interface ProjectFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Proyecto a editar. Si no se pasa, el formulario crea uno nuevo. */
  project?: Project
}

/** Alta y edición de un proyecto, con sus miembros. Solo la usa la gerencia. */
export function ProjectFormDialog({ open, onOpenChange, project }: ProjectFormDialogProps) {
  const { create, update } = useProjectMutations()
  const isEditing = project !== undefined
  // Las personas entre las que elegir. Solo se piden con la ventana abierta.
  const users = useQuery({ queryKey: ['users', 'for-projects'], queryFn: () => usersApi.list({ size: 200, sort: 'name,asc' }), enabled: open })

  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  useEffect(() => {
    if (open) {
      reset({
        name: project?.name ?? '',
        client: project?.client ?? '',
        description: project?.description ?? '',
        archived: project?.status === 'ARCHIVED',
        memberIds: project?.members.map((member) => member.id) ?? [],
      })
    }
  }, [open, project, reset])

  const onSubmit = handleSubmit(async (input) => {
    try {
      if (isEditing) {
        await update.mutateAsync({ id: project.id, input })
        toast.success('Proyecto actualizado')
      } else {
        await create.mutateAsync(input)
        toast.success('Proyecto creado')
      }
      onOpenChange(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  // La gerencia ve todos los proyectos sin ser miembro: no hace falta marcarla
  const candidates = users.data?.content.filter((user) => user.role !== 'ADMIN') ?? []

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      size="lg"
      title={isEditing ? 'Editar proyecto' : 'Nuevo proyecto'}
      description={isEditing ? undefined : 'Un proyecto agrupa los requerimientos de un sistema y decide quién puede verlos.'}
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="project-form" loading={isSubmitting}>
            {isEditing ? 'Guardar cambios' : 'Crear proyecto'}
          </Button>
        </>
      }
    >
      <form id="project-form" onSubmit={onSubmit} noValidate className="space-y-4 pb-2">
        <div className="grid gap-4 sm:grid-cols-2">
          <FormField label="Nombre" error={errors.name?.message}>
            <Input autoComplete="off" placeholder="BOSS" {...register('name')} />
          </FormField>
          <FormField label="Cliente" error={errors.client?.message} hint="Opcional. La empresa para la que se construye.">
            <Input autoComplete="off" placeholder="IBR" {...register('client')} />
          </FormField>
        </div>
        <FormField label="Descripción" error={errors.description?.message} hint="Opcional.">
          <Textarea rows={2} {...register('description')} />
        </FormField>

        <fieldset>
          <legend className="text-sm font-medium">Miembros</legend>
          <p className="mt-0.5 text-sm text-muted">Quién puede ver este proyecto. La gerencia ve todos los proyectos siempre.</p>
          <div className="mt-2 max-h-56 overflow-y-auto rounded-control bg-canvas p-1.5">
            {users.isPending ? (
              <Skeleton className="h-24 w-full" />
            ) : users.isError ? (
              <p className="px-2.5 py-2 text-sm text-danger">{errorMessage(users.error)}</p>
            ) : candidates.length === 0 ? (
              <p className="px-2.5 py-2 text-sm text-muted">Todavía no hay cuentas de cliente ni del equipo técnico. Créalas en la pantalla Usuarios.</p>
            ) : (
              <Controller
                control={control}
                name="memberIds"
                render={({ field }) => (
                  <ul>
                    {candidates.map((user) => (
                      <li key={user.id}>
                        <label className="flex cursor-pointer items-center gap-3 rounded-control px-2.5 py-2 hover:bg-surface">
                          <Checkbox
                            checked={field.value?.includes(user.id) ?? false}
                            onCheckedChange={(checked) =>
                              field.onChange(checked === true ? [...(field.value ?? []), user.id] : (field.value ?? []).filter((id) => id !== user.id))
                            }
                          />
                          <span className="min-w-0 flex-1 truncate text-sm">
                            {user.name}
                            {!user.active && <span className="text-muted"> (cuenta inactiva)</span>}
                          </span>
                          <RoleBadge role={user.role} />
                        </label>
                      </li>
                    ))}
                  </ul>
                )}
              />
            )}
          </div>
        </fieldset>

        {isEditing && (
          <Controller
            control={control}
            name="archived"
            render={({ field }) => (
              <label className="flex items-center justify-between gap-4 rounded-control bg-canvas px-4 py-3">
                <span>
                  <span className="block text-sm font-medium">Proyecto archivado</span>
                  <span className="block text-sm text-muted">Se sigue pudiendo consultar, pero ya no admite requerimientos nuevos.</span>
                </span>
                <Switch checked={field.value} onCheckedChange={field.onChange} />
              </label>
            )}
          />
        )}
      </form>
    </Dialog>
  )
}
