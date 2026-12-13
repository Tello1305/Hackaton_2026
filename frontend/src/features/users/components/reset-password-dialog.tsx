import { zodResolver } from '@hookform/resolvers/zod'
import { useEffect } from 'react'
import { useForm } from 'react-hook-form'
import { toast } from 'sonner'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Dialog } from '@/components/ui/dialog'
import { FormField } from '@/components/ui/form-field'
import { PasswordInput } from '@/features/auth/components/password-input'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { useUserMutations } from '../hooks'
import type { User } from '../types'

const schema = z.object({
  password: z.string().min(6, 'Usa al menos 6 caracteres').max(100, 'Usa 100 caracteres como máximo'),
})
type FormValues = z.infer<typeof schema>

/** El administrador asigna una contraseña nueva a otra persona. */
export function ResetPasswordDialog({ user, onOpenChange }: { user: User | null; onOpenChange: (open: boolean) => void }) {
  const { resetPassword } = useUserMutations()
  const {
    register,
    handleSubmit,
    reset,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { password: '' } })

  useEffect(() => {
    if (user) reset({ password: '' })
  }, [user, reset])

  const onSubmit = handleSubmit(async ({ password }) => {
    if (!user) return
    try {
      await resetPassword.mutateAsync({ id: user.id, password })
      toast.success('Contraseña actualizada')
      onOpenChange(false)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) toast.error(errorMessage(error))
    }
  })

  return (
    <Dialog
      open={user !== null}
      onOpenChange={onOpenChange}
      title="Cambiar contraseña"
      description={user ? `Asigna una contraseña nueva a ${user.name}. La anterior dejará de funcionar.` : undefined}
      size="sm"
      footer={
        <>
          <Button variant="secondary" onClick={() => onOpenChange(false)}>
            Cancelar
          </Button>
          <Button type="submit" form="reset-password-form" loading={isSubmitting}>
            Cambiar contraseña
          </Button>
        </>
      }
    >
      <form id="reset-password-form" onSubmit={onSubmit} noValidate className="pb-2">
        <FormField label="Contraseña nueva" error={errors.password?.message} hint="Mínimo 6 caracteres">
          <PasswordInput autoComplete="new-password" {...register('password')} />
        </FormField>
      </form>
    </Dialog>
  )
}
