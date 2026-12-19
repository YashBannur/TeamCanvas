import { useEffect, useRef, useState } from "react";

const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID;
const GOOGLE_SCRIPT_ID = "google-identity-services";

export default function GoogleSignInButton({ onCredential, onError, theme = "outline", disabled = false }) {
  const buttonRef = useRef(null);
  const credentialHandler = useRef(onCredential);
  const errorHandler = useRef(onError);
  const [ready, setReady] = useState(false);
  credentialHandler.current = onCredential;
  errorHandler.current = onError;

  useEffect(() => {
    if (!GOOGLE_CLIENT_ID) {
      errorHandler.current?.(new Error("Google sign-in is not configured for this deployment."));
      return undefined;
    }

    let cancelled = false;
    const initialize = () => {
      if (cancelled || !window.google?.accounts?.id || !buttonRef.current) return;
      buttonRef.current.replaceChildren();
      window.google.accounts.id.initialize({
        client_id: GOOGLE_CLIENT_ID,
        callback: (response) => {
          if (response.credential) credentialHandler.current?.(response.credential);
          else errorHandler.current?.(new Error("Google did not return a sign-in credential."));
        },
        auto_select: false,
        cancel_on_tap_outside: true,
      });
      window.google.accounts.id.renderButton(buttonRef.current, {
        type: "standard",
        theme,
        size: "large",
        shape: "rectangular",
        text: "continue_with",
        width: Math.max(220, Math.floor(buttonRef.current.getBoundingClientRect().width)),
        logo_alignment: "left",
      });
      setReady(true);
    };

    if (window.google?.accounts?.id) {
      initialize();
      return () => { cancelled = true; };
    }

    let script = document.getElementById(GOOGLE_SCRIPT_ID);
    if (!script) {
      script = document.createElement("script");
      script.id = GOOGLE_SCRIPT_ID;
      script.src = "https://accounts.google.com/gsi/client";
      script.async = true;
      script.defer = true;
      document.head.appendChild(script);
    }
    script.addEventListener("load", initialize);
    const handleScriptError = () => errorHandler.current?.(new Error("Google sign-in could not load. Please try again."));
    script.addEventListener("error", handleScriptError, { once: true });
    return () => {
      cancelled = true;
      script.removeEventListener("load", initialize);
      script.removeEventListener("error", handleScriptError);
    };
  }, [theme]);

  return (
    <div className={`google-signin ${disabled ? "is-disabled" : ""}`} aria-busy={!ready}>
      <div ref={buttonRef} />
      {disabled && <div className="google-signin-blocker" aria-hidden="true" />}
    </div>
  );
}
