import { useCallback, useEffect, useMemo, useState } from 'react';
import {
  MoreVertical,
  Plus,
  Shield,
  UserRound,
  Crown,
  Users
} from 'lucide-react';
import { projectService } from '../../services/projectService';
import { Modal } from '../../components/ui/Modal';
import { useToast } from '../../context/ToastContext';
import './ProjectMembers.css';

const roleInfo = {
  OWNER: { label: 'Owner', emoji: '👑', className: 'owner' },
  ADMIN: { label: 'Admin', emoji: '🛡️', className: 'admin' },
  MEMBER: { label: 'Member', emoji: '👤', className: 'member' }
};

function roleDetails(role) {
  return roleInfo[role] || roleInfo.MEMBER;
}

function formatAddedDate(value) {
  if (!value) return '—';

  return new Intl.DateTimeFormat(undefined, {
    year: 'numeric',
    month: 'short',
    day: 'numeric'
  }).format(new Date(value));
}

function getErrorMessage(error, fallback) {
  return error?.response?.data?.message || error?.message || fallback;
}

export default function ProjectMembers({
  projectId,
  workspaceMembers = [],
  workspaceRole
}) {
  const { success, error: showError } = useToast();

  const [members, setMembers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [isAddOpen, setIsAddOpen] = useState(false);
  const [selectedIds, setSelectedIds] = useState([]);
  const [saving, setSaving] = useState(false);
  const [openMenuFor, setOpenMenuFor] = useState(null);

  const canManage =
    workspaceRole === 'OWNER' || workspaceRole === 'ADMIN';

  const loadMembers = useCallback(async () => {
    setLoading(true);
    setLoadError('');

    try {
      const result = await projectService.getMembers(projectId);
      setMembers(result);
    } catch (error) {
      setLoadError(
        getErrorMessage(error, 'Could not load project members.')
      );
    } finally {
      setLoading(false);
    }
  }, [projectId]);

  useEffect(() => {
    loadMembers();
  }, [loadMembers]);

  useEffect(() => {
    const closeMenu = () => setOpenMenuFor(null);
    document.addEventListener('click', closeMenu);

    return () => document.removeEventListener('click', closeMenu);
  }, []);

  const currentMemberIds = useMemo(
    () => new Set(members.map((member) => String(member.userId))),
    [members]
  );

  const availableMembers = useMemo(
    () =>
      workspaceMembers.filter(
        (member) => !currentMemberIds.has(String(member.userId))
      ),
    [workspaceMembers, currentMemberIds]
  );

  const toggleSelected = (userId) => {
    const id = String(userId);

    setSelectedIds((current) =>
      current.includes(id)
        ? current.filter((selectedId) => selectedId !== id)
        : [...current, id]
    );
  };

  const handleAddMembers = async (event) => {
    event.preventDefault();

    if (selectedIds.length === 0) {
      showError('Select at least one workspace member.');
      return;
    }

    setSaving(true);

    try {
      await projectService.addMembers(
        projectId,
        selectedIds.map(Number)
      );
      success('Project members added.');
      setSelectedIds([]);
      setIsAddOpen(false);
      await loadMembers();
    } catch (error) {
      showError(
        getErrorMessage(error, 'Could not add project members.')
      );
    } finally {
      setSaving(false);
    }
  };

  const handleRemoveMember = async (member) => {
    setOpenMenuFor(null);

    if (
      !window.confirm(
        `Remove ${member.name} from this project? They will lose access to it.`
      )
    ) {
      return;
    }

    try {
      await projectService.removeMember(projectId, member.userId);
      success(`${member.name} was removed from the project.`);
      await loadMembers();
    } catch (error) {
      showError(
        getErrorMessage(error, 'Could not remove this project member.')
      );
    }
  };

  return (
    <>
      <section className="project-members" aria-label="Project members">
        <header className="project-members__header">
          <div>
            <h2>Project members</h2>
            <p>People who have access to this project.</p>
          </div>

          {canManage && (
            <button
              type="button"
              className="button-primary project-members__add-button"
              onClick={() => setIsAddOpen(true)}
            >
              <Plus size={17} />
              Add members
            </button>
          )}
        </header>

        {loading ? (
          <div className="project-members__message" role="status">
            Loading project members…
          </div>
        ) : loadError ? (
          <div className="project-members__message project-members__error" role="alert">
            <span>{loadError}</span>
            <button
              type="button"
              className="button-secondary"
              onClick={loadMembers}
            >
              Try again
            </button>
          </div>
        ) : members.length === 0 ? (
          <div className="project-members__empty">
            <Users size={24} />
            <p>No project members found.</p>
          </div>
        ) : (
          <div className="project-members__table-wrap">
            <table className="project-members__table">
              <thead>
                <tr>
                  <th scope="col">Member</th>
                  <th scope="col">Email</th>
                  <th scope="col">Role</th>
                  <th scope="col">Added on</th>
                  {canManage && <th scope="col"><span className="sr-only">Actions</span></th>}
                </tr>
              </thead>

              <tbody>
                {members.map((member) => {
                  const role = roleDetails(member.role);
                  const initial = member.name?.trim()?.charAt(0)?.toUpperCase() || '?';

                  return (
                    <tr key={member.userId}>
                      <td>
                        <div className="project-members__identity">
                          <span className="project-members__avatar" aria-hidden="true">
                            {initial}
                          </span>
                          <strong>{member.name}</strong>
                        </div>
                      </td>

                      <td className="project-members__email">{member.email}</td>

                      <td>
                        <span
                          className={`project-members__role project-members__role--${role.className}`}
                          aria-label={role.label}
                        >
                          <span aria-hidden="true">{role.emoji}</span>
                          {role.label}
                        </span>
                      </td>

                      <td className="project-members__date">
                        {formatAddedDate(member.addedAt)}
                      </td>

                      {canManage && (
                        <td className="project-members__actions">
                          <div className="project-members__menu-wrap">
                            <button
                              type="button"
                              className="project-members__menu-button"
                              aria-label={`Actions for ${member.name}`}
                              aria-expanded={openMenuFor === member.userId}
                              onClick={(event) => {
                                event.stopPropagation();
                                setOpenMenuFor((current) =>
                                  current === member.userId
                                    ? null
                                    : member.userId
                                );
                              }}
                            >
                              <MoreVertical size={18} />
                            </button>

                            {openMenuFor === member.userId && (
                              <div
                                className="project-members__menu"
                                onClick={(event) => event.stopPropagation()}
                              >
                                <button
                                  type="button"
                                  onClick={() => handleRemoveMember(member)}
                                >
                                  Remove from project
                                </button>
                              </div>
                            )}
                          </div>
                        </td>
                      )}
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <Modal
        isOpen={isAddOpen}
        onClose={() => {
          if (!saving) {
            setIsAddOpen(false);
            setSelectedIds([]);
          }
        }}
        title="Add project members"
        maxWidth={560}
      >
        <form className="project-members__add-form" onSubmit={handleAddMembers}>
          <p className="project-members__modal-description">
            Choose workspace members to give access to this project.
          </p>

          {availableMembers.length === 0 ? (
            <div className="project-members__empty-options">
              All workspace members already have access to this project.
            </div>
          ) : (
            <div className="project-members__options">
              {availableMembers.map((member) => {
                const role = roleDetails(member.role);
                const checked = selectedIds.includes(String(member.userId));

                return (
                  <label
                    className="project-members__option"
                    key={member.userId}
                  >
                    <input
                      type="checkbox"
                      checked={checked}
                      onChange={() => toggleSelected(member.userId)}
                    />

                    <span className="project-members__option-avatar" aria-hidden="true">
                      {member.name?.trim()?.charAt(0)?.toUpperCase() || '?'}
                    </span>

                    <span className="project-members__option-name">
                      <strong>{member.name}</strong>
                      <small>{member.email}</small>
                    </span>

                    <span className={`project-members__role project-members__role--${role.className}`}>
                      <span aria-hidden="true">{role.emoji}</span>
                      {role.label}
                    </span>
                  </label>
                );
              })}
            </div>
          )}

          <div className="project-members__modal-actions">
            <button
              type="button"
              className="button-secondary"
              disabled={saving}
              onClick={() => {
                setIsAddOpen(false);
                setSelectedIds([]);
              }}
            >
              Cancel
            </button>

            <button
              type="submit"
              className="button-primary"
              disabled={saving || availableMembers.length === 0}
            >
              <Plus size={16} />
              {saving ? 'Adding…' : 'Add selected'}
            </button>
          </div>
        </form>
      </Modal>
    </>
  );
}