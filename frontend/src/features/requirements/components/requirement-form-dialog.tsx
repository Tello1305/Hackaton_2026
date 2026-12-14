import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { MULTI_PROJECT } from '@/config/app'
import { useProjects } from '@/features/projects/hooks'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import { PRIORITIES, PRIORITY_LABELS, type RequirementDetail } from '../types'
import { FilePicker } from './file-picker'

const schema = z.object({
  projectId: z.string().min(1, 'Elige un proyecto'),
  title: z.string().trim().min(1, 'Escribe un título').max(150, 'Usa 150 caracteres como máximo'),
  description: z.string().max(4000, 'Usa 4000 caracteres como máximo'),
  priority: z.enum(PRIORITIES),
})
type FormValues = z.infer<typeof schema>

const priorityOptions = PRIORITIES.map((priority) => ({ value: priority, label: PRIORITY_LABELS[priority] }))

interface RequirementFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Requerimiento a editar. Si no se pasa, el formulario registra uno nuevo. */
  requirement?: Pick<RequirementDetail, 'id' | 'title' | 'description' | 'priority' | 'project'>
  /** Al registrar uno nuevo: proyecto que aparece ya elegido (por ejemplo, el del filtro de la lista). */
  defaultProjectId?: number
  /** Se llama al registrar uno nuevo, con el requerimiento ya guardado. */
  onCreated?: (created: RequirementDetail) => void
}

export function RequirementFormDialog({ open, onOpenChange, requirement, defaultProjectId, onCreated }: RequirementFormDialogProps) {
  const { create, update, addAttachments } = useRequirementMutations()
  const [files, setFiles] = useState<File[]>([])
  // Al cerrar se olvidan los archivos elegidos: la próxima vez el formulario empieza vacío
  const changeOpen = (next: boolean) => {
    if (!next) setFiles([])
    onOpenChange(next)
  }
  const projects = useProjects()
  const isEditing = requirement !== undefined
  // Solo se registran requerimientos en proyectos activos
  const activeProjects = projects.data?.filter((project) => project.status === 'ACTIVE') ?? []
  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  // Con un solo proyecto no se pregunta: va al único que hay (o al primero, si el modo de varios proyectos está oculto)
  const onlyProjectId = activeProjects.length === 1 || (!MULTI_PROJECT && activeProjects.length > 0) ? activeProjects[0].id : undefined
  useEffect(() => {
    if (open) {
      const projectId = requirement?.project?.id ?? defaultProjectId ?? onlyProjectId
      reset({ projectId: projectId ? String(projectId) : '', title: requirement?.title ?? '', description: requirement?.description ?? '', priority: requirement?.priority ?? 'MEDIUM' })
    }
  }, [open, requirement, defaultProjectId, onlyProjectId, reset])

  const onSubmit = handleSubmit(async ({ projectId, ...rest }) => {
    const input = { ...rest, projectId: Number(projectId) }
    try {
      if (isEditing) {
        await update.mutateAsync({ id: requirement.id, input })
        toast.success('Requerimiento actualizado')
      } else {
        const created = await create.mutateAsync(input)
        // Los adjuntos se suben después: si fallan, el requerimiento ya quedó registrado y se pueden añadir desde su pantalla
        if (files.length > 0) {
          try {
            await addAttachments.mutateAsync({ id: created.id, files })
            toast.success(`Requerimiento ${created.code} registrado con ${files.length} ${files.length === 1 ? 'adjunto' : 'adjuntos'}`)
          } catch (error) {
            toast.error(`${created.code} quedó registrado, pero los adjuntos no se subieron: ${errorMessage(error)}`)
          }
        } else {
          toast.success(`Requerimiento ${created.code} registrado`)
        }
        onCreated?.(created)
      }
      changeOpen(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  return (
    <Dialog
      open={open}
      onOpenChange={changeOpen}
      title={isEditing ? 'Editar requerimiento' : 'Nuevo requerimiento'}
      description={isEditing ? undefined : 'Describe lo que necesitas. El equipo registrará aquí cada avance.'}
      footer={
        <>
          <Button variant="secondary" onClick={() => changeOpen(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="requirement-form" loading={isSubmitting}>
            {isEditing ? 'Guardar cambios' : 'Registrar requerimiento'}
          </Button>
        </>
      }
    >
      <form id="requirement-form" onSubmit={onSubmit} noValidate className="space-y-4 pb-2">
        {!MULTI_PROJECT ? null : isEditing ? (
          <p className="text-sm text-muted">
            Proyecto: <span className="font-medium text-ink">{requirement.project?.name ?? 'Sin proyecto'}</span>
          </p>
        ) : (
          <Controller
            control={control}
            name="projectId"
            render={({ field }) => (
              <FormField label="Proyecto" error={errors.projectId?.message}>
                <Select
                  options={activeProjects.map((project) => ({ value: String(project.id), label: project.name }))}
                  value={field.value || undefined}
                  onValueChange={field.onChange}
                  placeholder="Elige un proyecto"
                />
              </FormField>
            )}
          />
        )}
        <FormField label="Título" error={errors.title?.message}>
          <Input autoComplete="off" placeholder="Reporte de ventas por tienda" {...register('title')} />
        </FormField>
        <FormField label="Descripción" error={errors.description?.message} hint="Qué debe hacer, para quién y cómo sabrás que está listo.">
          <Textarea rows={5} {...register('description')} />
        </FormField>
        <Controller
          control={control}
          name="priority"
          render={({ field }) => (
            <FormField label="Prioridad" error={errors.priority?.message}>
              <Select options={priorityOptions} value={field.value} onValueChange={field.onChange} />
            </FormField>
          )}
        />
        {!isEditing && (
          <div>
            <p className="text-sm font-medium">Imágenes o videos del problema</p>
            <p className="mt-0.5 mb-2 text-xs text-muted">Opcional. Muestra cómo está hoy, para que el equipo vea lo mismo que tú.</p>
            <FilePicker files={files} onChange={setFiles} />
          </div>
        )}
      </form>
    </Dialog>
  )
}
