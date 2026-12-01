import { useState } from 'react';
import { Modal } from '../../components/ui/Modal';
import { FormField } from '../../components/ui/FormField';
import { TASK_PRIORITIES } from '../../constants/taskPriority';
import { TASK_STATUS_LABELS } from '../../constants/taskStatus';

export default function CreateTaskModal({
  isOpen,
  onClose,
  status,
  projectMembers = [],
  onCreateTask
}) {
  const [title, setTitle] = useState('');
  const [description, setDescription] = useState('');
  const [priority, setPriority] = useState(TASK_PRIORITIES.MEDIUM);
  const [assigneeId, setAssigneeId] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');

  const resetAndClose = () => {
    if (submitting) return;
    setTitle('');
    setDescription('');
    setPriority(TASK_PRIORITIES.MEDIUM);
    setAssigneeId('');
    setError('');
    onClose();
  };

  const handleSubmit = async (event) => {
    event.preventDefault();

    if (!title.trim()) {
      setError('Task title is required.');
      return;
    }

    setSubmitting(true);
    setError('');

    try {
      const payload = {
        title: title.trim(),
        description: description.trim() || undefined,
        status,
        priority
      };

      if (assigneeId) {
        payload.assigneeId = Number(assigneeId);
      }

      await onCreateTask(payload);

      setTitle('');
      setDescription('');
      setPriority(TASK_PRIORITIES.MEDIUM);
      setAssigneeId('');
      onClose();
    } catch (createError) {
      setError(createError?.message || 'Could not create the task.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={resetAndClose}
      title="Create task"
      maxWidth={560}
    >
      <form onSubmit={handleSubmit} className="create-task-form">
        <p className="create-task-form__status">
          Adding to <strong>{TASK_STATUS_LABELS[status] || status}</strong>
        </p>

        <FormField id="new-task-title" label="Title" required>
          {(props) => (
            <input
              {...props}
              type="text"
              value={title}
              onChange={(event) => setTitle(event.target.value)}
              maxLength={200}
              placeholder="What needs to be done?"
              autoFocus
              disabled={submitting}
            />
          )}
        </FormField>

        <FormField id="new-task-description" label="Description">
          {(props) => (
            <textarea
              {...props}
              rows={4}
              value={description}
              onChange={(event) => setDescription(event.target.value)}
              maxLength={5000}
              placeholder="Add details for this task..."
              disabled={submitting}
            />
          )}
        </FormField>

        <div className="create-task-form__row">
          <FormField id="new-task-priority" label="Priority">
            {(props) => (
              <select
                {...props}
                value={priority}
                onChange={(event) => setPriority(event.target.value)}
                disabled={submitting}
              >
                <option value={TASK_PRIORITIES.LOW}>Low</option>
                <option value={TASK_PRIORITIES.MEDIUM}>Medium</option>
                <option value={TASK_PRIORITIES.HIGH}>High</option>
                <option value={TASK_PRIORITIES.URGENT}>Urgent</option>
              </select>
            )}
          </FormField>

          <FormField id="new-task-assignee" label="Assignee">
            {(props) => (
              <select
                {...props}
                value={assigneeId}
                onChange={(event) => setAssigneeId(event.target.value)}
                disabled={submitting}
              >
                <option value="">Unassigned</option>
                {projectMembers.map((member) => (
                  <option key={member.userId} value={String(member.userId)}>
                    {member.name}
                  </option>
                ))}
              </select>
            )}
          </FormField>
        </div>

        {error && (
          <p className="create-task-form__error" role="alert">
            {error}
          </p>
        )}

        <div className="create-task-form__actions">
          <button
            type="button"
            className="button-secondary"
            onClick={resetAndClose}
            disabled={submitting}
          >
            Cancel
          </button>
          <button
            type="submit"
            className="button-primary"
            disabled={submitting || !title.trim()}
          >
            {submitting ? 'Creating…' : 'Create task'}
          </button>
        </div>
      </form>
    </Modal>
  );
}