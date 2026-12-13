import { useState } from 'react'
import { Badge } from '@/components/ui/badge'
import { Card, CardHeader } from '@/components/ui/card'
import { Checkbox } from '@/components/ui/checkbox'
import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { cn } from '@/lib/utils'
import { TASK_STATUS, tasks as initialTasks, type Task } from '../data/demo-data'

/** Lista de tareas del día con pestañas y casillas para marcarlas como hechas. */
export function TodayTasks() {
  const [tasks, setTasks] = useState(initialTasks)
  const toggle = (id: number) => setTasks((current) => current.map((task) => (task.id === id ? { ...task, done: !task.done } : task)))

  const groups = [
    { value: 'all', label: 'Todas', items: tasks },
    { value: 'important', label: 'Importantes', items: tasks.filter((task) => task.important) },
    { value: 'pending', label: 'Pendientes', items: tasks.filter((task) => !task.done) },
  ]

  return (
    <Card>
      <CardHeader title="Tareas de hoy" />
      <Tabs defaultValue="all">
        <TabsList>
          {groups.map((group) => (
            <TabsTrigger key={group.value} value={group.value} count={group.items.length}>
              {group.label}
            </TabsTrigger>
          ))}
        </TabsList>
        {groups.map((group) => (
          <TabsContent key={group.value} value={group.value}>
            {group.items.length === 0 ? (
              <p className="py-6 text-center text-sm text-muted">No queda nada pendiente por hoy.</p>
            ) : (
              <ul>
                {group.items.map((task) => (
                  <TaskRow key={task.id} task={task} onToggle={() => toggle(task.id)} />
                ))}
              </ul>
            )}
          </TabsContent>
        ))}
      </Tabs>
    </Card>
  )
}

function TaskRow({ task, onToggle }: { task: Task; onToggle: () => void }) {
  const status = TASK_STATUS[task.status]
  const id = `task-${task.id}`
  return (
    <li className="flex items-center gap-3 py-2">
      <Checkbox id={id} checked={task.done} onCheckedChange={onToggle} />
      <label htmlFor={id} className={cn('min-w-0 flex-1 truncate text-sm', task.done && 'text-muted')}>
        {task.title}
      </label>
      <Badge tone={status.tone}>{status.label}</Badge>
    </li>
  )
}
