"use client";

import Link from "next/link";
import { ArrowRight, Box, LogOut, RotateCcw, UserRound } from "lucide-react";
import { FormEvent, useEffect, useState } from "react";
import ShopPageFrame from "@/components/ShopPageFrame";
import AccountSecurityPanel from "@/components/AccountSecurityPanel";
import { apiRequest, currentApiUser, signIn, signOut, signUp, type ApiUser } from "@/lib/api-client";

type AccountOrder = { id: string; orderNumber: string; createdAt: string; orderStatus: string; paymentStatus: string; totalMinor: number; currency: string; items: { id: string; productName: string; sku: string; variant: string; quantity: number }[] };
type ApiReturn = { id: string; orderNumber: string; reason: string; status: string; createdAt: string; items: { orderItemId: string; productName: string; quantity: number }[] };
type AccountShipment = { id: string; orderId: string; orderNumber: string; provider: string; providerReference: string | null; trackingNumber: string | null; status: string; createdAt: string };
function formatMinor(amount: number, currency: string) {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency }).format(amount / 100);
}

export default function AccountPage() {
  const [section, setSection] = useState("Orders");
  const [user, setUser] = useState<ApiUser | null>(null);
  const [authReady, setAuthReady] = useState(false);
  const [authMode, setAuthMode] = useState<"login" | "register">("login");
  const [orders, setOrders] = useState<AccountOrder[]>([]);
  const [apiReturns, setApiReturns] = useState<ApiReturn[]>([]);
  const [selectedOrder, setSelectedOrder] = useState("");
  const [selectedOrderItem, setSelectedOrderItem] = useState("");
  const [reason, setReason] = useState("Size or fit");
  const [formError, setFormError] = useState("");
  const [formMessage, setFormMessage] = useState("");
  const [trackingOrderId, setTrackingOrderId] = useState("");
  const [trackingShipments, setTrackingShipments] = useState<AccountShipment[]>([]);
  const [trackingLoading, setTrackingLoading] = useState(false);

  useEffect(() => {
    let active = true;
    void currentApiUser().then((currentUser) => {
      if (active) setUser(currentUser);
    }).catch(() => {
      if (active) setUser(null);
    }).finally(() => {
      if (active) setAuthReady(true);
    });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!user) return;
    let active = true;
    if (section === "Orders") {
      void apiRequest<AccountOrder[]>("/customer/orders").then((result) => { if (active) setOrders(result); }).catch((error: Error) => { if (active) setFormError(error.message); });
    }
    if (section === "Returns") {
      void apiRequest<ApiReturn[]>("/customer/returns").then((result) => { if (active) setApiReturns(result); }).catch((error: Error) => { if (active) setFormError(error.message); });
    }
    return () => { active = false; };
  }, [section, user]);

  const submitAuth = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setFormError("");
    setFormMessage("");
    const form = new FormData(event.currentTarget);
    try {
      const email = String(form.get("email") ?? "");
      const password = String(form.get("password") ?? "");
      const authenticated = authMode === "register"
        ? await signUp(email, password, String(form.get("displayName") ?? ""))
        : await signIn(email, password);
      setUser(authenticated);
      setFormMessage(authMode === "register" ? "Account created." : "You are signed in.");
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Unable to sign in.");
    }
  };

  const handleSignOut = async () => {
    await signOut();
    setUser(null);
    setOrders([]);
    setApiReturns([]);
    setSection("Orders");
  };

  const loadTracking = async () => {
    const orderId = trackingOrderId || orders[0]?.id;
    if (!orderId) return;
    setTrackingOrderId(orderId);
    setTrackingLoading(true);
    setFormError("");
    try {
      setTrackingShipments(await apiRequest<AccountShipment[]>(`/customer/orders/${orderId}/shipments`));
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Unable to load shipment tracking.");
    } finally {
      setTrackingLoading(false);
    }
  };

  const createReturn = async () => {
    setFormError("");
    setFormMessage("");
    if (!selectedOrder || !selectedOrderItem) {
      setFormError("Choose a delivered order item first.");
      return;
    }
    if (!user) return;
    try {
      await apiRequest<ApiReturn>("/customer/returns", {
        method: "POST",
        body: JSON.stringify({ orderId: selectedOrder, reason, items: [{ orderItemId: selectedOrderItem, quantity: 1 }] }),
      });
      const refreshed = await apiRequest<ApiReturn[]>("/customer/returns");
      setApiReturns(refreshed);
      setFormMessage("Return request submitted.");
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Unable to request a return.");
    }
  };

  const visibleOrders = orders;
  const eligibleOrders = visibleOrders.filter((order) => order.orderStatus === "DELIVERED" || order.orderStatus === "COMPLETED");
  const selectedOrderRecord = visibleOrders.find((order) => order.id === selectedOrder) ?? eligibleOrders[0];
  const selectedLine = selectedOrderRecord?.items.find((item) => item.id === selectedOrderItem) ?? selectedOrderRecord?.items[0];

  if (!authReady) return <ShopPageFrame><div className="flow-loading" role="status">Checking your account…</div></ShopPageFrame>;

  return <ShopPageFrame><div className="flow-title"><div><p className="eyebrow">Your vrindarajsi</p><h1>Account & orders</h1><p>{user ? `Signed in as ${user.email}` : "Sign in to view your orders and manage returns."}</p></div>{user && <button className="button button-outline" type="button" onClick={handleSignOut}><LogOut size={15} /> Sign out</button>}</div>
    {!user && <form className="account-auth-form" onSubmit={submitAuth}><div className="panel-heading"><div><h2>{authMode === "login" ? "Sign in" : "Create account"}</h2><p>Passwords are securely hashed by the store API.</p></div><span className="preview-status">Customer account</span></div>{authMode === "register" && <label className="form-field"><span>Name</span><input name="displayName" autoComplete="name" minLength={2} maxLength={160} required /></label>}<label className="form-field"><span>Email address</span><input name="email" type="email" autoComplete="email" maxLength={320} required /></label><label className="form-field"><span>Password</span><input name="password" type="password" autoComplete={authMode === "login" ? "current-password" : "new-password"} minLength={12} maxLength={72} required /></label><button className="button button-primary" type="submit">{authMode === "login" ? "Sign in" : "Create account"} <ArrowRight size={14} /></button><button className="auth-mode-switch" type="button" onClick={() => { setAuthMode(authMode === "login" ? "register" : "login"); setFormError(""); }}>{authMode === "login" ? "New here? Create an account" : "Already registered? Sign in"}</button></form>}
    <AccountSecurityPanel key={user?.email ?? "guest"} email={user?.email ?? ""} />
    {formError && <p className="checkout-notice" role="alert">{formError}</p>}{formMessage && <p className="checkout-notice" role="status">{formMessage}</p>}
    {user && <div className="account-layout"><nav className="account-tabs" aria-label="Account sections">{[{ label: "Orders", icon: Box }, { label: "Returns", icon: RotateCcw }, { label: "Profile", icon: UserRound }].map(({ label, icon: Icon }) => <button type="button" key={label} className={section === label ? "account-tab active" : "account-tab"} onClick={() => { setSection(label); setFormError(""); }}><Icon size={16} />{label}<ArrowRight size={14} /></button>)}</nav><section className="account-content">
      {section === "Orders" && <><div className="panel-heading"><div><h2>Order history</h2><p>Orders placed with this account</p></div></div>{visibleOrders.length ? visibleOrders.map((order) => <article className="account-order" key={order.id}><div className="account-order-icon"><Box size={18} /></div><div className="account-order-info"><strong>{order.orderNumber}</strong><span>{new Date(order.createdAt).toLocaleDateString("en-IN")} · {formatMinor(order.totalMinor, order.currency)}</span></div><span className={`status-chip ${order.orderStatus === "DELIVERED" ? "success" : "info"}`}><i />{order.orderStatus}</span><button className="account-order-action" type="button" onClick={() => { setSelectedOrder(order.id); setSection("Returns"); setSelectedOrderItem(order.items[0]?.id ?? ""); }}>Request return <ArrowRight size={14} /></button></article>) : <div className="account-empty"><Box size={22} /><p>No orders yet.</p><Link className="text-link" href="/#shop">Explore the collection <ArrowRight size={14} /></Link></div>}</>}
      {section === "Returns" && <><div className="panel-heading"><div><h2>Returns</h2><p>Eligible orders depend on the configured return window.</p></div></div>{eligibleOrders.length ? <><label className="form-field"><span>Delivered order</span><select value={selectedOrderRecord?.id ?? ""} onChange={(event) => { setSelectedOrder(event.target.value); setSelectedOrderItem(""); }}>{eligibleOrders.map((order) => <option value={order.id} key={order.id}>{order.orderNumber}</option>)}</select></label><label className="form-field"><span>Item</span><select value={selectedLine?.id ?? ""} onChange={(event) => setSelectedOrderItem(event.target.value)}>{selectedOrderRecord?.items.map((item) => <option value={item.id} key={item.id}>{item.productName} · {item.variant} · Qty {item.quantity}</option>)}</select></label><label className="form-field"><span>Reason</span><select value={reason} onChange={(event) => setReason(event.target.value)}><option>Size or fit</option><option>Changed my mind</option><option>Item arrived damaged</option><option>Other</option></select></label><button className="button button-primary" type="button" onClick={() => void createReturn()}>Request return <ArrowRight size={15} /></button></> : <div className="account-empty"><RotateCcw size={22} /><p>No delivered orders are eligible for a return request.</p></div>}{apiReturns.map((request) => <div className="return-row" key={request.id}><span><strong>{request.orderNumber}</strong><small>{request.reason} · {request.items.map((item) => item.productName).join(", ")}</small></span><em>{request.status}</em></div>)}</>}
      {section === "Orders" && user && <section className="account-shipment-tracking"><div className="panel-heading"><div><h2>Shipment tracking</h2><p>Carrier updates are separate from payment status.</p></div></div><div className="form-field"><span>Order</span><select value={trackingOrderId || orders[0]?.id || ""} onChange={(event) => { setTrackingOrderId(event.target.value); setTrackingShipments([]); }}><option value="" disabled>Select an order</option>{orders.map((order) => <option value={order.id} key={order.id}>{order.orderNumber}</option>)}</select></div><button className="button button-outline" type="button" disabled={!orders.length || trackingLoading} onClick={() => void loadTracking()}>{trackingLoading ? "Loading tracking…" : "Track shipment"} <ArrowRight size={14} /></button>{trackingShipments.map((shipment) => <div className="return-row" key={shipment.id}><span><strong>{shipment.status.replaceAll("_", " ")}</strong><small>{shipment.trackingNumber ? `AWB ${shipment.trackingNumber}` : `Reference ${shipment.providerReference ?? "pending"}`}</small></span><em>{shipment.provider}</em></div>)}{trackingOrderId && !trackingLoading && trackingShipments.length === 0 && <p className="management-note">No shipment tracking is available for this order yet.</p>}</section>}
      {section === "Profile" && <><div className="panel-heading"><div><h2>Profile</h2><p>Account details are secured by the API.</p></div></div>{user ? <div className="account-auth-notice"><UserRound size={22} /><div><strong>{user.displayName}</strong><p>{user.email}</p><small>Email verification: {user.emailVerified ? "Verified" : "Pending"}</small></div></div> : <div className="account-auth-notice"><UserRound size={22} /><div><strong>Sign in to access your profile</strong><p>Your addresses and account settings are available after authentication.</p></div></div>}<Link className="button button-outline" href="/contact">Contact store support <ArrowRight size={14} /></Link></>}
    </section></div>}
  </ShopPageFrame>;
}