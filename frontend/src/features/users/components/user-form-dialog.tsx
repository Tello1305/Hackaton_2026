import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect } from 'react'
import { Controller, useForm, useWatch } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { Select } from '@/components/ui/select'
import { Switch } from '@/components/ui/switch'
import { PasswordInput } from '@/features/auth/components/password-input'
import { ROLE_DESCRIPTIONS, ROLE_LABELS, ROLES } from '@/features/auth/types'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { optionalPhone, phoneOrNull } from '@/lib/phone'
import { useUserMutations } from '../hooks'
import type { User } from '../types'

const schema = z.object({
  name: z.string().trim().min(1, 'Escribe el nombre').max(120, 'Usa 120 caracteres como máximo'),
  email: z.string().trim().min(1, 'Escribe el email').email('Ese email no tiene un formato válido'),
  phone: optionalPhone,
  // La contraseña solo se pide al crear; al editar se cambia desde "Cambiar contraseña"
  password: z.string().max(100, 'Usa 100 caracteres como máximo'),
  role: z.enum(ROLES),
  active: z.boolean(),
})
type FormValues = z.infer<typeof schema>

const roleOptions = ROLES.map((role) => ({ value: role, label: ROLE_LABELS[role] }))

interface UserFormDialogProps {
  open: boolean
  onOpenChange: (open: boolean) => void
  /** Usuario a editar. Si no se pasa, el formulario crea uno nuevo. */
  user?: User
  /** true si el usuario editado es quien tiene la sesión: no puede quitarse su propio acceso. */
  isSelf?: boolean
}

export function UserFormDialog({ open, onOpenChange, user, isSelf }: UserFormDialogProps) {
  const { create, update } = useUserMutations()
  const isEditing = user !== undefined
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
      reset({ name: user?.name ?? '', email: user?.email ?? '', phone: user?.phone ?? '', password: '', role: user?.role ?? 'USER', active: user?.active ?? true })
    }
  }, [open, user, reset])

  const onSubmit = handleSubmit(async ({ password, phone, ...rest }) => {
    if (!isEditing && password.length < 6) {
      setError('password', { message: 'Usa al menos 6 caracteres' })
      return
    }
    const values = { ...rest, phone: phoneOrNull(phone) }
    try {
      if (isEditing) {
        await update.mutateAsync({ id: user.id, input: values })
        toast.success('Usuario actualizado')
      } else {
        await create.mutateAsync({ name: values.name, email: values.email, phone: values.phone, role: values.role, password })
        toast.success('Usuario creado')
      }
      onOpenChange(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  const selectedRole = useWatch({ control, name: 'role' })

  return (
    <Dialog
      open={open}
      onOpenChange={onOpenChange}
      title={isEditing ? 'Editar usuario' : 'Nuevo usuario'}
      description={isEditing ? undefined : 'La persona podrá entrar con este email y esta contraseña.'}
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="user-form" loading={isSubmitting}>
            {isEditing ? 'Guardar cambios' : 'Crear usuario'}
          </Button>
        </>
      }
    >
      <form id="user-form" onSubmit={onSubmit} noValidate className="space-y-4 pb-2">
        <FormField label="Nombre completo" error={errors.name?.message}>
          <Input autoComplete="off" {...register('name')} />
        </FormField>
        <FormField label="Email" error={errors.email?.message}>
          <Input type="email" autoComplete="off" {...register('email')} />
        </FormField>
        <FormField
          label="Número de WhatsApp"
          error={errors.phone?.message}
          hint="Opcional, con código de país. El bot de WhatsApp reconoce a la persona por este número."
        >
          <Input type="tel" inputMode="tel" autoComplete="off" placeholder="+51 987 654 321" {...register('phone')} />
        </FormField>
        {!isEditing && (
          <FormField label="Contraseña inicial" error={errors.password?.message} hint="Mínimo 6 caracteres. La persona puede cambiarla desde su perfil.">
            <PasswordInput autoComplete="new-password" {...register('password')} />
          </FormField>
        )}
        <Controller
          control={control}
          name="role"
          render={({ field }) => (
            <FormField label="Rol" error={errors.role?.message} hint={isSelf ? 'No puedes cambiar tu propio rol.' : selectedRole && ROLE_DESCRIPTIONS[selectedRole]}>
              <Select options={roleOptions} value={field.value} onValueChange={field.onChange} disabled={isSelf} />
            </FormField>
          )}
        />
        {isEditing && !isSelf && (
          <Controller
            control={control}
            name="active"
            render={({ field }) => (
              <label className="flex items-center justify-between gap-4 rounded-control bg-canvas px-4 py-3">
                <span>
                  <span className="block text-sm font-medium">Cuenta activa</span>
                  <span className="block text-sm text-muted">Una cuenta inactiva no puede iniciar sesión.</span>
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
