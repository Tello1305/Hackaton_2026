import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { useForm } from 'react-hook-form'
import { Link } from 'react-router'
import { z } from 'zod'
import { AuthLayout } from '@/components/layout/auth-layout'
import { Alert } from '@/components/ui/alert'
import { Button } from '@/components/ui/button'
import { FormField } from '@/components/ui/form-field'
import { Input } from '@/components/ui/input'
import { applyFieldErrors, errorMessage } from '@/lib/api-error'
import { useAuth } from '../auth-context'
import { PasswordInput } from '../components/password-input'

const schema = z.object({
  email: z.string().trim().min(1, 'Escribe tu email').email('Ese email no tiene un formato válido'),
  password: z.string().min(1, 'Escribe tu contraseña'),
})
type FormValues = z.infer<typeof schema>

export function LoginPage() {
  const { login } = useAuth()
  const [formError, setFormError] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({ resolver: zodResolver(schema), defaultValues: { email: '', password: '' } })

  // Al iniciar sesión, <GuestRoute> detecta la sesión y lleva a la persona a donde quería ir.
  const onSubmit = handleSubmit(async (values) => {
    setFormError(null)
    try {
      await login(values)
    } catch (error) {
      if (!applyFieldErrors(error, setError)) setFormError(errorMessage(error))
    }
  })

  return (
    <AuthLayout
      title="Inicia sesión"
      description="Entra con tu email y tu contraseña."
      footer={
        <>
          ¿Aún no tienes cuenta?{' '}
          <Link to="/registro" className="font-medium text-brand-strong underline-offset-4 hover:underline">
            Crea una
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {formError && <Alert tone="danger">{formError}</Alert>}
        <FormField label="Email" error={errors.email?.message}>
          <Input type="email" autoComplete="email" autoFocus placeholder="nombre@empresa.com" {...register('email')} />
        </FormField>
        <FormField label="Contraseña" error={errors.password?.message}>
          <PasswordInput autoComplete="current-password" {...register('password')} />
        </FormField>
        <Button type="submit" size="lg" className="w-full" loading={isSubmitting}>
          Iniciar sesión
        </Button>
      </form>
      {import.meta.env.DEV && (
        <p className="mt-6 rounded-control bg-sunken/70 px-4 py-3 text-sm text-muted">
          Solo en desarrollo: el administrador inicial es <strong className="font-medium text-ink">admin@hackaton.com</strong> con la
          contraseña <strong className="font-medium text-ink">admin123</strong>.
        </p>
      )}
    </AuthLayout>
  )
}
