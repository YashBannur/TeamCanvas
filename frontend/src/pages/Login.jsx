import { useCallback, useEffect, useState } from "react";
import { Link, Navigate, useLocation } from "react-router-dom";
import {
  ArrowRight,
  CheckCircle2,
  Circle,
  Eye,
  EyeOff,
  FolderKanban,
  LockKeyhole,
  Mail,
  Moon,
  PanelsTopLeft,
  Sparkles,
  Sun,
  Users,
} from "lucide-react";
import { useAuth } from "../context/AuthContext";
import GoogleSignInButton from "../components/GoogleSignInButton";
import { parseApiError } from "../utils/apiError";
import "./Auth.css";
import "./AuthForm.css";

const THEME_STORAGE_KEY = "teamcanvas-theme";

function getSavedTheme() {
  try {
    return localStorage.getItem(THEME_STORAGE_KEY) === "dark" ? "dark" : "light";
  } catch {
    return "light";
  }
}

export default function Login() {
  const { status, isAuthenticated, login, loginWithCode, loginWithGoogle, requestLoginCode } = useAuth();
  const location = useLocation();

  const [showPassword, setShowPassword] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [loginMode, setLoginMode] = useState("password");
  const [code, setCode] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [googleSubmitting, setGoogleSubmitting] = useState(false);
  const [error, setError] = useState(null);
  const [theme, setTheme] = useState(getSavedTheme);

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    document.documentElement.style.colorScheme = theme;
    try {
      localStorage.setItem(THEME_STORAGE_KEY, theme);
    } catch {
      // The selected theme still applies for this visit if storage is unavailable.
    }
  }, [theme]);

  // The route guard (next step) sends people here with "state.from"; after login they return to that page.
  const redirectTo = location.state?.from?.pathname ?? "/dashboard";
  const notice = location.state?.notice;

  const fieldErrors = error?.fieldErrors ?? {};
  const showAlert = error && Object.keys(fieldErrors).length === 0;

  const handleGoogleCredential = useCallback(async (credential) => {
    setError(null);
    setGoogleSubmitting(true);
    try {
      await loginWithGoogle(credential);
    } catch (err) {
      setError(parseApiError(err));
      setGoogleSubmitting(false);
    }
  }, [loginWithGoogle]);

  const handleGoogleError = useCallback((err) => {
    setError({ message: err.message, fieldErrors: {} });
  }, []);

  // Still checking for an old session: show nothing instead of flashing the form.
  if (status === "loading") {
    return null;
  }

  // Already logged in (or just logged in): leave this page.
  if (isAuthenticated) {
    return <Navigate to={redirectTo} replace />;
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login({ email: email.trim(), password });
      // On success the page redirects by itself (see the <Navigate> above).
    } catch (err) {
      setError(parseApiError(err));
      setSubmitting(false);
    }
  }

  async function handleRequestCode(event) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await requestLoginCode(email.trim());
      setLoginMode("code");
    } catch (err) {
      setError(parseApiError(err));
    } finally {
      setSubmitting(false);
    }
  }

  async function handleVerifyCode(event) {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await loginWithCode({ email: email.trim(), code: code.trim() });
    } catch (err) {
      setError(parseApiError(err));
      setSubmitting(false);
    }
  }

  return (
    <div className="auth-login-page">
      <div className="auth-login-overlay">
        <header className="auth-topbar">
          <Link to="/" className="auth-brand">
            <span className="auth-brand-icon">
              <PanelsTopLeft size={21} />
            </span>
            <span>TeamCanvas</span>
          </Link>

          <div className="auth-login-tools">
            <button
              type="button"
              className="auth-theme-switch"
              onClick={() => setTheme((current) => current === "dark" ? "light" : "dark")}
              aria-label={theme === "dark" ? "Switch to light mode" : "Switch to dark mode"}
              aria-pressed={theme === "dark"}
            >
              {theme === "dark" ? <Sun size={17} /> : <Moon size={17} />}
              <span>{theme === "dark" ? "Light mode" : "Dark mode"}</span>
            </button>
            <p>
              Don't have an account? <Link to="/register">Sign up</Link>
            </p>
          </div>
        </header>

        <main className="auth-login-main">
          <aside className="auth-login-showcase" aria-label="TeamCanvas workspace preview">
            <div className="auth-showcase-copy">
              <span className="auth-showcase-kicker"><Sparkles size={15} /> MADE FOR TEAMS THAT MOVE</span>
              <h2>Big ideas move <span>better together.</span></h2>
              <p>Bring projects, people, and daily progress into one clear workspace.</p>
            </div>

            <div className="auth-dashboard-preview" aria-hidden="true">
              <div className="auth-preview-topbar">
                <div className="auth-preview-dots"><i /><i /><i /></div>
                <span>TEAMCANVAS / WORKSPACE</span>
                <span className="auth-preview-avatar">Y</span>
              </div>
              <div className="auth-preview-content">
                <div className="auth-preview-heading">
                  <div>
                    <small>MONDAY, 9:41 AM</small>
                    <strong>Good morning, Yash</strong>
                  </div>
                  <span className="auth-preview-live"><i /> Team online</span>
                </div>
                <div className="auth-preview-metrics">
                  <div><small>Active projects</small><strong>08</strong><span>Across your workspace</span></div>
                  <div><small>Tasks completed</small><strong>24</strong><span className="auth-preview-positive">↑ Moving forward</span></div>
                </div>
                <div className="auth-preview-task-head"><strong>Team focus</strong><span>This week <Circle size={12} /></span></div>
                <div className="auth-preview-task"><CheckCircle2 size={16} /><span>Shape the product launch</span><i className="auth-preview-tag violet">DESIGN</i></div>
                <div className="auth-preview-task"><Circle size={16} /><span>Review sprint priorities</span><i className="auth-preview-tag cyan">PLANNING</i></div>
                <div className="auth-preview-task"><Circle size={16} /><span>Share the latest build</span><i className="auth-preview-tag orange">DEVELOPMENT</i></div>
              </div>
            </div>

            <div className="auth-showcase-float auth-showcase-float--team" aria-hidden="true">
              <span className="auth-showcase-float-icon"><Users size={16} /></span>
              <span><strong>Your team, in sync</strong><small>One shared view of the work</small></span>
              <i className="auth-showcase-online" />
            </div>
            <div className="auth-showcase-float auth-showcase-float--project" aria-hidden="true">
              <span className="auth-showcase-float-icon cyan"><FolderKanban size={16} /></span>
              <span><strong>Project momentum</strong><small>Progress you can see</small></span>
              <span className="auth-showcase-progress"><i /></span>
            </div>
          </aside>

          <section className="auth-card auth-login-card">
            <span className="auth-eyebrow">WELCOME BACK</span>

            <h1>Log in to your account</h1>
            <p className="auth-description">
              Continue to TeamCanvas and pick up where you left off.
            </p>

            {notice && <div className="auth-notice" role="status">{notice}</div>}
            {showAlert && <div className="auth-alert" role="alert">{error.message}</div>}

            <form onSubmit={loginMode === "password" ? handleSubmit : loginMode === "request" ? handleRequestCode : handleVerifyCode} noValidate>
              <label htmlFor="login-email">Email address</label>
              <div className={`auth-input-wrap ${fieldErrors.email ? "has-error" : ""}`}>
                <Mail size={18} />
                <input
                  id="login-email"
                  type="email"
                  placeholder="you@example.com"
                  value={email}
                  onChange={(event) => setEmail(event.target.value)}
                  autoComplete="email"
                  aria-invalid={Boolean(fieldErrors.email)}
                  aria-describedby={fieldErrors.email ? "login-email-error" : undefined}
                  required
                />
              </div>
              {fieldErrors.email && (
                <p className="auth-field-error" id="login-email-error">{fieldErrors.email}</p>
              )}

              {loginMode === "password" && <>
              <label htmlFor="login-password">Password</label>
              <div className={`auth-input-wrap ${fieldErrors.password ? "has-error" : ""}`}>
                <LockKeyhole size={18} />
                <input
                  id="login-password"
                  type={showPassword ? "text" : "password"}
                  placeholder="Enter your password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  aria-invalid={Boolean(fieldErrors.password)}
                  aria-describedby={fieldErrors.password ? "login-password-error" : undefined}
                  required
                />
                <button
                  type="button"
                  className="auth-icon-button"
                  onClick={() => setShowPassword((value) => !value)}
                  aria-label={showPassword ? "Hide password" : "Show password"}
                >
                  {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                </button>
              </div>
              {fieldErrors.password && (
                <p className="auth-field-error" id="login-password-error">{fieldErrors.password}</p>
              )}

              <p className="auth-forgot-link"><Link to="/forgot-password">Forgot password?</Link></p>
              </>}

              {loginMode === "code" && <>
                <label htmlFor="login-code">Email code</label>
                <div className="auth-input-wrap">
                  <Mail size={18} />
                  <input id="login-code" inputMode="numeric" autoComplete="one-time-code"
                    placeholder="Enter your 6-digit code" value={code}
                    onChange={(event) => setCode(event.target.value.replace(/\D/g, "").slice(0, 6))}
                    pattern="[0-9]{6}" maxLength={6} required />
                </div>
                <p className="auth-description">If an account matches, a code has been sent. It expires in 5 minutes.</p>
              </>}

              <button className="auth-submit" type="submit" disabled={submitting}>
                {submitting ? (
                  <>
                    <span className="auth-spinner" aria-hidden="true" /> {loginMode === "request" ? "Sending code…" : loginMode === "code" ? "Verifying…" : "Logging in…"}
                  </>
                ) : (
                  <>
                    {loginMode === "request" ? "Email me a code" : loginMode === "code" ? "Verify and log in" : "Log in"} <ArrowRight size={18} />
                  </>
                )}
              </button>
            </form>

            <div className="auth-divider"><span /><small>or continue with</small><span /></div>
            <GoogleSignInButton
              onCredential={handleGoogleCredential}
              onError={handleGoogleError}
              theme={theme === "dark" ? "filled_black" : "outline"}
              disabled={submitting || googleSubmitting}
            />
            {googleSubmitting && <p className="google-signin-status" role="status">Signing in with Google…</p>}

            {loginMode === "password" ? (
              <button type="button" className="auth-card-footer auth-mode-switch"
                onClick={() => setLoginMode("request")}>Log in with an email code</button>
            ) : (
              <button type="button" className="auth-card-footer auth-mode-switch"
                onClick={() => { setLoginMode("password"); setCode(""); setError(null); }}>Use your password</button>
            )}
            {loginMode === "code" && <button type="button" className="auth-mode-resend"
              onClick={handleRequestCode} disabled={submitting}>Send another code</button>}

            <p className="auth-card-footer">
              Don't have an account? <Link to="/register">Sign up</Link>
            </p>
          </section>
        </main>
      </div>
    </div>
  );
}
