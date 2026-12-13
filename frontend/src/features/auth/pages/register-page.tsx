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

const schema = z
  .object({
    name: z.string().trim().min(1, 'Escribe tu nombre').max(120, 'Usa 120 caracteres como máximo'),
    email: z.string().trim().min(1, 'Escribe tu email').email('Ese email no tiene un formato válido'),
    password: z.string().min(6, 'Usa al menos 6 caracteres').max(100, 'Usa 100 caracteres como máximo'),
    confirmPassword: z.string().min(1, 'Repite la contraseña'),
  })
  .refine((values) => values.password === values.confirmPassword, {
    path: ['confirmPassword'],
    message: 'Las contraseñas no coinciden',
  })
type FormValues = z.infer<typeof schema>

export function RegisterPage() {
  const { register: createAccount } = useAuth()
  const [formError, setFormError] = useState<string | null>(null)
  const {
    register,
    handleSubmit,
    setError,
    formState: { errors, isSubmitting },
  } = useForm<FormValues>({
    resolver: zodResolver(schema),
    defaultValues: { name: '', email: '', password: '', confirmPassword: '' },
  })

  const onSubmit = handleSubmit(async ({ name, email, password }) => {
    setFormError(null)
    try {
      await createAccount({ name, email, password })
    } catch (error) {
      if (!applyFieldErrors(error, setError)) setFormError(errorMessage(error))
    }
  })

  return (
    <AuthLayout
      title="Crea tu cuenta"
      description="Tendrás acceso de usuario. Un administrador puede cambiar tu rol después."
      footer={
        <>
          ¿Ya tienes cuenta?{' '}
          <Link to="/login" className="font-medium text-brand-strong underline-offset-4 hover:underline">
            Inicia sesión
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="space-y-4">
        {formError && <Alert tone="danger">{formError}</Alert>}
        <FormField label="Nombre completo" error={errors.name?.message}>
          <Input autoComplete="name" autoFocus {...register('name')} />
        </FormField>
        <FormField label="Email" error={errors.email?.message}>
          <Input type="email" autoComplete="email" placeholder="nombre@empresa.com" {...register('email')} />
        </FormField>
        <FormField label="Contraseña" error={errors.password?.message} hint="Mínimo 6 caracteres">
          <PasswordInput autoComplete="new-password" {...register('password')} />
        </FormField>
        <FormField label="Repite la contraseña" error={errors.confirmPassword?.message}>
          <PasswordInput autoComplete="new-password" {...register('confirmPassword')} />
        </FormField>
        <Button type="submit" size="lg" className="w-full" loading={isSubmitting}>
          Crear cuenta
        </Button>
      </form>
    </AuthLayout>
  )
}
