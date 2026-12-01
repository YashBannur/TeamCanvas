import { useCallback, useEffect, useMemo, useState } from 'react';
import { Clock3, LogIn, LogOut, RefreshCw } from 'lucide-react';
import { attendanceService } from '../../services/attendanceService';
import { useToast } from '../../context/ToastContext';

function getBrowserTimeZone() {
  return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
}

function formatTimestamp(value) {
  if (!value) return '—';

  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return '—';

  return new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric',
    hour: 'numeric',
    minute: '2-digit'
  }).format(date);
}

function formatWorkDate(value) {
  if (!value) return '—';

  const [year, month, day] = value.split('-').map(Number);
  if (!year || !month || !day) return value;

  return new Intl.DateTimeFormat(undefined, {
    month: 'short',
    day: 'numeric',
    year: 'numeric'
  }).format(new Date(year, month - 1, day));
}

function formatDuration(totalSeconds) {
  const seconds = Math.max(0, Number(totalSeconds) || 0);
  const hours = Math.floor(seconds / 3600);
  const minutes = Math.floor((seconds % 3600) / 60);

  return `${hours}h ${minutes}m`;
}

function getErrorMessage(error, fallback) {
  return (
    error?.response?.data?.message ||
    error?.response?.data?.detail ||
    error?.message ||
    fallback
  );
}

