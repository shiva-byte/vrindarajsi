"use client";

import { ArrowDownToLine, Plus } from "lucide-react";
import { FormEvent, useEffect, useMemo, useState } from "react";
import { apiDownload, apiRequest } from "@/lib/api-client";
import { t } from "@/lib/i18n";

type Customer = { id: string; displayName: string; email: string; active: boolean; createdAt: string; orderCount: number };
type CustomerPage = { content: Customer[]; totalElements: number; totalPages: number };
type StaffUser = { id: string; email: string; displayName: string; role: string; active: boolean; createdAt: string };
type ReturnRequest = { id: string; orderNumber: string; reason: string; status: string; currency: string; eligibleRefundMinor: number; createdAt: string; items: { orderItemId: string; productName: string; quantity: number }[] };
type Refund = { id: string; returnRequestId: string; orderNumber: string; providerReference: string | null; amountMinor: number; currency: string; status: string; finalForReturn: boolean; note: string | null; createdAt: string };
type AuditEvent = { id: string; actorEmail: string | null; createdAt: string; ipAddress: string | null; action: string; resourceType: string; resourceId: string | null; oldValue: unknown; newValue: unknown };
type AuditResult = { events: { content: AuditEvent[]; totalElements: number; totalPages: number; number: number }; note: string };
type Dashboard = { timezone: string; generatedAt: string; paidSalesTodayMinor: number; paidSalesThisMonthMinor: number; ordersToday: number; pendingPaymentOrders: number; processingOrders: number; deliveredOrders: number; returnRequests: number; failedPayments: number; newCustomersThisMonth: number; lowStockVariants: number; outOfStockVariants: number; currency: string | null; note: string };
type Role = "STORE_ADMIN" | "CATALOG_MANAGER" | "ORDER_MANAGER";

const formatMoney = (amount: number, currency: string | null) => currency ? new Intl.NumberFormat("en-IN", { style: "currency", currency }).format(amount / 100) : "Not configured";
const returnTransitions: Record<string, string[]> = { REQUESTED: ["APPROVED", "REJECTED", "CANCELLED"], APPROVED: ["PICKUP_SCHEDULED", "RECEIVED", "CANCELLED"], PICKUP_SCHEDULED: ["RECEIVED", "CANCELLED"] };

