import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { useRequirementMutations } from '../hooks'
import { PRIORITIES, PRIORITY_LABELS, type RequirementDetail } from '../types'

const schema = z.object({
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
  requirement?: Pick<RequirementDetail, 'id' | 'title' | 'description' | 'priority'>
  /** Se llama al registrar uno nuevo, con el requerimiento ya guardado. */
  onCreated?: (created: RequirementDetail) => void
}

export function RequirementFormDialog({ open, onOpenChange, requirement, onCreated }: RequirementFormDialogProps) {
  const { create, update } = useRequirementMutations()
  const isEditing = requirement !== undefined
  const {
    register,
    control,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  useEffect(() => {
    if (open) reset({ title: requirement?.title ?? '', description: requirement?.description ?? '', priority: requirement?.priority ?? 'MEDIUM' })
  }, [open, requirement, reset])

  const onSubmit = handleSubmit(async (values) => {
    try {
      if (isEditing) {
        await update.mutateAsync({ id: requirement.id, input: values })
        toast.success('Requerimiento actualizado')
      } else {
        const created = await create.mutateAsync(values)
        toast.success(`Requerimiento ${created.code} registrado`)
        onCreated?.(created)
      }
      onOpenChange(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? 'Editar requerimiento' : 'Nuevo requerimiento'}
      description={isEditing ? undefined : 'Describe lo que necesitas. El equipo registrará aquí cada avance.'}
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="requirement-form" loading={isSubmitting}>
            {isEditing ? 'Guardar cambios' : 'Registrar requerimiento'}
          </Button>
        </>
      }
    >
      <form id="requirement-form" onSubmit={onSubmit} noValidate className="space-y-4 pb-2">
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
      </form>
    </Dialog>
  )
}
