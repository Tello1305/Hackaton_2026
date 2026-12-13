import { zodResolver } from '@hookform/resolvers/zod'
import { ScanText } from 'lucide-react'
import { useEffect, useRef, useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input, Textarea } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { itemsApi } from '../api'
import { useItemMutations } from '../hooks'
import { ITEM_STATUSES, type Item } from '../types'

const schema = z.object({
  name: z.string().trim().min(1, 'Escribe el nombre').max(150, 'Usa 150 caracteres como máximo'),
  description: z.string().max(500, 'Usa 500 caracteres como máximo'),
  status: z.string(),
})
type FormValues = z.infer<typeof schema>

const statusOptions = ITEM_STATUSES.map(({ value, label }) => ({ value, label }))

interface ItemFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Item a editar. Si no se pasa, el formulario crea uno nuevo. */
  item?: Item
}

export function ItemFormDialog({ open, onOpenChange, item }: ItemFormDialogProps) {
  const { create, update } = useItemMutations()
  const isEditing = item !== undefined
  const fileInput = useRef<HTMLInputElement>(null)
  const [reading, setReading] = useState(false)
  const {
    register,
    control,
    handleSubmit,
    reset,
    setValue,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema) })

  useEffect(() => {
    if (open) reset({ name: item?.name ?? '', description: item?.description ?? '', status: item?.status ?? 'ACTIVE' })
  }, [open, item, reset])

  /** La IA lee el archivo y rellena el formulario; la persona revisa antes de guardar. */
  const fillFromFile = async (file: File | undefined) => {
    if (!file) return
    setReading(true)
    try {
      const draft = await itemsApi.extractFromFile(file)
      if (draft.name) setValue('name', draft.name.slice(0, 150), { shouldValidate: true })
      if (draft.description) setValue('description', draft.description.slice(0, 500), { shouldValidate: true })
      toast.success('Formulario rellenado. Revisa los datos antes de guardar')
    } catch (error) {
      toast.error(errorMessage(error))
    } finally {
      setReading(false)
      if (fileInput.current) fileInput.current.value = ''
    }
  }

  const onSubmit = handleSubmit(async (values) => {
    try {
      if (isEditing) {
        await update.mutateAsync({ id: item.id, input: values })
        toast.success('Item actualizado')
      } else {
        await create.mutateAsync(values)
        toast.success('Item creado')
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
      title={isEditing ? 'Editar item' : 'Nuevo item'}
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="item-form" loading={isSubmitting}>
            {isEditing ? 'Guardar cambios' : 'Crear item'}
          </Button>
        </>
      }
    >
      <form id="item-form" onSubmit={onSubmit} noValidate className="space-y-4 pb-2">
        {!isEditing && (
          <div className="flex flex-wrap items-center justify-between gap-3 rounded-control bg-canvas px-4 py-3">
            <p className="text-sm text-muted">¿Tienes los datos en una foto o un PDF? La IA puede leerlos.</p>
            <input ref={fileInput} type="file" accept="image/png,image/jpeg,image/webp,application/pdf" className="sr-only" tabIndex={-1} aria-hidden onChange={(event) => fillFromFile(event.target.files?.[0])} />
            <Button variant="secondary" size="sm" loading={reading} onClick={() => fileInput.current?.click()}>
              {!reading && <ScanText />}
              {reading ? 'Leyendo el archivo' : 'Rellenar desde un archivo'}
            </Button>
          </div>
        )}
        <FormField label="Nombre" error={errors.name?.message}>
          <Input autoComplete="off" {...register('name')} />
        </FormField>
        <FormField label="Descripción" error={errors.description?.message} hint="Opcional">
          <Textarea {...register('description')} />
        </FormField>
        <Controller
          control={control}
          name="status"
          render={({ field }) => (
            <FormField label="Estado" error={errors.status?.message}>
              <Select options={statusOptions} value={field.value} onValueChange={field.onChange} />
            </FormField>
          )}
        />
      </form>
    </Dialog>
  )
}