export default function AdminLiveOperationsPanel({ section, userRole }: { section: string; userRole?: string }) {
  const [customers, setCustomers] = useState<Customer[]>([]);
  const [customerTotal, setCustomerTotal] = useState(0);
  const [staff, setStaff] = useState<StaffUser[]>([]);
  const [returns, setReturns] = useState<ReturnRequest[]>([]);
  const [refundsByReturn, setRefundsByReturn] = useState<Record<string, Refund[]>>({});
  const [refundAmounts, setRefundAmounts] = useState<Record<string, string>>({});
  const [finalRefunds, setFinalRefunds] = useState<Record<string, boolean>>({});
  const [refundKeys, setRefundKeys] = useState<Record<string, string>>({});
  const [auditResult, setAuditResult] = useState<AuditResult | null>(null);
  const [dashboard, setDashboard] = useState<Dashboard | null>(null);
  const [query, setQuery] = useState("");
  const [loadedSection, setLoadedSection] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [displayName, setDisplayName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [role, setRole] = useState<Role>("CATALOG_MANAGER");
  const [auditActor, setAuditActor] = useState("");
  const [auditAction, setAuditAction] = useState("");
  const [auditResource, setAuditResource] = useState("");
  const [auditFrom, setAuditFrom] = useState("");
  const [auditTo, setAuditTo] = useState("");
  const [reportType, setReportType] = useState("SALES");

  useEffect(() => {
    let active = true;
    const request = section === "Customers"
      ? apiRequest<CustomerPage>(`/admin/customers?page=0&pageSize=100&query=${encodeURIComponent(query)}`).then((result) => { if (active) { setError(""); setCustomers(result.content); setCustomerTotal(result.totalElements); } })
      : section === "Team"
        ? apiRequest<StaffUser[]>("/admin/users").then((result) => { if (active) { setError(""); setStaff(result); } })
        : section === "Returns"
          ? apiRequest<ReturnRequest[]>("/admin/returns").then(async (result) => {
              const refundLists = await Promise.all(result.map((item) => apiRequest<Refund[]>(`/admin/returns/${item.id}/refunds`).catch(() => [])));
              if (active) {
                setError("");
                setReturns(result);
                setRefundsByReturn(Object.fromEntries(result.map((item, index) => [item.id, refundLists[index]])));
                setRefundAmounts(Object.fromEntries(result.map((item) => [item.id, String(item.eligibleRefundMinor)])));
                setFinalRefunds(Object.fromEntries(result.map((item) => [item.id, true])));
              }
            })
          : section === "Audit logs"
            ? apiRequest<AuditResult>("/admin/audit-events?page=0&pageSize=50").then((result) => { if (active) { setError(""); setAuditResult(result); } })
            : section === "Reports" && userRole === "CATALOG_MANAGER"
              ? Promise.resolve().then(() => { if (active) { setError(""); setDashboard(null); } })
          : apiRequest<Dashboard>("/admin/reports/dashboard").then((result) => { if (active) { setError(""); setDashboard(result); } });
    void request.catch((requestError: Error) => { if (active) setError(requestError.message); }).finally(() => { if (active) setLoadedSection(section); });
    return () => { active = false; };
  }, [section, query, userRole]);

  const filteredCustomers = useMemo(() => customers.filter((customer) => `${customer.displayName} ${customer.email}`.toLowerCase().includes(query.toLowerCase())), [customers, query]);

  const downloadCustomers = async () => {
    setError("");
    try {
      const blob = await apiDownload("/admin/customers/export");
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = "vrindarajsi-customers.csv";
      link.click();
      URL.revokeObjectURL(url);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Unable to export customers.");
    }
  };

  const setCustomerActive = (customer: Customer) => {
    setError("");
    void apiRequest<Customer>(`/admin/customers/${customer.id}/active`, { method: "PATCH", body: JSON.stringify({ active: !customer.active }) })
      .then((updated) => setCustomers((current) => current.map((item) => item.id === updated.id ? updated : item)))
      .catch((requestError: Error) => setError(requestError.message));
  };

  const createStaff = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setError("");
    void apiRequest<StaffUser>("/admin/users", { method: "POST", body: JSON.stringify({ displayName, email, password, role }) }).then((user) => {
      setStaff((current) => [user, ...current]);
      setDisplayName("");
      setEmail("");
      setPassword("");
    }).catch((requestError: Error) => setError(requestError.message));
  };

  const changeRole = (user: StaffUser, nextRole: Role) => {
    setError("");
    void apiRequest<StaffUser>(`/admin/users/${user.id}/role`, { method: "PATCH", body: JSON.stringify({ role: nextRole }) }).then((updated) => setStaff((current) => current.map((item) => item.id === updated.id ? updated : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const deactivate = (user: StaffUser) => {
    setError("");
    void apiRequest<StaffUser>(`/admin/users/${user.id}/deactivate`, { method: "PATCH" }).then((updated) => setStaff((current) => current.map((item) => item.id === updated.id ? updated : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const requestPasswordReset = (user: StaffUser) => {
    setError("");
    setNotice("");
    void apiRequest<{ message: string }>("/auth/password/reset/request", {
      method: "POST",
      body: JSON.stringify({ email: user.email }),
    }, false).then((result) => setNotice(result.message)).catch((requestError: Error) => setError(requestError.message));
  };

  const updateReturn = (returnRequest: ReturnRequest, status: string) => {
    setError("");
    void apiRequest<ReturnRequest>(`/admin/returns/${returnRequest.id}`, { method: "PATCH", body: JSON.stringify({ status, note: `Updated to ${status} from admin workspace.` }) }).then((updated) => setReturns((current) => current.map((item) => item.id === updated.id ? updated : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const requestRefund = (returnRequest: ReturnRequest) => {
    const amountMinor = Number(refundAmounts[returnRequest.id] ?? returnRequest.eligibleRefundMinor);
    if (!Number.isSafeInteger(amountMinor) || amountMinor < 1 || amountMinor > returnRequest.eligibleRefundMinor) {
      setError("Enter a positive refund amount no greater than the eligible returned-item value.");
      return;
    }
    setError("");
    const idempotencyKey = refundKeys[returnRequest.id] ?? crypto.randomUUID();
    setRefundKeys((current) => ({ ...current, [returnRequest.id]: idempotencyKey }));
    void apiRequest<Refund>(`/admin/returns/${returnRequest.id}/refunds`, { method: "POST", body: JSON.stringify({ amountMinor, finalForReturn: Boolean(finalRefunds[returnRequest.id]), idempotencyKey, note: "Refund requested from admin workspace" }) }).then((refund) => {
      setRefundsByReturn((current) => ({ ...current, [returnRequest.id]: [refund, ...(current[returnRequest.id] ?? [])] }));
      if (refund.finalForReturn && refund.status === "PROCESSED") setReturns((current) => current.map((item) => item.id === returnRequest.id ? { ...item, status: "REFUNDED" } : item));
      setRefundKeys((current) => { const next = { ...current }; delete next[returnRequest.id]; return next; });
    }).catch((requestError: Error) => setError(requestError.message));
  };

  const searchAudit = (event: FormEvent<HTMLFormElement>, page = 0) => {
    event.preventDefault();
    setError("");
    const params = new URLSearchParams({ page: String(page), pageSize: "50" });
    if (auditActor.trim()) params.set("actorEmail", auditActor.trim());
    if (auditAction.trim()) params.set("action", auditAction.trim());
    if (auditResource.trim()) params.set("resourceType", auditResource.trim());
    if (auditFrom) params.set("from", new Date(auditFrom).toISOString());
    if (auditTo) params.set("to", new Date(auditTo).toISOString());
    void apiRequest<AuditResult>(`/admin/audit-events?${params.toString()}`).then(setAuditResult).catch((requestError: Error) => setError(requestError.message));
  };

  const exportReport = () => {
    if (!dashboard) return;
    const rows = [
      ["Metric", "Value", "Currency / note"],
      ["Paid sales today", String(dashboard.paidSalesTodayMinor), dashboard.currency ?? "Store currency not configured"],
      ["Paid sales this month", String(dashboard.paidSalesThisMonthMinor), dashboard.currency ?? "Store currency not configured"],
      ["Orders today", String(dashboard.ordersToday), "orders"],
      ["Pending payment orders", String(dashboard.pendingPaymentOrders), "orders"],
      ["Processing orders", String(dashboard.processingOrders), "orders"],
      ["Delivered orders", String(dashboard.deliveredOrders), "orders"],
      ["Return requests", String(dashboard.returnRequests), "requests"],
      ["Failed payments", String(dashboard.failedPayments), "payments"],
      ["New customers this month", String(dashboard.newCustomersThisMonth), "customers"],
      ["Low-stock variants", String(dashboard.lowStockVariants), "variants"],
      ["Out-of-stock variants", String(dashboard.outOfStockVariants), "variants"],
      ["Generated at", dashboard.generatedAt, dashboard.timezone],
    ];
    const csv = rows.map((row) => row.map((field) => `"${field.replaceAll('"', '""')}"`).join(",")).join("\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = "vrindarajsi-operations-report.csv";
    link.click();
    URL.revokeObjectURL(url);
  };

  const exportDetailedReport = async () => {
    setError("");
    try {
      const blob = await apiDownload(`/admin/reports/export/${reportType.toLowerCase()}`);
      const url = URL.createObjectURL(blob);
      const link = document.createElement("a");
      link.href = url;
      link.download = `vrindarajsi-${reportType.toLowerCase()}.csv`;
      link.click();
      URL.revokeObjectURL(url);
    } catch (requestError) {
      setError(requestError instanceof Error ? requestError.message : "Unable to export report.");
    }
  };

  if (loadedSection !== section) return <section className="admin-panel management-panel"><p role="status">Loading {section.toLowerCase()}…</p></section>;

  if (section === "Customers") return <section className="admin-panel list-panel management-panel"><div className="panel-heading"><div><h2>Customers</h2><p>{customerTotal} customer accounts · personal addresses and credentials are not shown</p></div><div className="admin-heading-actions"><label className="admin-search management-search"><span className="visually-hidden">Filter loaded customers</span><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Filter loaded customers" /></label><button className="admin-button admin-button-outline" type="button" onClick={() => void downloadCustomers()}><ArrowDownToLine size={15} /> Export CSV</button></div></div>{error && <p className="management-note" role="alert">{error}</p>}<div className="table-scroll"><table className="admin-table"><thead><tr><th>Customer</th><th>Email</th><th>Orders</th><th>Joined</th><th>Status</th>{userRole === "STORE_ADMIN" && <th>Access</th>}</tr></thead><tbody>{filteredCustomers.map((customer) => <tr key={customer.id}><td><strong className="table-primary">{customer.displayName}</strong></td><td>{customer.email}</td><td>{customer.orderCount}</td><td>{new Date(customer.createdAt).toLocaleDateString()}</td><td>{customer.active ? "Active" : "Blocked"}</td>{userRole === "STORE_ADMIN" && <td><button className="table-action" type="button" onClick={() => setCustomerActive(customer)}>{customer.active ? "Block" : "Unblock"}</button></td>}</tr>)}</tbody></table></div></section>;

  if (section === "Returns") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Return requests</h2><p>{returns.length} requests · refunds are confirmed by Razorpay events</p></div></div>{error && <p className="management-note" role="alert">{error}</p>}{returns.map((returnRequest) => <article className="management-entry" key={returnRequest.id}><span className="management-entry-copy"><strong>Order {returnRequest.orderNumber} · {returnRequest.status.replaceAll("_", " ")}</strong><small>{returnRequest.reason} · {new Date(returnRequest.createdAt).toLocaleDateString()}</small><small>{returnRequest.items.map((item) => `${item.productName} × ${item.quantity}`).join(" · ")}</small></span>{(returnTransitions[returnRequest.status] ?? []).length > 0 && <select aria-label={`Update return ${returnRequest.orderNumber}`} value={returnRequest.status} onChange={(event) => updateReturn(returnRequest, event.target.value)}><option value={returnRequest.status}>{returnRequest.status.replaceAll("_", " ")}</option>{returnTransitions[returnRequest.status].map((status) => <option value={status} key={status}>{status.replaceAll("_", " ")}</option>)}</select>}{returnRequest.status === "RECEIVED" && <form className="management-add-form" onSubmit={(event) => { event.preventDefault(); requestRefund(returnRequest); }}><span>Eligible up to {formatMoney(returnRequest.eligibleRefundMinor, returnRequest.currency)}</span><label><span className="visually-hidden">Refund amount in minor units</span><input aria-label="Refund amount in minor units" type="number" min="1" max={returnRequest.eligibleRefundMinor} step="1" required value={refundAmounts[returnRequest.id] ?? String(returnRequest.eligibleRefundMinor)} onChange={(event) => setRefundAmounts((current) => ({ ...current, [returnRequest.id]: event.target.value }))} /></label><label className="cms-toggle-row"><span>Complete return after refund processes</span><input type="checkbox" checked={Boolean(finalRefunds[returnRequest.id])} onChange={(event) => setFinalRefunds((current) => ({ ...current, [returnRequest.id]: event.target.checked }))} /></label><button className="admin-button admin-button-primary" type="submit">Request Razorpay refund</button></form>}{(refundsByReturn[returnRequest.id] ?? []).map((refund) => <small className="management-note" key={refund.id}>Refund {formatMoney(refund.amountMinor, refund.currency)} · {refund.status}{refund.providerReference ? ` · ${refund.providerReference}` : ""}{refund.note ? ` · ${refund.note}` : ""}</small>)}</article>)}{returns.length === 0 && <p className="management-note">No return requests have been submitted.</p>}<p className="management-note">Refund completion is set only by a signature-verified provider webhook. Failed or ambiguous requests remain visible for reconciliation.</p></section>;

  if (section === "Customers") return <section className="admin-panel list-panel management-panel"><div className="panel-heading"><div><h2>Customers</h2><p>{customerTotal} customer accounts · personal addresses and credentials are not shown</p></div><label className="admin-search management-search"><span className="visually-hidden">Filter loaded customers</span><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Filter loaded customers" /></label></div>{error && <p className="management-note" role="alert">{error}</p>}<div className="table-scroll"><table className="admin-table"><thead><tr><th>Customer</th><th>Email</th><th>Orders</th><th>Joined</th><th>Status</th></tr></thead><tbody>{filteredCustomers.map((customer) => <tr key={customer.id}><td><strong className="table-primary">{customer.displayName}</strong></td><td>{customer.email}</td><td>{customer.orderCount}</td><td>{new Date(customer.createdAt).toLocaleDateString()}</td><td>{customer.active ? "Active" : "Inactive"}</td></tr>)}</tbody></table></div></section>;

  if (section === "Team") return <section className="admin-panel management-panel">
    <div className="panel-heading"><div><h2>{t("team.title")}</h2><p>{t("team.persisted")}</p></div></div>
    {error && <p className="management-note" role="alert">{error}</p>}
    {notice && <p className="management-note" role="status">{notice}</p>}
    <form className="management-add-form" onSubmit={createStaff}>
      <label><span className="visually-hidden">{t("team.staffName")}</span><input required value={displayName} onChange={(event) => setDisplayName(event.target.value)} placeholder={t("team.staffName")} /></label>
      <label><span className="visually-hidden">{t("team.staffEmail")}</span><input required type="email" value={email} onChange={(event) => setEmail(event.target.value)} placeholder={t("team.staffEmail")} /></label>
      <label><span className="visually-hidden">{t("team.temporaryPassword")}</span><input required type="password" minLength={12} value={password} onChange={(event) => setPassword(event.target.value)} placeholder={t("team.temporaryPasswordHint")} /></label>
      <label><span className="visually-hidden">{t("team.role")}</span><select value={role} onChange={(event) => setRole(event.target.value as Role)}><option value="CATALOG_MANAGER">{t("team.catalogManager")}</option><option value="ORDER_MANAGER">{t("team.orderManager")}</option><option value="STORE_ADMIN">{t("team.storeAdmin")}</option></select></label>
      <button className="admin-button admin-button-primary" type="submit"><Plus size={14} /> {t("team.addStaff")}</button>
    </form>
    {staff.map((user) => <div className="team-row" key={user.id}>
      <span><strong>{user.displayName}</strong><small>{user.email} · {user.active ? t("team.active") : t("team.inactive")}</small></span>
      <select aria-label={t("team.roleFor", { name: user.displayName })} value={user.role} disabled={!user.active} onChange={(event) => changeRole(user, event.target.value as Role)}><option value="STORE_ADMIN">{t("team.storeAdmin")}</option><option value="CATALOG_MANAGER">{t("team.catalogManager")}</option><option value="ORDER_MANAGER">{t("team.orderManager")}</option></select>
      <button className="admin-button admin-button-outline" type="button" disabled={!user.active} onClick={() => requestPasswordReset(user)}>{t("admin.sendPasswordResetLink")}</button>
      <button className="table-action" type="button" disabled={!user.active} aria-label={t("team.deactivateUser", { name: user.displayName })} onClick={() => deactivate(user)}>{t("team.deactivate")}</button>
    </div>)}
  </section>;

  if (section === "Returns") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Return requests</h2><p>{returns.length} requests · status updates follow the server transition rules</p></div></div>{error && <p className="management-note" role="alert">{error}</p>}{returns.map((returnRequest) => <article className="management-entry" key={returnRequest.id}><span className="management-entry-copy"><strong>Order {returnRequest.orderNumber} · {returnRequest.status.replaceAll("_", " ")}</strong><small>{returnRequest.reason} · {new Date(returnRequest.createdAt).toLocaleDateString()}</small><small>{returnRequest.items.map((item) => `${item.productName} × ${item.quantity}`).join(" · ")}</small></span>{(returnTransitions[returnRequest.status] ?? []).length > 0 && <select aria-label={`Update return ${returnRequest.orderNumber}`} value={returnRequest.status} onChange={(event) => updateReturn(returnRequest, event.target.value)}><option value={returnRequest.status}>{returnRequest.status.replaceAll("_", " ")}</option>{returnTransitions[returnRequest.status].map((status) => <option value={status} key={status}>{status.replaceAll("_", " ")}</option>)}</select>}</article>)}{returns.length === 0 && <p className="management-note">No return requests have been submitted.</p>}<p className="management-note">Refunds are not automated. Record a return as refunded only after processing it with the payment provider; an external reference is required.</p></section>;

  if (section === "Audit logs") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Audit logs</h2><p>{auditResult?.events.totalElements ?? 0} events · immutable · Store Admin access only</p></div></div>{error && <p className="management-note" role="alert">{error}</p>}<form className="management-add-form" onSubmit={(event) => searchAudit(event)}><label><span className="visually-hidden">Actor email</span><input value={auditActor} onChange={(event) => setAuditActor(event.target.value)} placeholder="Actor email" /></label><label><span className="visually-hidden">Action</span><input value={auditAction} onChange={(event) => setAuditAction(event.target.value)} placeholder="Action" /></label><label><span className="visually-hidden">Resource type</span><input value={auditResource} onChange={(event) => setAuditResource(event.target.value)} placeholder="Resource type" /></label><label><span>From</span><input type="datetime-local" value={auditFrom} onChange={(event) => setAuditFrom(event.target.value)} /></label><label><span>To</span><input type="datetime-local" value={auditTo} onChange={(event) => setAuditTo(event.target.value)} /></label><button className="admin-button admin-button-primary" type="submit">Filter events</button></form>{auditResult?.events.content.map((item) => <details className="management-entry" key={item.id}><summary><span className="management-entry-copy"><strong>{item.action} · {item.resourceType}{item.resourceId ? ` ${item.resourceId}` : ""}</strong><small>{item.actorEmail ?? "System"} · {new Date(item.createdAt).toLocaleString()} · {item.ipAddress ?? "IP unavailable"}</small></span></summary><dl><dt>Old value</dt><dd><pre>{item.oldValue == null ? "No previous value" : JSON.stringify(item.oldValue, null, 2)}</pre></dd><dt>New value</dt><dd><pre>{item.newValue == null ? "No new value" : JSON.stringify(item.newValue, null, 2)}</pre></dd></dl></details>)}<div className="management-toolbar"><span>Page {(auditResult?.events.number ?? 0) + 1} of {auditResult?.events.totalPages ?? 0}</span><div><button className="admin-button admin-button-outline" type="button" disabled={!auditResult || auditResult.events.number <= 0} onClick={(event) => searchAudit(event as unknown as FormEvent<HTMLFormElement>, auditResult!.events.number - 1)}>Previous</button><button className="admin-button admin-button-outline" type="button" disabled={!auditResult || auditResult.events.number + 1 >= auditResult.events.totalPages} onClick={(event) => searchAudit(event as unknown as FormEvent<HTMLFormElement>, auditResult!.events.number + 1)}>Next</button></div></div><p className="management-note">{auditResult?.note}</p></section>;

  const reportItems = dashboard ? [
    { label: "Paid sales today", value: formatMoney(dashboard.paidSalesTodayMinor, dashboard.currency), hint: `UTC · ${dashboard.ordersToday} orders today` },
    { label: "Paid sales this month", value: formatMoney(dashboard.paidSalesThisMonthMinor, dashboard.currency), hint: `${dashboard.newCustomersThisMonth} new customers` },
    { label: "Inventory watch", value: `${dashboard.lowStockVariants} low · ${dashboard.outOfStockVariants} out`, hint: "Variants based on available stock" },
    { label: "Returns & payments", value: `${dashboard.returnRequests} returns · ${dashboard.failedPayments} failed`, hint: `${dashboard.pendingPaymentOrders} pending payments` },
    { label: "Order fulfillment", value: `${dashboard.processingOrders} processing`, hint: `${dashboard.deliveredOrders} delivered orders` },
  ] : [];
  const reportOptions = userRole === "ORDER_MANAGER"
    ? [["SALES", "Sales & orders"], ["RETURNS", "Returns"], ["CUSTOMERS", "Customers"]]
    : userRole === "CATALOG_MANAGER"
      ? [["INVENTORY", "Inventory"], ["COUPONS", "Coupons"], ["COLLECTIONS", "Collections"], ["PRODUCTS", "Products"]]
      : [["SALES", "Sales & orders"], ["INVENTORY", "Inventory"], ["RETURNS", "Returns"], ["COUPONS", "Coupons"], ["CUSTOMERS", "Customers"], ["COLLECTIONS", "Collections"], ["PRODUCTS", "Products"]];
  return <section className="management-workspace"><div className="management-toolbar"><div><h2>Operational reports</h2><p>Database aggregates · generated {dashboard ? new Date(dashboard.generatedAt).toLocaleString() : ""}</p></div><div className="admin-heading-actions"><select aria-label="Report type" value={reportType} onChange={(event) => setReportType(event.target.value)}>{reportOptions.map(([value, label]) => <option value={value} key={value}>{label}</option>)}</select><button className="admin-button admin-button-outline" type="button" onClick={() => void exportDetailedReport()}><ArrowDownToLine size={15} /> Export report CSV</button><button className="admin-button admin-button-outline" type="button" onClick={exportReport} disabled={!dashboard}>Export summary</button></div></div>{error && <p className="management-note" role="alert">{error}</p>}<div className="management-report-grid">{reportItems.map((item) => <article className="management-report" key={item.label}><span>{item.label}</span><strong>{item.value}</strong><small>{item.hint}</small></article>)}</div><div className="management-note">{dashboard?.note ?? "Visitor analytics are not included."} Reporting timezone: {dashboard?.timezone ?? "UTC"}.</div></section>;
}