export default function Attendance() {
  const { success, error: showError } = useToast();
  const timeZone = useMemo(getBrowserTimeZone, []);
  const [current, setCurrent] = useState(null);
  const [history, setHistory] = useState([]);
  const [summary, setSummary] = useState('');
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [pageError, setPageError] = useState('');
  const [now, setNow] = useState(Date.now());

  const loadAttendance = useCallback(async () => {
    setPageError('');

    try {
      const [currentSession, sessions] = await Promise.all([
        attendanceService.getCurrent(timeZone),
        attendanceService.getHistory()
      ]);

      setCurrent(currentSession || null);
      setHistory(Array.isArray(sessions) ? sessions : []);
    } catch (error) {
      setPageError(getErrorMessage(error, 'Could not load attendance.'));
    } finally {
      setLoading(false);
    }
  }, [timeZone]);

  useEffect(() => {
    loadAttendance();
  }, [loadAttendance]);

  useEffect(() => {
    if (!current?.checkedIn) return undefined;

    const timer = window.setInterval(() => setNow(Date.now()), 30000);
    return () => window.clearInterval(timer);
  }, [current?.checkedIn]);

  const checkedIn = Boolean(current?.checkedIn);

  const elapsedSeconds = checkedIn
    ? Math.max(
        0,
        Math.floor((now - new Date(current.checkedInAt).getTime()) / 1000)
      )
    : current?.durationSeconds || 0;

  const handleCheckIn = async () => {
    setSubmitting(true);

    try {
      await attendanceService.checkIn(timeZone);
      setSummary('');
      success('You are checked in.');
      await loadAttendance();
    } catch (error) {
      showError(getErrorMessage(error, 'Could not check in.'));
      await loadAttendance();
    } finally {
      setSubmitting(false);
    }
  };

  const handleCheckOut = async (event) => {
    event.preventDefault();

    if (!summary.trim()) {
      showError('Write a daily summary before checking out.');
      return;
    }

    setSubmitting(true);

    try {
      await attendanceService.checkOut(summary.trim());
      setSummary('');
      success('You are checked out. Your summary has been saved.');
      await loadAttendance();
    } catch (error) {
      showError(getErrorMessage(error, 'Could not check out.'));
      await loadAttendance();
    } finally {
      setSubmitting(false);
    }
  };

  const cardStyle = {
    padding: '22px',
    color: 'var(--text-color)',
    background: 'var(--card-bg)',
    border: '1px solid var(--border-color)',
    borderRadius: '14px'
  };

  if (loading) {
    return (
      <div style={{ padding: '28px', color: 'var(--text-color)' }}>
        Loading attendance…
      </div>
    );
  }

  return (
    <div
      style={{
        display: 'flex',
        flexDirection: 'column',
        gap: '20px',
        padding: '28px 32px',
        minHeight: '100%'
      }}
    >
      <header>
        <h1 style={{ margin: 0, color: 'var(--text-color)' }}>Attendance</h1>
        <p style={{ margin: '6px 0 0', color: 'var(--text-secondary)' }}>
          Check in at the start of your day and submit a summary when you check out.
        </p>
        <p style={{ margin: '5px 0 0', color: 'var(--text-secondary)', fontSize: '0.85rem' }}>
          Times are recorded by the server and displayed in {timeZone}.
        </p>
      </header>

      {pageError && (
        <div
          role="alert"
          style={{
            ...cardStyle,
            color: '#b91c1c',
            borderColor: '#fca5a5'
          }}
        >
          {pageError}
          <button
            type="button"
            className="button-secondary"
            onClick={loadAttendance}
            style={{ marginLeft: '12px' }}
          >
            <RefreshCw size={15} />
            Try again
          </button>
        </div>
      )}

      <section style={cardStyle} aria-labelledby="attendance-today-title">
        <div
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: '16px',
            flexWrap: 'wrap'
          }}
        >
          <div>
            <h2
              id="attendance-today-title"
              style={{ margin: 0, fontSize: '1.15rem', color: 'var(--text-color)' }}
            >
              Today
            </h2>
            <p style={{ margin: '7px 0 0', color: 'var(--text-secondary)' }}>
              {checkedIn
                ? `Checked in at ${formatTimestamp(current.checkedInAt)}`
                : current?.checkedOutAt
                  ? `Completed at ${formatTimestamp(current.checkedOutAt)}`
                  : 'You have not checked in today.'}
            </p>
          </div>

          <div
            style={{
              display: 'inline-flex',
              alignItems: 'center',
              gap: '8px',
              padding: '10px 14px',
              borderRadius: '10px',
              color: checkedIn ? '#047857' : 'var(--text-secondary)',
              background: checkedIn ? '#d1fae5' : 'var(--bg-color)'
            }}
          >
            <Clock3 size={18} />
            <strong>{formatDuration(elapsedSeconds)}</strong>
            <span>{checkedIn ? 'clocked in' : 'total'}</span>
          </div>
        </div>

        {checkedIn ? (
          <form
            onSubmit={handleCheckOut}
            style={{
              display: 'flex',
              flexDirection: 'column',
              gap: '10px',
              marginTop: '22px'
            }}
          >
            <label
              htmlFor="attendance-summary"
              style={{ color: 'var(--text-color)', fontWeight: 600 }}
            >
              Daily summary <span style={{ color: '#ef4444' }}>*</span>
            </label>
            <textarea
              id="attendance-summary"
              value={summary}
              onChange={(event) => setSummary(event.target.value)}
              rows={4}
              maxLength={2000}
              required
              placeholder="Summarize what you worked on today…"
              disabled={submitting}
              style={{
                width: '100%',
                boxSizing: 'border-box',
                padding: '12px',
                resize: 'vertical',
                color: 'var(--text-color)',
                background: 'var(--bg-color)',
                border: '1px solid var(--border-color)',
                borderRadius: '8px',
                font: 'inherit'
              }}
            />
            <div
              style={{
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'space-between',
                gap: '12px',
                flexWrap: 'wrap'
              }}
            >
              <span style={{ color: 'var(--text-secondary)', fontSize: '0.82rem' }}>
                {summary.length}/2000 characters
              </span>
              <button
                type="submit"
                className="button-primary"
                disabled={submitting || !summary.trim()}
              >
                <LogOut size={16} />
                {submitting ? 'Checking out…' : 'Check out'}
              </button>
            </div>
          </form>
        ) : current?.checkedOutAt ? (
          <div
            style={{
              marginTop: '18px',
              padding: '14px',
              color: 'var(--text-color)',
              background: 'var(--bg-color)',
              borderRadius: '10px'
            }}
          >
            <strong style={{ display: 'block', marginBottom: '6px' }}>
              Today’s summary
            </strong>
            <p style={{ margin: 0, whiteSpace: 'pre-wrap' }}>{current.summary}</p>
          </div>
        ) : (
          <div style={{ marginTop: '20px' }}>
            <button
              type="button"
              className="button-primary"
              onClick={handleCheckIn}
              disabled={submitting}
            >
              <LogIn size={16} />
              {submitting ? 'Checking in…' : 'Check in'}
            </button>
          </div>
        )}
      </section>

      <section style={cardStyle} aria-labelledby="attendance-history-title">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: '12px',
            marginBottom: '14px'
          }}
        >
          <h2
            id="attendance-history-title"
            style={{ margin: 0, fontSize: '1.15rem', color: 'var(--text-color)' }}
          >
            Recent attendance
          </h2>
          <button
            type="button"
            className="button-secondary"
            onClick={loadAttendance}
            disabled={loading}
          >
            <RefreshCw size={15} />
            Refresh
          </button>
        </div>

        {history.length === 0 ? (
          <p style={{ margin: 0, color: 'var(--text-secondary)' }}>
            No attendance records yet.
          </p>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: '10px' }}>
            {history.map((session) => (
              <article
                key={session.id}
                style={{
                  padding: '14px',
                  background: 'var(--bg-color)',
                  border: '1px solid var(--border-color)',
                  borderRadius: '10px'
                }}
              >
                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    gap: '12px',
                    flexWrap: 'wrap'
                  }}
                >
                  <strong style={{ color: 'var(--text-color)' }}>
                    {formatWorkDate(session.workDate)}
                  </strong>
                  <span style={{ color: 'var(--text-secondary)' }}>
                    {formatDuration(session.durationSeconds)}
                    {session.checkedIn ? ' · In progress' : ''}
                  </span>
                </div>

                <p style={{ margin: '8px 0 0', color: 'var(--text-secondary)' }}>
                  In: {formatTimestamp(session.checkedInAt)}
                  {' · '}
                  Out: {formatTimestamp(session.checkedOutAt)}
                </p>

                {session.summary && (
                  <p
                    style={{
                      margin: '8px 0 0',
                      color: 'var(--text-color)',
                      whiteSpace: 'pre-wrap'
                    }}
                  >
                    {session.summary}
                  </p>
                )}
              </article>
            ))}
          </div>
        )}
      </section>
    </div>
  );
}