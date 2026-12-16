import { Navigate, Outlet, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext";
import "./AppLayout.css";

/**
 * Keeps logged-out visitors away from the app screens. This is a convenience for the user only:
 * the real protection is the backend, which rejects every request without a valid token.
 */
export default function ProtectedRoute() {
  const { status, isAuthenticated } = useAuth();
  const location = useLocation();

  // Still checking whether an old session can be restored: wait, do not redirect yet.
  if (status === "loading") {
    return (
      <div className="app-loading" role="status" aria-live="polite" aria-label="Loading TeamCanvas">
        <div className="app-loading__glow app-loading__glow--one" aria-hidden="true" />
        <div className="app-loading__glow app-loading__glow--two" aria-hidden="true" />

        <div className="app-loading__content">
          <div className="app-loading__brand">
            <span className="app-loading__logo" aria-hidden="true">
              <span className="app-loading__logo-grid"><i /><i /><i /><i /></span>
            </span>
            <span>Team<span>Canvas</span></span>
          </div>

          <div className="app-loading__visual" aria-hidden="true">
            <div className="app-loading__orbit app-loading__orbit--outer" />
            <div className="app-loading__orbit app-loading__orbit--inner" />
            <div className="app-loading__board">
              <div className="app-loading__board-top"><i /><i /><i /></div>
              <div className="app-loading__board-columns">
                <div className="app-loading__column">
                  <span className="app-loading__column-title" />
                  <span className="app-loading__task app-loading__task--violet"><i /><b /></span>
                  <span className="app-loading__task app-loading__task--cyan"><i /><b /></span>
                </div>
                <div className="app-loading__column">
                  <span className="app-loading__column-title" />
                  <span className="app-loading__task app-loading__task--orange"><i /><b /></span>
                  <span className="app-loading__task app-loading__task--violet"><i /><b /></span>
                </div>
                <div className="app-loading__column">
                  <span className="app-loading__column-title" />
                  <span className="app-loading__task app-loading__task--cyan"><i /><b /></span>
                  <span className="app-loading__task app-loading__task--orange"><i /><b /></span>
                </div>
              </div>
            </div>
            <div className="app-loading__float app-loading__float--check">✓</div>
            <div className="app-loading__float app-loading__float--spark">✦</div>
            <div className="app-loading__float app-loading__float--dot" />
          </div>

          <div className="app-loading__message">
            <p className="app-loading__eyebrow">YOUR TEAM, IN SYNC</p>
            <h1>Getting things in motion<span className="app-loading__ellipsis">…</span></h1>
            <p className="app-loading__subtext">Loading your workspace and projects</p>
            <div className="app-loading__progress" aria-hidden="true"><span /></div>
          </div>
        </div>
      </div>
    );
  }

  if (!isAuthenticated) {
    // "from" lets the login page send the user back to the page they wanted.
    return <Navigate to="/login" replace state={{ from: location }} />;
  }

  return <Outlet />;
}
