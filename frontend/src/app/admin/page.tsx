"use client";

import Link from "next/link";
import {
  ArrowDownToLine,
  ArrowRight,
  ChartNoAxesCombined,
  ChevronDown,
  CircleHelp,
  ClipboardList,
  ExternalLink,
  ImagePlus,
  FolderOpen,
  History,
  LayoutDashboard,
  Menu,
  Package,
  RotateCcw,
  Search,
  Settings2,
  ShieldCheck,
  ShoppingBag,
  Star,
  Tag,
  Users,
  Warehouse,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import type { FormEvent } from "react";
import AdminLiveOperationsPanel from "@/components/AdminLiveOperationsPanel";
import AdminConfigurationPanel from "@/components/AdminConfigurationPanel";
import { apiRequest, currentApiUser, type ApiUser } from "@/lib/api-client";
import { t } from "@/lib/i18n";

type AdminOrderRow = { id: string; apiId?: string; customer: string; date: string; total: string; payment: string; status: string; totalMinor?: number; currency?: string };
type AdminProductRow = { productId?: string; name: string; sku: string; size?: string | null; category: string; stock: number; status: string; variantId?: string; currency?: string; mrpMinor?: number; sellingPriceMinor?: number };
type CategoryOption = { id: string; name: string; slug: string };
type PageResult<T> = { items?: T[]; content?: T[]; totalElements?: number };
type ApiAdminOrder = { id: string; orderNumber: string; customerEmail: string | null; guestEmail: string | null; createdAt: string; currency: string; totalMinor: number; paymentStatus: string; orderStatus: string };
type ApiAdminProduct = { id: string; name: string; slug: string; status: string; category: { id: string; name: string }; variants: { id: string; sku: string; size: string | null; active: boolean; availableQuantity: number; currency: string; mrpMinor: number; sellingPriceMinor: number }[] };
type EditableSizeVariant = { sku: string; size: string; active: boolean };
type ShipmentView = { id: string; orderId: string; orderNumber: string; provider: string; providerReference: string | null; providerShipmentId: string | null; trackingNumber: string | null; status: string; pickupStatus: string; pickupScheduledAt: string | null; labelUrl: string | null; createdAt: string };
type AdminDashboard = { generatedAt: string; paidSalesTodayMinor: number; paidSalesThisMonthMinor: number; ordersToday: number; pendingPaymentOrders: number; processingOrders: number; deliveredOrders: number; returnRequests: number; failedPayments: number; newCustomersThisMonth: number; lowStockVariants: number; outOfStockVariants: number; currency: string | null };
type UploadedProductMedia = { mediaUrl: string; mediaType: "IMAGE"; altText: string; sortOrder: number; rightsConfirmed: boolean };
type CloudinarySignature = { cloudName: string; apiKey: string; folder: string; timestamp: number; signature: string };

const displayStatus = (value: string) => value.toLowerCase().replaceAll("_", " ").replace(/\b\w/g, (letter) => letter.toUpperCase());
const formatMinor = (amount: number, currency = "INR") => new Intl.NumberFormat("en-IN", { style: "currency", currency }).format(amount / 100);
const navItems = [
  { label: "Overview", icon: LayoutDashboard },
  { label: "Orders", icon: ShoppingBag },
  { label: "Returns", icon: RotateCcw },
  { label: "Audit logs", icon: History },
  { label: "Products", icon: Package },
  { label: "Inventory", icon: Warehouse },
  { label: "Categories", icon: FolderOpen },
  { label: "Collections", icon: ClipboardList },
  { label: "Customers", icon: Users },
  { label: "Coupons", icon: Tag },
  { label: "Reviews", icon: Star },
  { label: "Storefront", icon: ClipboardList },
  { label: "Reports", icon: ChartNoAxesCombined },
  { label: "Team", icon: ShieldCheck },
];

const sectionMessageKeys = {
  Overview: "admin.overview",
  Orders: "admin.orders",
  Returns: "admin.returns",
  "Audit logs": "admin.auditLogs",
  Products: "admin.products",
  Inventory: "admin.inventory",
  Categories: "admin.categories",
  Collections: "admin.collections",
  Customers: "admin.customers",
  Coupons: "admin.coupons",
  Reviews: "admin.reviews",
  Storefront: "admin.storefront",
  Reports: "admin.reports",
  Team: "admin.team",
  Settings: "admin.settings",
} as const;

function sectionLabel(label: string) {
  const messageKey = sectionMessageKeys[label as keyof typeof sectionMessageKeys];
  return messageKey ? t(messageKey) : label;
}

function downloadOrders(records: AdminOrderRow[]) {
  const rows = [
    ["Order", "Customer", "Date", "Total", "Payment", "Status"],
    ...records.map((order) => [
      order.id,
      order.customer,
      order.date,
      order.total,
      order.payment,
      order.status,
    ]),
  ];
  const csv = rows
    .map((row) =>
      row.map((field) => `"${field.replaceAll('"', '""')}"`).join(","),
    )
    .join("\n");
  const link = document.createElement("a");
  link.href = URL.createObjectURL(
    new Blob([csv], { type: "text/csv;charset=utf-8" }),
  );
  link.download = "vrindarajsi-orders.csv";
  link.click();
  URL.revokeObjectURL(link.href);
}

export default function AdminPage() {
  const [activeSection, setActiveSection] = useState("Overview");
  const [query, setQuery] = useState("");
  const [mobileNavOpen, setMobileNavOpen] = useState(false);
  const [adminUser, setAdminUser] = useState<ApiUser | null>(null);
  const [roleDenied, setRoleDenied] = useState(false);
  const [accessChecked, setAccessChecked] = useState(false);
  const [apiError, setApiError] = useState("");
  const [categoryOptions, setCategoryOptions] = useState<CategoryOption[]>([]);
  const [orderRecords, setOrderRecords] = useState<AdminOrderRow[]>([]);
  const [productRecords, setProductRecords] = useState<AdminProductRow[]>([]);
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [selectedOrder, setSelectedOrder] = useState<AdminOrderRow | null>(null);
  const [productDialogOpen, setProductDialogOpen] = useState(false);
  const [newProductName, setNewProductName] = useState("");
  const [newProductSku, setNewProductSku] = useState("");
  const [newProductCategoryId, setNewProductCategoryId] = useState("");
  const [newProductStock, setNewProductStock] = useState("0");
  const [newProductCurrency, setNewProductCurrency] = useState("");
  const [newProductMrp, setNewProductMrp] = useState("");
  const [newProductPrice, setNewProductPrice] = useState("");
  const [newProductSize, setNewProductSize] = useState("");
  const [newProductColor, setNewProductColor] = useState("");
  const [selectedShipments, setSelectedShipments] = useState<ShipmentView[]>([]);
  const [shipmentCourierId, setShipmentCourierId] = useState("");
  const [shipmentLength, setShipmentLength] = useState("");
  const [shipmentBreadth, setShipmentBreadth] = useState("");
  const [shipmentHeight, setShipmentHeight] = useState("");
  const [shipmentWeight, setShipmentWeight] = useState("");
  const [shipmentBusy, setShipmentBusy] = useState(false);
  const [uploadedMedia, setUploadedMedia] = useState<UploadedProductMedia[]>([]);
  const [mediaRightsConfirmed, setMediaRightsConfirmed] = useState(false);
  const [mediaUploading, setMediaUploading] = useState(false);
  const [sizeEditorProduct, setSizeEditorProduct] = useState<ApiAdminProduct | null>(null);
  const [sizeEditorVariants, setSizeEditorVariants] = useState<EditableSizeVariant[]>([]);
  const [sizeEditorBusy, setSizeEditorBusy] = useState(false);

  useEffect(() => {
    let active = true;
    void currentApiUser().then(async (user) => {
      if (!active) return;
      const permitted = user && ["STORE_ADMIN", "CATALOG_MANAGER", "ORDER_MANAGER"].includes(user.role);
      if (!permitted) {
        setRoleDenied(Boolean(user));
        return;
      }
      setAdminUser(user);
      if (["STORE_ADMIN", "ORDER_MANAGER"].includes(user.role)) {
        void apiRequest<AdminDashboard>("/admin/reports/dashboard").then((result) => {
          if (active) setDashboard(result);
        }).catch((error: Error) => {
          if (active) setApiError(error.message);
        });
      }
      const canManageOrders = user.role === "STORE_ADMIN" || user.role === "ORDER_MANAGER";
      const canManageCatalog = user.role === "STORE_ADMIN" || user.role === "CATALOG_MANAGER";
      const [orderPage, productPage, categoriesResult] = await Promise.all([
        canManageOrders ? apiRequest<PageResult<ApiAdminOrder>>(`/admin/orders?page=0&pageSize=100`) : Promise.resolve(null),
        canManageCatalog ? apiRequest<PageResult<ApiAdminProduct>>(`/admin/products?page=0&pageSize=100`) : Promise.resolve(null),
        canManageCatalog ? apiRequest<CategoryOption[]>("/admin/categories") : Promise.resolve([] as CategoryOption[]),
      ]);
      if (!active) return;
      const apiOrders = (orderPage?.items ?? orderPage?.content ?? []).map((order) => ({
        id: order.orderNumber,
        apiId: order.id,
        customer: order.customerEmail ?? "Guest customer",
        date: new Date(order.createdAt).toLocaleString(),
        total: formatMinor(order.totalMinor, order.currency),
        totalMinor: order.totalMinor,
        currency: order.currency,
        payment: displayStatus(order.paymentStatus),
        status: displayStatus(order.orderStatus),
      }));
      const apiProducts = (productPage?.items ?? productPage?.content ?? []).flatMap((product) => product.variants.filter((variant) => variant.active).map((variant) => ({
        productId: product.id,
        name: product.name,
        sku: variant.sku,
        size: variant.size,
        category: product.category.name,
        stock: variant.availableQuantity,
        status: product.status === "PUBLISHED" ? variant.availableQuantity === 0 ? "Out of stock" : "Published" : displayStatus(product.status),
        variantId: variant.id,
        currency: variant.currency,
        mrpMinor: variant.mrpMinor,
        sellingPriceMinor: variant.sellingPriceMinor,
      })));
      setOrderRecords(apiOrders);
      setProductRecords(apiProducts);
      setCategoryOptions(categoriesResult);
    }).catch((error: Error) => {
      if (active) setApiError(error.message);
    }).finally(() => {
      if (active) setAccessChecked(true);
    });
    return () => { active = false; };
  }, []);

  useEffect(() => {
    if (!selectedOrder?.apiId) return;
    let active = true;
    void apiRequest<ShipmentView[]>(`/admin/orders/${selectedOrder.apiId}/shipments`).then((result) => {
      if (active) setSelectedShipments(result);
    }).catch((error: Error) => {
      if (active) setApiError(error.message);
    });
    return () => { active = false; };
  }, [selectedOrder?.apiId]);
  const visibleOrders = useMemo(
    () =>
      orderRecords.filter((order) =>
        `${order.id} ${order.customer} ${order.status}`
          .toLowerCase()
          .includes(query.toLowerCase()),
      ),
    [orderRecords, query],
  );
  const visibleProducts = useMemo(
    () =>
      productRecords.filter((product) =>
        `${product.name} ${product.sku} ${product.category} ${product.status}`
          .toLowerCase()
          .includes(query.toLowerCase()),
      ),
    [productRecords, query],
  );
  const isOrders = activeSection === "Orders";
  const isProducts =
    activeSection === "Products" || activeSection === "Inventory";
  const isManagement = [
    "Categories",
    "Collections",
    "Customers",
    "Returns",
    "Audit logs",
    "Coupons",
    "Reviews",
    "Storefront",
    "Reports",
    "Team",
    "Settings",
  ].includes(activeSection);
  const sectionTitle = activeSection === "Overview" ? t("admin.overviewTitle") : sectionLabel(activeSection);

  const openSizeEditor = async (row: AdminProductRow) => {
    if (!row.productId) return;
    setApiError("");
    try {
      const result = await apiRequest<PageResult<ApiAdminProduct>>(`/admin/products?page=0&pageSize=100&query=${encodeURIComponent(row.name)}`);
      const product = (result.items ?? result.content ?? []).find((item) => item.id === row.productId);
      if (!product) throw new Error("Product was not found in the catalog response.");
      setSizeEditorProduct(product);
      setSizeEditorVariants(product.variants.map((variant) => ({ sku: variant.sku, size: variant.size ?? "", active: variant.active })));
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to open the size editor.");
    }
  };

  const saveSizeAvailability = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!sizeEditorProduct) return;
    setApiError("");
    setSizeEditorBusy(true);
    try {
      const updated = await apiRequest<ApiAdminProduct>(`/admin/products/${sizeEditorProduct.id}/variant-availability`, {
        method: "PUT",
        body: JSON.stringify({ variants: sizeEditorVariants.map((variant) => ({ ...variant, size: variant.size.trim() || null })) }),
      });
      setProductRecords((current) => [
        ...current.filter((item) => item.productId !== updated.id),
        ...updated.variants.filter((variant) => variant.active).map((variant) => ({
          productId: updated.id, name: updated.name, sku: variant.sku, size: variant.size,
          category: updated.category.name, stock: variant.availableQuantity,
          status: updated.status === "PUBLISHED" ? variant.availableQuantity === 0 ? "Out of stock" : "Published" : displayStatus(updated.status),
          variantId: variant.id, currency: variant.currency, mrpMinor: variant.mrpMinor, sellingPriceMinor: variant.sellingPriceMinor,
        })),
      ]);
      setSizeEditorProduct(null);
      setSizeEditorVariants([]);
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to update available sizes.");
    } finally {
      setSizeEditorBusy(false);
    }
  };
  const saveProduct = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    setApiError("");
    void apiRequest<ApiAdminProduct>("/admin/products", {
      method: "POST",
      body: JSON.stringify({
        categoryId: newProductCategoryId,
        name: newProductName.trim(),
        slug: newProductName.trim().toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, ""),
        shortDescription: "",
        description: "",
        fabricComposition: null,
        setContents: null,
        fitGuide: null,
        careInstructions: null,
        patternDetails: null,
        status: "DRAFT",
        featured: false,
        variants: [{ sku: newProductSku.trim(), size: newProductSize || null, color: newProductColor || null, fabric: null, mrpMinor: Math.round(Number(newProductMrp) * 100), sellingPriceMinor: Math.round(Number(newProductPrice) * 100), currency: newProductCurrency, stockQuantity: Number(newProductStock), lowStockThreshold: 5 }],
        media: uploadedMedia,
        collectionIds: [],
      }),
    }).then((product) => {
      const variant = product.variants[0];
      setProductRecords((current) => [{ productId: product.id, name: product.name, sku: variant.sku, size: variant.size, category: product.category.name, stock: variant.availableQuantity, status: displayStatus(product.status), variantId: variant.id, currency: variant.currency, mrpMinor: variant.mrpMinor, sellingPriceMinor: variant.sellingPriceMinor }, ...current]);
      setProductDialogOpen(false);
      setNewProductName("");
      setNewProductSku("");
      setNewProductStock("0");
      setUploadedMedia([]);
    }).catch((error: Error) => setApiError(error.message));
  };

  const uploadProductImage = async (file: File) => {
    setApiError("");
    if (!mediaRightsConfirmed) {
      setApiError("Confirm that you own or have licensed this image before uploading it.");
      return;
    }
    if (!file.type.startsWith("image/") || file.size > 10 * 1024 * 1024) {
      setApiError("Choose an image file smaller than 10 MB.");
      return;
    }
    setMediaUploading(true);
    try {
      const signature = await apiRequest<CloudinarySignature>("/admin/media/signature", { method: "POST" });
      const body = new FormData();
      body.append("file", file);
      body.append("api_key", signature.apiKey);
      body.append("timestamp", String(signature.timestamp));
      body.append("signature", signature.signature);
      body.append("folder", signature.folder);
      const response = await fetch(`https://api.cloudinary.com/v1_1/${encodeURIComponent(signature.cloudName)}/image/upload`, { method: "POST", body });
      const result = await response.json() as { secure_url?: string; error?: { message?: string } };
      if (!response.ok || !result.secure_url?.startsWith("https://")) throw new Error(result.error?.message ?? "Cloudinary did not return a secure image URL.");
      setUploadedMedia((current) => [...current, { mediaUrl: result.secure_url!, mediaType: "IMAGE", altText: "", sortOrder: current.length, rightsConfirmed: true }]);
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to upload this image.");
    } finally {
      setMediaUploading(false);
    }
  };

  const adjustStock = async (product: AdminProductRow, delta: number) => {
    if (!product.variantId) return;
    try {
      const updated = await apiRequest<{ availableQuantity: number }>(`/admin/inventory/variants/${product.variantId}`, { method: "PATCH", body: JSON.stringify({ quantityDelta: delta, reason: "Admin portal stock adjustment" }) });
      setProductRecords((current) => current.map((item) => item.variantId === product.variantId ? { ...item, stock: updated.availableQuantity, status: updated.availableQuantity === 0 ? "Out of stock" : updated.availableQuantity <= 5 ? "Low stock" : "Published" } : item));
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to adjust stock.");
    }
  };

  const saveOrderStatus = async () => {
    if (!selectedOrder?.apiId) return;
    const orderStatus = selectedOrder.status.toUpperCase().replaceAll(" ", "_");
    try {
      const updated = await apiRequest<{ orderStatus: string }>(`/admin/orders/${selectedOrder.apiId}/fulfillment`, { method: "PATCH", body: JSON.stringify({ orderStatus, note: "Updated from admin portal" }) });
      setOrderRecords((current) => current.map((order) => order.apiId === selectedOrder.apiId ? { ...order, status: displayStatus(updated.orderStatus) } : order));
      setSelectedOrder(null);
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to update order.");
    }
  };

  const createShipment = async () => {
    if (!selectedOrder?.apiId) return;
    setApiError("");
    setShipmentBusy(true);
    try {
      const shipment = await apiRequest<ShipmentView>(`/admin/orders/${selectedOrder.apiId}/shipments`, {
        method: "POST",
        body: JSON.stringify({ courierId: Number(shipmentCourierId), lengthCm: Number(shipmentLength), breadthCm: Number(shipmentBreadth), heightCm: Number(shipmentHeight), weightKg: Number(shipmentWeight) }),
      });
      setSelectedShipments((current) => [shipment, ...current.filter((item) => item.id !== shipment.id)]);
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to create the shipment.");
    } finally {
      setShipmentBusy(false);
    }
  };

  const updateShipmentAction = async (shipment: ShipmentView, action: "pickup" | "label") => {
    if (!selectedOrder?.apiId) return;
    setApiError("");
    setShipmentBusy(true);
    try {
      const updated = await apiRequest<ShipmentView>(`/admin/orders/${selectedOrder.apiId}/shipments/${shipment.id}/${action}`, { method: "POST" });
      setSelectedShipments((current) => current.map((item) => item.id === updated.id ? updated : item));
    } catch (error) {
      setApiError(error instanceof Error ? error.message : `Unable to ${action === "pickup" ? "schedule pickup" : "generate label"}.`);
    } finally {
      setShipmentBusy(false);
    }
  };

  if (!accessChecked) return <main className="admin-access-shell"><p role="status">Checking staff access…</p></main>;
  if (!adminUser) return <main className="admin-access-shell"><section className="admin-access-panel"><span className="admin-brand-mark">v</span><p className="eyebrow">{t("brand.storeOperations")}</p><h1>{t("admin.staffSignInRequired")}</h1><p>{apiError || (roleDenied ? t("admin.staffRoleDenied") : t("admin.staffSignInPrompt"))}</p><Link className="button button-primary" href="/account">{t("admin.signIn")} <ArrowRight size={15} /></Link></section></main>;

  return (
    <main className="admin-shell">
      <aside
        className={`admin-sidebar ${mobileNavOpen ? "admin-sidebar-open" : ""}`}
      >
        <Link
          className="admin-brand"
          href="/"
          aria-label="vrindarajsi storefront"
        >
          <span className="admin-brand-mark">v</span>
          <span>
            vrindarajsi<small>STORE OPERATIONS</small>
          </span>
        </Link>
        <p className="admin-nav-label">{t("admin.workspace")}</p>
        <nav className="admin-nav" aria-label={t("admin.sections")}>
          {navItems.filter(({ label }) => {
            if (adminUser.role === "STORE_ADMIN") return true;
            if (label === "Audit logs" || label === "Team") return false;
            if (adminUser.role === "CATALOG_MANAGER") return ["Overview", "Products", "Inventory", "Categories", "Collections", "Coupons", "Storefront", "Reports"].includes(label);
            return ["Overview", "Orders", "Returns", "Customers", "Reviews", "Reports"].includes(label);
          }).map(({ label, icon: Icon }) => (
            <button
              type="button"
              key={label}
              className={
                activeSection === label
                  ? "admin-nav-item active"
                  : "admin-nav-item"
              }
              onClick={() => {
                setActiveSection(label);
                setQuery("");
                setMobileNavOpen(false);
              }}
            >
              <Icon size={17} aria-hidden="true" />
              <span>{sectionLabel(label)}</span>
            </button>
          ))}
        </nav>
        <div className="sidebar-bottom">
          {adminUser.role === "STORE_ADMIN" && <button
            className="admin-nav-item"
            type="button"
            onClick={() => setActiveSection("Settings")}
          >
            <Settings2 size={17} />
            <span>Settings</span>
          </button>}
          <Link className="admin-nav-item" href="/contact">
            <CircleHelp size={17} />
            <span>Help & support</span>
          </Link>
          <div className="admin-profile">
            <span className="profile-avatar">VR</span>
            <span>
              <strong>{adminUser.displayName}</strong>
              <small>{displayStatus(adminUser.role)}</small>
            </span>
            <ChevronDown size={15} />
          </div>
        </div>
      </aside>

      <section className="admin-main">
        <header className="admin-topbar">
          <button
            className="admin-mobile-menu"
            type="button"
            aria-label={t("admin.toggleNavigation")}
            onClick={() => setMobileNavOpen(!mobileNavOpen)}
          >
            <Menu size={20} />
          </button>
          <div className="admin-breadcrumb">
            <span>{t("admin.workspace")}</span>
            <span>/</span>
            <strong>{activeSection}</strong>
          </div>
          <div className="admin-top-actions">
              <span className="admin-date">{t("admin.storeOperations")}</span>
            <Link className="view-store-link" href="/" target="_blank">
              {t("common.viewStore")} <ExternalLink size={14} />
            </Link>
          </div>
        </header>
        <div className="admin-content">
          <div className="admin-preview-banner">
            <span>
              <i /> {t("admin.liveWorkspace")}
            </span>
            <span>
              {dashboard ? t("admin.metricsUpdated", { time: new Date(dashboard.generatedAt).toLocaleTimeString() }) : t("admin.metricsUnavailable")}
            </span>
          </div>
          <div className="admin-page-heading">
            <div>
              <p className="eyebrow">
                {t("brand.storeOperations")} / {sectionLabel(activeSection).toUpperCase()}
              </p>
              <h1>{sectionTitle}</h1>
              <p>
                {activeSection === "Overview"
                  ? t("admin.overviewDescription")
                  : t("admin.manageSection", { section: sectionLabel(activeSection).toLowerCase() })}
              </p>
            </div>
            <div className="admin-heading-actions">
              {(isOrders || isProducts) && (
                <label className="admin-search">
                  <Search size={16} />
                  <input
                    value={query}
                    onChange={(event) => setQuery(event.target.value)}
                    placeholder={t("admin.searchSection", { section: sectionLabel(activeSection).toLowerCase() })}
                  />
                  <span className="visually-hidden">
                    {t("admin.searchSection", { section: sectionLabel(activeSection).toLowerCase() })}
                  </span>
                </label>
              )}
              {isOrders && (
                <button
                  className="admin-button admin-button-outline"
                  type="button"
                  onClick={() => downloadOrders(orderRecords)}
                >
                  <ArrowDownToLine size={15} /> {t("admin.exportCsv")}
                </button>
              )}
              {activeSection === "Products" && (
                <button
                  className="admin-button admin-button-primary"
                  type="button"
                  onClick={() => setProductDialogOpen(true)}
                >
                  <Package size={15} /> {t("admin.addProduct")}
                </button>
              )}
            </div>
          </div>

          {activeSection === "Overview" && (
            <>
              <div className="metric-grid">
                <article className="metric-card"><span>Paid sales today</span><strong>{dashboard?.currency ? formatMinor(dashboard.paidSalesTodayMinor, dashboard.currency) : "Not configured"}</strong><small>Settled payments · UTC</small></article>
                <article className="metric-card"><span>Orders today</span><strong>{dashboard?.ordersToday ?? "Loading…"}</strong><small>{dashboard?.pendingPaymentOrders ?? 0} pending payment</small></article>
                <article className="metric-card"><span>Processing</span><strong>{dashboard?.processingOrders ?? "Loading…"}</strong><small>{dashboard?.deliveredOrders ?? 0} delivered orders</small></article>
                <article className="metric-card"><span>Inventory watch</span><strong>{dashboard?.lowStockVariants ?? "Loading…"}</strong><small>{dashboard?.outOfStockVariants ?? 0} variants out of stock</small></article>
              </div>
              <div className="admin-dashboard-grid">
                <section className="admin-panel revenue-panel">
                  <div className="panel-heading">
                    <div>
                      <h2>Paid sales</h2>
                      <p>Aggregated from successful payment records</p>
                    </div>
                  </div>
                  <div className="revenue-total">
                    <strong>{dashboard?.currency ? formatMinor(dashboard.paidSalesThisMonthMinor, dashboard.currency) : "Not configured"}</strong>
                  </div>
                  <p className="panel-footer-note">Paid sales this month · generated {dashboard ? new Date(dashboard.generatedAt).toLocaleString() : "when the report loads"}</p>
                </section>
                <section className="admin-panel stock-panel">
                  <div className="panel-heading">
                    <div>
                      <h2>Inventory to watch</h2>
                      <p>Live variant availability</p>
                    </div>
                    <button
                      className="panel-link"
                      type="button"
                      onClick={() => setActiveSection("Inventory")}
                    >
                      View inventory <ArrowRight size={14} />
                    </button>
                  </div>
                  <div className="stock-list">
                    {productRecords
                      .filter((product) => product.stock < 7)
                      .slice(0, 4)
                      .map((product) => (
                        <div className="stock-row" key={product.sku}>
                          <span className="stock-product-icon">
                            <Package size={16} />
                          </span>
                          <span className="stock-product-name">
                            <strong>{product.name}</strong>
                            <small>{product.sku}</small>
                          </span>
                          <span
                            className={
                              product.stock === 0
                                ? "stock-quantity zero"
                                : "stock-quantity low"
                            }
                          >
                            {product.stock === 0
                              ? "Out of stock"
                              : `${product.stock} left`}
                          </span>
                        </div>
                      ))}
                  </div>
                  <div className="panel-footer-note">{dashboard ? `${dashboard.lowStockVariants} low-stock and ${dashboard.outOfStockVariants} out-of-stock variants.` : "Inventory metrics are loading."}</div>
                </section>
              </div>
              <section className="admin-panel orders-panel">
                <div className="panel-heading">
                  <div>
                    <h2>Recent orders</h2>
                    <p>Latest orders from the store API</p>
                  </div>
                  <button
                    className="panel-link"
                    type="button"
                    onClick={() => setActiveSection("Orders")}
                  >
                    View all orders <ArrowRight size={14} />
                  </button>
                </div>
                <OrdersTable
                  rows={orderRecords.slice(0, 4)}
                  onOpen={setSelectedOrder}
                />
              </section>
            </>
          )}
          {isOrders && (
            <section className="admin-panel list-panel">
              <div className="panel-heading">
                <div>
                  <h2>Orders</h2>
                  <p>
                    {visibleOrders.length} orders · payment and
                    fulfillment shown separately
                  </p>
                </div>
                <span className="preview-status">Payment state read-only</span>
              </div>
              <OrdersTable rows={visibleOrders} onOpen={setSelectedOrder} />
            </section>
          )}
          {isProducts && (
            <section className="admin-panel list-panel product-list-panel">
              <div className="panel-heading">
                <div>
                  <h2>
                    {activeSection === "Inventory"
                      ? "Stock by product"
                      : "Product catalog"}
                  </h2>
                  <p>
                    {visibleProducts.length} variants · stock changes are recorded by the API
                  </p>
                </div>
                    <span className="preview-status">Live API data</span>
              </div>
              <div className="table-scroll">
                <table className="admin-table">
                  <thead>
                    <tr>
                      <th>Product</th>
                      <th>SKU</th>
                      <th>Category</th>
                      <th>Available stock</th>
                      <th>Status</th>
                      {activeSection === "Inventory" && <th>Adjust</th>}
                      {activeSection === "Products" && <th>Sizes</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {visibleProducts.map((product) => (
                      <tr key={product.sku}>
                        <td>
                          <strong className="table-primary">
                            {product.name}
                          </strong>
                        </td>
                        <td>{product.sku}</td>
                        <td>{product.category}</td>
                        <td>
                          <span
                            className={
                              product.stock < 5
                                ? "stock-number critical"
                                : "stock-number"
                            }
                          >
                            {product.stock}
                          </span>
                        </td>
                        <td>
                          <StatusChip status={product.status} />
                        </td>
                        {activeSection === "Inventory" && (
                          <td>
                            <div className="stock-adjust">
                              <button
                                type="button"
                                aria-label={`Decrease ${product.name} stock`}
                                onClick={() => void adjustStock(product, -1)}
                              >
                                −
                              </button>
                              <button
                                type="button"
                                aria-label={`Increase ${product.name} stock`}
                                onClick={() => void adjustStock(product, 1)}
                              >
                                +
                              </button>
                            </div>
                          </td>
                        )}
                        {activeSection === "Products" && <td><button className="table-action" type="button" onClick={() => void openSizeEditor(product)}>Edit sizes</button></td>}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </section>
          )}
          {isManagement && (["Customers", "Returns", "Audit logs", "Reports", "Team"].includes(activeSection)
            ? <AdminLiveOperationsPanel section={activeSection} userRole={adminUser.role} />
            : <AdminConfigurationPanel section={activeSection} />)}
          <footer className="admin-footer">
            <span>
              vrindarajsi operations <span>·</span> Store API
            </span>
            <span>Commerce operations are managed through the store API.</span>
          </footer>
          {selectedOrder && (
            <div
              className="overlay"
              role="presentation"
              onMouseDown={(event) => {
                if (event.target === event.currentTarget)
                  setSelectedOrder(null);
              }}
            >
              <section
                className="admin-dialog"
                role="dialog"
                aria-modal="true"
                aria-labelledby="order-dialog-title"
              >
                <button
                  className="admin-dialog-close"
                  type="button"
                  aria-label="Close order details"
                  onClick={() => setSelectedOrder(null)}
                >
                  ×
                </button>
                <p className="eyebrow">ORDER DETAILS</p>
                <h2 id="order-dialog-title">{selectedOrder.id}</h2>
                <dl className="order-detail-list">
                  <div>
                    <dt>Customer</dt>
                    <dd>{selectedOrder.customer}</dd>
                  </div>
                  <div>
                    <dt>Total</dt>
                    <dd>{selectedOrder.total}</dd>
                  </div>
                  <div>
                    <dt>Payment status</dt>
                    <dd>
                      <StatusChip status={selectedOrder.payment} />
                    </dd>
                  </div>
                  <div>
                    <dt>Fulfillment status</dt>
                    <dd>
                      <select
                        value={selectedOrder.status}
                        onChange={(event) =>
                          setSelectedOrder({
                            ...selectedOrder,
                            status: event.target.value,
                          })
                        }
                      >
                        {(selectedOrder.status === "Confirmed" ? ["Confirmed", "Processing", "Cancelled"] : selectedOrder.status === "Delivered" ? ["Delivered", "Completed"] : selectedOrder.status === "Pending Payment" ? ["Pending Payment", "Cancelled"] : selectedOrder.status === "Processing" ? ["Processing", "Cancelled"] : [selectedOrder.status]).map((status) => <option key={status}>{status}</option>)}
                      </select>
                    </dd>
                  </div>
                </dl>
                <p className="management-note">
                  Payment can only be updated by verified provider events. Shipment state comes from the shipping integration.
                </p>
                {apiError && <p className="management-note" role="alert">{apiError}</p>}
                {selectedShipments.map((shipment) => <div className="team-row" key={shipment.id}><span><strong>{shipment.status} · pickup {shipment.pickupStatus.toLowerCase().replaceAll("_", " ")}</strong><small>{shipment.trackingNumber ? `AWB ${shipment.trackingNumber}` : `Provider ref ${shipment.providerReference ?? "pending"}`}{shipment.pickupScheduledAt ? ` · ${new Date(shipment.pickupScheduledAt).toLocaleString()}` : ""}</small></span><div className="admin-heading-actions">{shipment.pickupStatus === "NOT_SCHEDULED" && shipment.trackingNumber && <button className="admin-button admin-button-outline" type="button" disabled={shipmentBusy} onClick={() => void updateShipmentAction(shipment, "pickup")}>Schedule pickup</button>}{shipment.labelUrl ? <a className="admin-button admin-button-outline" href={shipment.labelUrl} target="_blank" rel="noreferrer">Open label</a> : shipment.trackingNumber && <button className="admin-button admin-button-outline" type="button" disabled={shipmentBusy} onClick={() => void updateShipmentAction(shipment, "label")}>Generate label</button>}</div></div>)}
                {selectedOrder.apiId && selectedOrder.payment === "Paid" && selectedOrder.status === "Processing" && selectedShipments.length === 0 && <form className="management-add-form" onSubmit={(event) => { event.preventDefault(); void createShipment(); }}><label><span>Courier ID</span><input type="number" min="1" required value={shipmentCourierId} onChange={(event) => setShipmentCourierId(event.target.value)} placeholder="Shiprocket courier ID" /></label><label><span>Length (cm)</span><input type="number" min="0.01" step="0.01" required value={shipmentLength} onChange={(event) => setShipmentLength(event.target.value)} /></label><label><span>Breadth (cm)</span><input type="number" min="0.01" step="0.01" required value={shipmentBreadth} onChange={(event) => setShipmentBreadth(event.target.value)} /></label><label><span>Height (cm)</span><input type="number" min="0.01" step="0.01" required value={shipmentHeight} onChange={(event) => setShipmentHeight(event.target.value)} /></label><label><span>Weight (kg)</span><input type="number" min="0.01" step="0.01" required value={shipmentWeight} onChange={(event) => setShipmentWeight(event.target.value)} /></label><button className="admin-button admin-button-primary" type="submit" disabled={shipmentBusy}>{shipmentBusy ? "Creating shipment…" : "Create shipment & assign courier"}</button></form>}
                <div className="flow-actions">
                  <button
                    className="admin-button admin-button-outline"
                    type="button"
                    onClick={() => setSelectedOrder(null)}
                  >
                    Cancel
                  </button>
                  <button
                    className="admin-button admin-button-primary"
                    type="button"
                    onClick={() => {
                      void saveOrderStatus();
                    }}
                  >
                    Save fulfillment status
                  </button>
                </div>
              </section>
            </div>
          )}
          {productDialogOpen && (
            <div
              className="overlay"
              role="presentation"
              onMouseDown={(event) => {
                if (event.target === event.currentTarget)
                  setProductDialogOpen(false);
              }}
            >
              <form
                className="admin-dialog"
                onSubmit={saveProduct}
                aria-labelledby="product-dialog-title"
              >
                <button
                  className="admin-dialog-close"
                  type="button"
                  aria-label="Close product form"
                  onClick={() => setProductDialogOpen(false)}
                >
                  ×
                </button>
                <p className="eyebrow">CATALOG</p>
                <h2 id="product-dialog-title">Add product draft</h2>
                <label className="form-field">
                  <span>Product name</span>
                  <input
                    required
                    value={newProductName}
                    onChange={(event) => setNewProductName(event.target.value)}
                  />
                </label>
                <label className="form-field">
                  <span>SKU</span>
                  <input
                    required
                    value={newProductSku}
                    onChange={(event) => setNewProductSku(event.target.value)}
                  />
                </label>
                <label className="form-field">
                  <span>Category</span>
                  <select required value={newProductCategoryId} onChange={(event) => setNewProductCategoryId(event.target.value)}>
                    <option value="">Choose a category</option>
                    {categoryOptions.map((category) => <option value={category.id} key={category.id}>{category.name}</option>)}
                  </select>
                </label>
                <label className="form-field"><span>Currency</span><input required maxLength={3} value={newProductCurrency} onChange={(event) => setNewProductCurrency(event.target.value.toUpperCase())} placeholder="INR" /></label>
                <label className="form-field"><span>Size</span><input value={newProductSize} onChange={(event) => setNewProductSize(event.target.value)} placeholder="M" /></label>
                <label className="form-field"><span>Color</span><input value={newProductColor} onChange={(event) => setNewProductColor(event.target.value)} placeholder="Merchant supplied" /></label>
                <label className="form-field"><span>MRP (major units)</span><input type="number" min="0" step="0.01" required value={newProductMrp} onChange={(event) => setNewProductMrp(event.target.value)} /></label>
                <label className="form-field"><span>Selling price (major units)</span><input type="number" min="0" step="0.01" required value={newProductPrice} onChange={(event) => setNewProductPrice(event.target.value)} /></label>
                <label className="form-field">
                  <span>Opening stock</span>
                  <input
                    type="number"
                    min="0"
                    value={newProductStock}
                    onChange={(event) => setNewProductStock(event.target.value)}
                  />
                </label>
                <label className="cms-toggle-row"><span><strong>Media rights</strong><small>Confirm you own or have licensed every selected image.</small></span><input type="checkbox" checked={mediaRightsConfirmed} onChange={(event) => setMediaRightsConfirmed(event.target.checked)} /></label>
                <label className="form-field"><span><ImagePlus size={14} /> Product images</span><input type="file" accept="image/*" disabled={!mediaRightsConfirmed || mediaUploading} onChange={(event) => { const file = event.target.files?.[0]; if (file) void uploadProductImage(file); event.currentTarget.value = ""; }} /></label>
                {mediaUploading && <p className="management-note" role="status">Uploading image…</p>}
                {uploadedMedia.map((media, index) => <label className="form-field" key={media.mediaUrl}><span>Alternative text for image {index + 1}</span><input required maxLength={300} value={media.altText} onChange={(event) => setUploadedMedia((current) => current.map((item) => item.mediaUrl === media.mediaUrl ? { ...item, altText: event.target.value } : item))} placeholder="Describe the product image" /><small>{media.mediaUrl}</small></label>)}
                <p className="management-note">
                  Product is created as draft and will not be public until approved information and licensed media are supplied.
                </p>
                <button
                  className="admin-button admin-button-primary"
                  type="submit"
                >
                  Add draft product
                </button>
              </form>
            </div>
          )}
          {sizeEditorProduct && (
            <div className="overlay" role="presentation" onMouseDown={(event) => { if (event.target === event.currentTarget) setSizeEditorProduct(null); }}>
              <form className="admin-dialog" onSubmit={saveSizeAvailability} aria-labelledby="size-editor-title">
                <button className="admin-dialog-close" type="button" aria-label="Close size editor" onClick={() => setSizeEditorProduct(null)}>×</button>
                <p className="eyebrow">CATALOG · VARIANTS</p>
                <h2 id="size-editor-title">Available sizes</h2>
                <p>{sizeEditorProduct.name}</p>
                <p className="management-note">Edit the size label or switch a size off/on. SKU, price, inventory, and purchase history are unchanged. Only existing SKUs can be changed here.</p>
                {sizeEditorVariants.map((variant, index) => <div className="team-row" key={variant.sku}><span><strong>{variant.sku}</strong></span><label className="form-field"><span>Size</span><input maxLength={32} value={variant.size} onChange={(event) => setSizeEditorVariants((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, size: event.target.value } : item))} /></label><label className="cms-toggle-row"><span>Available</span><input type="checkbox" checked={variant.active} onChange={(event) => setSizeEditorVariants((current) => current.map((item, itemIndex) => itemIndex === index ? { ...item, active: event.target.checked } : item))} /></label></div>)}
                {apiError && <p className="management-note" role="alert">{apiError}</p>}
                <div className="flow-actions"><button className="admin-button admin-button-outline" type="button" onClick={() => setSizeEditorProduct(null)}>Cancel</button><button className="admin-button admin-button-primary" type="submit" disabled={sizeEditorBusy}>{sizeEditorBusy ? "Saving…" : "Save sizes"}</button></div>
              </form>
            </div>
          )}
        </div>
      </section>
    </main>
  );
}

function OrdersTable({
  rows,
  onOpen,
}: {
  rows: AdminOrderRow[];
  onOpen: (order: AdminOrderRow) => void;
}) {
  return (
    <div className="table-scroll">
      <table className="admin-table">
        <thead>
          <tr>
            <th>Order</th>
            <th>Customer</th>
            <th>Date</th>
            <th>Total</th>
            <th>Payment</th>
            <th>Order status</th>
            <th>
              <span className="visually-hidden">Open order</span>
            </th>
          </tr>
        </thead>
        <tbody>
          {rows.map((order) => (
            <tr key={order.id}>
              <td>
                <strong className="table-primary">{order.id}</strong>
              </td>
              <td>{order.customer}</td>
              <td>{order.date}</td>
              <td>{order.total}</td>
              <td>
                <StatusChip status={order.payment} />
              </td>
              <td>
                <StatusChip status={order.status} />
              </td>
              <td>
                <button
                  className="table-action"
                  type="button"
                  aria-label={`Open order ${order.id}`}
                  onClick={() => onOpen(order)}
                >
                  <ArrowRight size={15} />
                </button>
              </td>
            </tr>
          ))}
        </tbody>
      </table>
      {rows.length === 0 && (
        <div className="table-empty">{t("admin.noOrdersFound")}</div>
      )}
    </div>
  );
}

function StatusChip({ status }: { status: string }) {
  const tone =
    status === "Paid" || status === "Published" || status === "Delivered"
      ? "success"
      : status === "Pending" ||
          status === "Low stock" ||
          status === "Processing"
        ? "warning"
        : status === "Out of stock" || status === "Refunded"
          ? "danger"
          : "info";
  return (
    <span className={`status-chip ${tone}`}>
      <i />
      {status}
    </span>
  );
}
