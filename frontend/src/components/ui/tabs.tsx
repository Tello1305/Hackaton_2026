import { Tabs as RadixTabs } from 'radix-ui'
import type { ComponentProps, ReactNode } from 'react'
import { cn } from '@/lib/utils'

/**
 * Pestañas.
 *   <Tabs defaultValue="todas">
 *     <TabsList>
 *       <TabsTrigger value="todas" count={10}>Todas</TabsTrigger>
 *     </TabsList>
 *     <TabsContent value="todas">...</TabsContent>
 *   </Tabs>
 */
export const Tabs = RadixTabs.Root

export function TabsList({ className, ...props }: ComponentProps<typeof RadixTabs.List>) {
  return <RadixTabs.List className={cn('flex gap-6 border-b border-line', className)} {...props} />
}

export function TabsTrigger({ className, count, children, ...props }: ComponentProps<typeof RadixTabs.Trigger> & { count?: number; children: ReactNode }) {
  return (
    <RadixTabs.Trigger
      className={cn(
        '-mb-px flex items-center gap-2 border-b-2 border-transparent px-1 pb-2.5 text-sm text-muted transition-colors hover:text-ink data-[state=active]:border-ink data-[state=active]:font-medium data-[state=active]:text-ink',
        className,
      )}
      {...props}
    >
      {children}
      {count !== undefined && <span className="tabular rounded-full bg-sunken px-1.5 text-xs text-ink">{count}</span>}
    </RadixTabs.Trigger>
  )
}

export function TabsContent({ className, ...props }: ComponentProps<typeof RadixTabs.Content>) {
  return <RadixTabs.Content className={cn('pt-3', className)} {...props} />
}
