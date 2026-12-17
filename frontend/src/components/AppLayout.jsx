import { useState } from 'react';
import { Outlet } from 'react-router-dom';
import Sidebar from './Sidebar';
import Topbar from './Topbar';
import PresenceConnection from './PresenceConnection';
import './AppLayout.css';

const SPOTLIGHT_SELECTOR = '.workspace-card, .project-card, .analytics-metric, .analytics-chart-card';

function updateCardSpotlight(event) {
  const card = event.target instanceof Element
    ? event.target.closest(SPOTLIGHT_SELECTOR)
    : null;

  if (!card) return;

  const bounds = card.getBoundingClientRect();
  card.style.setProperty('--spotlight-x', `${event.clientX - bounds.left}px`);
  card.style.setProperty('--spotlight-y', `${event.clientY - bounds.top}px`);
}

export default function AppLayout() {
  const [mobileDrawerOpen, setMobileDrawerOpen] = useState(false);

  return (
    <div className="app-shell" onPointerMove={updateCardSpotlight}>
      <PresenceConnection />
      {mobileDrawerOpen && (
        <div
          className="mobile-drawer-backdrop"
          onClick={() => setMobileDrawerOpen(false)}
          role="presentation"
        />
      )}

      <Sidebar
        isOpen={mobileDrawerOpen}
        onClose={() => setMobileDrawerOpen(false)}
      />

      <div className="main-wrapper">
        <Topbar onOpenMobileMenu={() => setMobileDrawerOpen(true)} />
        <main className="content-area">
          <Outlet />
        </main>
      </div>
    </div>
  );
}
