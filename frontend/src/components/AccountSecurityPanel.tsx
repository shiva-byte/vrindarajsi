"use client";

import { useSearchParams } from "next/navigation";
import { FormEvent, Suspense, useEffect, useState } from "react";
import { apiRequest } from "@/lib/api-client";

type Mode = "options" | "request-reset" | "request-verification" | "reset";
type Message = { success: boolean; message: string };

function AccountSecurityPanelContent({ email }: { email: string }) {
  const searchParams = useSearchParams();
  const queryMode = searchParams.get("mode");
  const queryToken = searchParams.get("token") ?? "";
  const [mode, setMode] = useState<Mode>(queryMode === "reset-password" && queryToken ? "reset" : "options");
  const [emailAddress, setEmailAddress] = useState(email);
  const [token, setToken] = useState(queryToken);
  const [password, setPassword] = useState("");
  const [message, setMessage] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(queryMode === "verify-email" && Boolean(queryToken));

  useEffect(() => {
    if (queryMode !== "verify-email" || !queryToken) return;
    void apiRequest<Message>("/auth/email/verification/confirm", { method: "POST", body: JSON.stringify({ token: queryToken }) }, false)
      .then((result) => setMessage(result.message))
      .catch((requestError: Error) => setError(requestError.message))
      .finally(() => setBusy(false));
    window.history.replaceState(null, "", "/account");
  }, [queryMode, queryToken]);

  const submit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    setMessage("");
    setBusy(true);
    try {
      if (mode === "request-reset") {
        const result = await apiRequest<Message>("/auth/password/reset/request", { method: "POST", body: JSON.stringify({ email: emailAddress }) }, false);
        setMessage(result.message);
      } else if (mode === "request-verification") {
        const result = await apiRequest<Message>("/auth/email/verification/request", { method: "POST", body: JSON.stringify({ email: emailAddress }) }, false);
        setMessage(result.message);
      } else if (mode === "reset") {
        const result = await apiRequest<Message>("/auth/password/reset/confirm", { method: "POST", body: JSON.stringify({ token, newPassword: password }) }, false);
        setMessage(result.message);
        setPassword("");
        setToken("");
        setMode("options");
        window.history.replaceState(null, "", "/account");
      }
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Unable to complete this account action.");
    } finally {
      setBusy(false);
    }
  };

  return <section className="account-auth-form account-security-panel" aria-label="Account security"><div className="panel-heading"><div><h2>{mode === "reset" ? "Choose a new password" : mode === "request-reset" ? "Reset password" : mode === "request-verification" ? "Verify email" : "Account security"}</h2><p>{mode === "reset" ? "Reset links expire and can only be used once." : "Request a secure link sent to your account email."}</p></div></div>{error && <p className="checkout-notice" role="alert">{error}</p>}{message && <p className="checkout-notice" role="status">{message}</p>}{mode === "options" && <div className="account-security-actions"><button className="auth-mode-switch" type="button" onClick={() => setMode("request-reset")}>Forgot password?</button><button className="auth-mode-switch" type="button" onClick={() => setMode("request-verification")}>Resend verification email</button></div>}{(mode === "request-reset" || mode === "request-verification") && <form onSubmit={submit}><label className="form-field"><span>Email address</span><input type="email" autoComplete="email" maxLength={320} required value={emailAddress} onChange={(event) => setEmailAddress(event.target.value)} /></label><button className="button button-primary" type="submit" disabled={busy}>{busy ? "Sending…" : "Send secure link"}</button><button className="auth-mode-switch" type="button" onClick={() => setMode("options")}>Back to sign in</button></form>}{mode === "reset" && <form onSubmit={submit}><label className="form-field"><span>New password</span><input type="password" autoComplete="new-password" minLength={12} maxLength={72} required value={password} onChange={(event) => setPassword(event.target.value)} /></label><button className="button button-primary" type="submit" disabled={busy}>{busy ? "Updating…" : "Reset password"}</button></form>}{queryMode === "verify-email" && busy && <p role="status">Verifying your email…</p>}</section>;
}

export default function AccountSecurityPanel({ email = "" }: { email?: string }) {
  return <Suspense fallback={null}><AccountSecurityPanelContent email={email} /></Suspense>;
}
