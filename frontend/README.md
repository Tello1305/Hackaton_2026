# Frontend: React + TypeScript + Tailwind

La guía completa del proyecto (estructura, roles y recetas) está en el [README de la raíz](../README.md).

```bash
npm install
npm run dev        # http://localhost:5173
npm run build      # comprueba tipos y genera la versión final en dist/
```

La dirección del backend se configura en un archivo `.env` (copia `.env.example`). Por defecto es `http://localhost:8080/api`.

Librerías principales: React Router (rutas), TanStack Query (datos del backend con caché), React Hook Form + Zod (formularios y
validación), Recharts (gráficos), Radix UI (modales, menús y desplegables accesibles), TanStack Table (tablas), Lucide (iconos), Sonner (avisos).
