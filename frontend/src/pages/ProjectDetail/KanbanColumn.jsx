import { useState } from 'react';
import { useDroppable } from '@dnd-kit/core';
import { SortableContext, verticalListSortingStrategy } from '@dnd-kit/sortable';
import { Plus } from 'lucide-react';
import { TaskCard } from './TaskCard';
import { TASK_STATUS, TASK_STATUS_LABELS } from '../../constants/taskStatus';
import CreateTaskModal from './CreateTaskModal';

export function KanbanColumn({
  status,
  tasks = [],
  onOpenTask,
  canMoveTask,
  isArchived,
  projectMembers = [],
  onCreateTask,
  onMoveToStatus
}) {
  const { setNodeRef } = useDroppable({ id: status });
  const [isCreateOpen, setIsCreateOpen] = useState(false);

  return (
    <div className="kanban-column" ref={setNodeRef}>
      <div className="kanban-column-header">
        <div className="kanban-column-title">
          <span>{TASK_STATUS_LABELS[status]}</span>
          <span className="kanban-column-count">{tasks.length}</span>
        </div>
      </div>

      <div className="kanban-column-tasks">
        <SortableContext
          items={tasks.map((task) => task.id)}
          strategy={verticalListSortingStrategy}
        >
          {tasks.map((task) => (
            <TaskCard
              key={task.id}
              task={task}
              onOpenTask={onOpenTask}
              canMove={canMoveTask(task)}
              isArchived={isArchived}
              onMoveToStatus={onMoveToStatus}
            />
          ))}
        </SortableContext>
      </div>

      {!isArchived && status === TASK_STATUS.TODO && (
        <div className="kanban-column-footer">
          <button
            type="button"
            className="button-secondary kanban-add-task-button"
            onClick={() => setIsCreateOpen(true)}
          >
            <Plus size={15} />
            Add Task
          </button>

          <CreateTaskModal
            isOpen={isCreateOpen}
            onClose={() => setIsCreateOpen(false)}
            status={status}
            projectMembers={projectMembers}
            onCreateTask={onCreateTask}
          />
        </div>
      )}
    </div>
  );
}