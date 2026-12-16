import { useEffect, useState } from "react";
import { Link, useSearchParams } from "react-router-dom";
import { ArrowLeft, ArrowRight, CheckCircle2, LockKeyhole, Mail } from "lucide-react";
import { requestPasswordReset, resetPassword } from "../services/authService";
import { parseApiError } from "../utils/apiError";
import "./Auth.css";
import "./AuthForm.css";

function RecoveryFrame({ eyebrow, children }) {
  useEffect(() => {
    let theme = "light";
    try {
      theme = localStorage.getItem("teamcanvas-theme") === "dark" ? "dark" : "light";
    } catch {
      // Keep the default light theme when local storage is unavailable.
    }
    document.documentElement.dataset.theme = theme;
    document.documentElement.style.colorScheme = theme;
  }, []);

  return (
    <div className="auth-login-page password-recovery-page">
      <div className="auth-login-overlay">
        <header className="auth-topbar">
          <Link to="/login" className="auth-brand">
            <span className="auth-brand-icon"><LockKeyhole size={20} /></span>
            <span>TeamCanvas</span>
          </Link>
          <Link to="/login" className="password-recovery-back"><ArrowLeft size={16} /> Back to login</Link>
        </header>
        <main className="password-recovery-main">
          <section className="auth-card auth-login-card password-recovery-card">
            <span className="auth-eyebrow">{eyebrow}</span>
            {children}
          </section>
        </main>
      </div>
    </div>
  );
}

export function ForgotPassword() {
  const [email, setEmail] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [sent, setSent] = useState(false);
  const [error, setError] = useState(null);

  async function handleSubmit(event) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await requestPasswordReset(email.trim());
      setSent(true);
    } catch (err) {
      setError(parseApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <RecoveryFrame eyebrow="ACCOUNT RECOVERY">
      <div className="password-recovery-icon"><Mail size={22} /></div>
      <h1>Forgot your password?</h1>
      <p className="auth-description">Enter the email address for your TeamCanvas account. We’ll send you a secure reset link.</p>
      {error && <div className="auth-alert" role="alert">{error.message}</div>}
      {sent ? (
        <div className="password-recovery-success" role="status">
          <CheckCircle2 size={20} />
          <span>If an account matches that email, a password reset link is on its way. Check your inbox.</span>
        </div>
      ) : (
        <form onSubmit={handleSubmit}>
          <label htmlFor="recovery-email">Email address</label>
          <div className="auth-input-wrap">
            <Mail size={18} />
            <input id="recovery-email" type="email" autoComplete="email" required maxLength={255}
              placeholder="you@example.com" value={email} onChange={(event) => setEmail(event.target.value)} />
          </div>
          <button className="auth-submit" type="submit" disabled={submitting}>
            {submitting ? <><span className="auth-spinner" aria-hidden="true" /> Sending link…</> : <>Send reset link <ArrowRight size={18} /></>}
          </button>
        </form>
      )}
      <p className="auth-card-footer"><Link to="/login">Return to log in</Link></p>
    </RecoveryFrame>
  );
}

export function ResetPassword() {
  const [searchParams] = useSearchParams();
  const token = searchParams.get("token") ?? "";
  const [password, setPassword] = useState("");
  const [confirmPassword, setConfirmPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [reset, setReset] = useState(false);
  const [error, setError] = useState(null);

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    if (!token) {
      setError({ message: "This reset link is missing its token. Request a new one.", fieldErrors: {} });
      return;
    }
    if (password !== confirmPassword) {
      setError({ message: "The passwords do not match.", fieldErrors: {} });
      return;
    }
    setSubmitting(true);
    try {
      await resetPassword({ token, password });
      setReset(true);
    } catch (err) {
      setError(parseApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <RecoveryFrame eyebrow="SET A NEW PASSWORD">
      <div className="password-recovery-icon"><LockKeyhole size={22} /></div>
      <h1>Choose a new password</h1>
      <p className="auth-description">Use at least 8 characters, including a letter and a number.</p>
      {error && <div className="auth-alert" role="alert">{error.message}</div>}
      {reset ? (
        <div className="password-recovery-success" role="status">
          <CheckCircle2 size={20} />
          <span>Your password has been changed. Sign in again on your other devices.</span>
        </div>
      ) : (
        <form onSubmit={handleSubmit}>
          <label htmlFor="new-password">New password</label>
          <div className="auth-input-wrap">
            <LockKeyhole size={18} />
            <input id="new-password" type="password" autoComplete="new-password" required minLength={8} maxLength={72}
              value={password} onChange={(event) => setPassword(event.target.value)} />
          </div>
          <label htmlFor="confirm-password">Confirm new password</label>
          <div className="auth-input-wrap">
            <LockKeyhole size={18} />
            <input id="confirm-password" type="password" autoComplete="new-password" required minLength={8} maxLength={72}
              value={confirmPassword} onChange={(event) => setConfirmPassword(event.target.value)} />
          </div>
          <button className="auth-submit" type="submit" disabled={submitting}>
            {submitting ? <><span className="auth-spinner" aria-hidden="true" /> Updating password…</> : <>Reset password <ArrowRight size={18} /></>}
          </button>
        </form>
      )}
      <p className="auth-card-footer"><Link to="/login">Return to log in</Link></p>
    </RecoveryFrame>
  );
}
