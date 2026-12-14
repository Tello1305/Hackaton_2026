import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { PageHeader } from '@/components/layout/page-header'
import { Avatar } from '@/components/ui/avatar'
import { Button } from '@/components/ui/button'
import { Card, CardHeader } from '@/components/ui/card'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { optionalPhone, phoneOrNull } from '@/lib/phone'
import { authApi } from '../api'
import { useAuth } from '../auth-context'
import { PasswordInput } from '../components/password-input'
import { RoleBadge } from '../components/role-badge'

const profileSchema = z.object({
  name: z.string().trim().min(1, 'Escribe tu nombre').max(120, 'Usa 120 caracteres como máximo'),
  phone: optionalPhone,
})
type ProfileValues = z.infer<typeof profileSchema>

const passwordSchema = z
  .object({
    currentPassword: z.string().min(1, 'Escribe tu contraseña actual'),
    newPassword: z.string().min(6, 'Usa al menos 6 caracteres').max(100, 'Usa 100 caracteres como máximo'),
    confirmPassword: z.string().min(1, 'Repite la contraseña nueva'),
  })
  .refine((values) => values.newPassword === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Las contraseñas no coinciden',
  })
type PasswordValues = z.infer<typeof passwordSchema>

export function ProfilePage() {
  const { user, setUser } = useAuth()

  const profile = useForm<ProfileValues>({ resolver: zodResolver(profileSchema), values: { name: user?.name ?? '', phone: user?.phone ?? '' } })
  const password = useForm<PasswordValues>({
    resolver: zodResolver(passwordSchema),
    defaultValues: { currentPassword: '', newPassword: '', confirmPassword: '' },
  })

  if (!user) return null

  const saveProfile = profile.handleSubmit(async (values) => {
    try {
      setUser(await authApi.updateProfile({ name: values.name, phone: phoneOrNull(values.phone) }))
      toast.success('Perfil actualizado')
    } catch (error) {
      if (!applyFieldErrors(error, profile.setError)) toast.error(errorMessage(error))
    }
  })

  const savePassword = password.handleSubmit(async ({ currentPassword, newPassword }) => {
    try {
      await authApi.changePassword({ currentPassword, newPassword })
      password.reset()
      toast.success('Contraseña actualizada')
    } catch (error) {
      if (applyFieldErrors(error, password.setError)) return
      password.setError('currentPassword', { type: 'server', message: errorMessage(error) })
    }
  })

  return (
    <>
      <PageHeader title="Mi perfil" description="Tus datos y tu contraseña." />
      <div className="grid max-w-4xl grid-cols-1 gap-5 lg:grid-cols-2">
        <Card>
          <div className="mb-5 flex items-center gap-4">
            <Avatar name={user.name} size="lg" />
            <div className="min-w-0">
              <p className="truncate font-medium">{user.email}</p>
              <div className="mt-1">
                <RoleBadge role={user.role} />
              </div>
            </div>
          </div>
          <form onSubmit={saveProfile} noValidate className="space-y-4">
            <FormField label="Nombre completo" error={profile.formState.errors.name?.message}>
              <Input autoComplete="name" {...profile.register('name')} />
            </FormField>
            <FormField
              label="Número de WhatsApp"
              error={profile.formState.errors.phone?.message}
              hint="Opcional, con código de país. El bot de WhatsApp te reconoce por este número."
            >
              <Input type="tel" inputMode="tel" autoComplete="tel" placeholder="+51 987 654 321" {...profile.register('phone')} />
            </FormField>
            <Button type="submit" loading={profile.formState.isSubmitting} disabled={!profile.formState.isDirty}>
              Guardar cambios
            </Button>
          </form>
        </Card>

        <Card>
          <CardHeader title="Cambiar contraseña" />
          <form onSubmit={savePassword} noValidate className="space-y-4">
            <FormField label="Contraseña actual" error={password.formState.errors.currentPassword?.message}>
              <PasswordInput autoComplete="current-password" {...password.register('currentPassword')} />
            </FormField>
            <FormField label="Contraseña nueva" error={password.formState.errors.newPassword?.message} hint="Mínimo 6 caracteres">
              <PasswordInput autoComplete="new-password" {...password.register('newPassword')} />
            </FormField>
            <FormField label="Repite la contraseña nueva" error={password.formState.errors.confirmPassword?.message}>
              <PasswordInput autoComplete="new-password" {...password.register('confirmPassword')} />
            </FormField>
            <Button type="submit" loading={password.formState.isSubmitting}>
              Cambiar contraseña
            </Button>
          </form>
        </Card>
      </div>
    </>
  )
}
