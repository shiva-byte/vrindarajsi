"use client";

import { FormEvent, useEffect, useState } from "react";
import { apiRequest } from "@/lib/api-client";

type Category = { id: string; name: string; slug: string; description: string | null; visible: boolean; sortOrder: number };
type Collection = { id: string; name: string; slug: string; description: string | null; status: string; featuredOnHomepage: boolean };
type Coupon = { id: string; code: string; couponType: string; valueMinor: number; minimumCartMinor: number; maximumDiscountMinor: number | null; usageLimit: number | null; usedCount: number; startsAt: string | null; expiresAt: string | null; active: boolean };
type Review = { id: string; productSlug: string; productName: string; reviewer: string; rating: number; body: string; status: string; verifiedPurchase: boolean; createdAt: string };
type StoreSection = { id: string; sectionKey: string; title: string; content: Record<string, unknown>; visible: boolean; sortOrder: number; updatedAt: string };
type CheckoutSettings = { currency: string | null; taxRateBasisPoints: number | null; pricesIncludeTax: boolean | null; flatShippingMinor: number | null; returnWindowDays: number | null; checkoutEnabled: boolean };

const slugify = (value: string) => value.trim().toLowerCase().replace(/[^a-z0-9]+/g, "-").replace(/(^-|-$)/g, "");

export default function AdminConfigurationPanel({ section }: { section: string }) {
  const [categories, setCategories] = useState<Category[]>([]);
  const [collections, setCollections] = useState<Collection[]>([]);
  const [coupons, setCoupons] = useState<Coupon[]>([]);
  const [reviews, setReviews] = useState<Review[]>([]);
  const [storeSections, setStoreSections] = useState<StoreSection[]>([]);
  const [loadingSection, setLoadingSection] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [message, setMessage] = useState("");
  const [name, setName] = useState("");
  const [description, setDescription] = useState("");
  const [couponType, setCouponType] = useState("FLAT");
  const [couponValue, setCouponValue] = useState("");
  const [minimumCart, setMinimumCart] = useState("");
  const [usageLimit, setUsageLimit] = useState("");
  const [contentDrafts, setContentDrafts] = useState<Record<string, string>>({});
  const [settingsDraft, setSettingsDraft] = useState<CheckoutSettings | null>(null);

  useEffect(() => {
    let active = true;
    const request = section === "Categories"
      ? apiRequest<Category[]>("/admin/categories").then((result) => { if (active) setCategories(result); })
      : section === "Collections"
        ? apiRequest<Collection[]>("/admin/collections").then((result) => { if (active) setCollections(result); })
        : section === "Coupons"
          ? apiRequest<Coupon[]>("/admin/coupons").then((result) => { if (active) setCoupons(result); })
          : section === "Reviews"
            ? apiRequest<Review[]>("/admin/reviews").then((result) => { if (active) setReviews(result); })
            : section === "Storefront"
              ? apiRequest<StoreSection[]>("/admin/storefront/sections").then((result) => { if (active) { setStoreSections(result); setContentDrafts(Object.fromEntries(result.map((item) => [item.sectionKey, JSON.stringify(item.content, null, 2)]))); } })
              : apiRequest<CheckoutSettings>("/admin/settings/checkout").then((result) => { if (active) setSettingsDraft(result); });
    void request.catch((requestError: Error) => { if (active) setError(requestError.message); }).finally(() => { if (active) setLoadingSection(section); });
    return () => { active = false; };
  }, [section]);

  const createCategory = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void apiRequest<Category>("/admin/categories", { method: "POST", body: JSON.stringify({ name: name.trim(), slug: slugify(name), description: description.trim(), visible: false, sortOrder: categories.length }) }).then((result) => { setCategories((current) => [...current, result]); setName(""); setDescription(""); setMessage("Category saved as hidden."); }).catch((requestError: Error) => setError(requestError.message));
  };

  const saveCategory = (category: Category, visible: boolean) => {
    void apiRequest<Category>(`/admin/categories/${category.id}`, { method: "PUT", body: JSON.stringify({ name: category.name, slug: category.slug, description: category.description ?? "", visible, sortOrder: category.sortOrder }) }).then((result) => setCategories((current) => current.map((item) => item.id === result.id ? result : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const createCollection = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    void apiRequest<Collection>("/admin/collections", { method: "POST", body: JSON.stringify({ name: name.trim(), slug: slugify(name), description: description.trim(), status: "DRAFT", featuredOnHomepage: false }) }).then((result) => { setCollections((current) => [...current, result]); setName(""); setDescription(""); setMessage("Collection saved as draft."); }).catch((requestError: Error) => setError(requestError.message));
  };

  const updateCollection = (collection: Collection, changes: Partial<Pick<Collection, "status" | "featuredOnHomepage">>) => {
    const updated = { ...collection, ...changes };
    void apiRequest<Collection>(`/admin/collections/${collection.id}`, { method: "PUT", body: JSON.stringify({ name: updated.name, slug: updated.slug, description: updated.description ?? "", status: updated.status, featuredOnHomepage: updated.featuredOnHomepage }) }).then((result) => setCollections((current) => current.map((item) => item.id === result.id ? result : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const createCoupon = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    const valueMinor = couponType === "PERCENTAGE" ? Math.round(Number(couponValue) * 100) : couponType === "FREE_SHIPPING" ? 0 : Number(couponValue);
    void apiRequest<Coupon>("/admin/coupons", { method: "POST", body: JSON.stringify({ code: name.trim().toUpperCase(), couponType, valueMinor, minimumCartMinor: Number(minimumCart || 0), maximumDiscountMinor: null, usageLimit: usageLimit ? Number(usageLimit) : null, startsAt: null, expiresAt: null, active: false }) }).then((result) => { setCoupons((current) => [result, ...current]); setName(""); setCouponValue(""); setMinimumCart(""); setUsageLimit(""); setMessage("Coupon created inactive. Review its terms before activation."); }).catch((requestError: Error) => setError(requestError.message));
  };

  const setCouponActive = (coupon: Coupon, active: boolean) => {
    void apiRequest<Coupon>(`/admin/coupons/${coupon.id}/active`, { method: "PATCH", body: JSON.stringify({ active }) }).then((result) => setCoupons((current) => current.map((item) => item.id === result.id ? result : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const moderateReview = (review: Review, status: string) => {
    void apiRequest<Review>(`/admin/reviews/${review.id}`, { method: "PATCH", body: JSON.stringify({ status }) }).then((result) => setReviews((current) => current.map((item) => item.id === result.id ? result : item))).catch((requestError: Error) => setError(requestError.message));
  };

  const saveSection = (storeSection: StoreSection) => {
    setError("");
    let content: Record<string, unknown>;
    try {
      content = JSON.parse(contentDrafts[storeSection.sectionKey] ?? "{}") as Record<string, unknown>;
    } catch {
      setError(`Content for ${storeSection.title} must be valid JSON.`);
      return;
    }
    void apiRequest<StoreSection>(`/admin/storefront/sections/${storeSection.sectionKey}`, { method: "PUT", body: JSON.stringify({ sectionKey: storeSection.sectionKey, title: storeSection.title, content, visible: storeSection.visible, sortOrder: storeSection.sortOrder }) }).then((result) => { setStoreSections((current) => current.map((item) => item.sectionKey === result.sectionKey ? result : item)); setContentDrafts((current) => ({ ...current, [result.sectionKey]: JSON.stringify(result.content, null, 2) })); }).catch((requestError: Error) => setError(requestError.message));
  };

  const saveSettings = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!settingsDraft) return;
    setError("");
    void apiRequest<CheckoutSettings>("/admin/settings/checkout", { method: "PUT", body: JSON.stringify(settingsDraft) }).then((result) => { setSettingsDraft(result); setMessage("Checkout settings saved."); }).catch((requestError: Error) => setError(requestError.message));
  };

  if (loadingSection !== section) return <section className="admin-panel management-panel"><p role="status">Loading {section.toLowerCase()}…</p></section>;
  const statusMessages = <>{error && <p className="management-note" role="alert">{error}</p>}{message && <p className="management-note" role="status">{message}</p>}</>;

  if (section === "Categories") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Categories</h2><p>{categories.length} categories · hidden on the storefront until enabled</p></div></div>{statusMessages}<form className="management-add-form" onSubmit={createCategory}><label><span className="visually-hidden">Category name</span><input required value={name} onChange={(event) => setName(event.target.value)} placeholder="Category name" /></label><label><span className="visually-hidden">Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Description" /></label><button className="admin-button admin-button-primary" type="submit">Add hidden category</button></form>{categories.map((category) => <div className="team-row" key={category.id}><span><strong>{category.name}</strong><small>/{category.slug} · sort {category.sortOrder}</small></span><button className="admin-button admin-button-outline" type="button" onClick={() => saveCategory(category, !category.visible)}>{category.visible ? "Hide" : "Show"}</button></div>)}</section>;

  if (section === "Collections") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Collections</h2><p>{collections.length} collections · new collections are drafts</p></div></div>{statusMessages}<form className="management-add-form" onSubmit={createCollection}><label><span className="visually-hidden">Collection name</span><input required value={name} onChange={(event) => setName(event.target.value)} placeholder="Collection name" /></label><label><span className="visually-hidden">Description</span><input value={description} onChange={(event) => setDescription(event.target.value)} placeholder="Description" /></label><button className="admin-button admin-button-primary" type="submit">Add draft collection</button></form>{collections.map((collection) => <div className="team-row" key={collection.id}><span><strong>{collection.name}</strong><small>/{collection.slug}</small></span><select aria-label={`Status for ${collection.name}`} value={collection.status} onChange={(event) => updateCollection(collection, { status: event.target.value })}><option value="DRAFT">Draft</option><option value="SCHEDULED">Scheduled</option><option value="PUBLISHED">Published</option><option value="ARCHIVED">Archived</option></select><label><span>Homepage</span><input type="checkbox" checked={collection.featuredOnHomepage} onChange={(event) => updateCollection(collection, { featuredOnHomepage: event.target.checked })} /></label></div>)}</section>;

  if (section === "Coupons") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Coupons</h2><p>{coupons.length} codes · all new codes start inactive</p></div></div>{statusMessages}<form className="management-add-form" onSubmit={createCoupon}><label><span className="visually-hidden">Coupon code</span><input required value={name} onChange={(event) => setName(event.target.value)} placeholder="Code" /></label><label><span className="visually-hidden">Discount type</span><select value={couponType} onChange={(event) => setCouponType(event.target.value)}><option value="FLAT">Flat amount</option><option value="PERCENTAGE">Percentage</option><option value="FREE_SHIPPING">Free shipping</option></select></label>{couponType !== "FREE_SHIPPING" && <label><span className="visually-hidden">Discount value</span><input required min="1" step="1" type="number" value={couponValue} onChange={(event) => setCouponValue(event.target.value)} placeholder={couponType === "PERCENTAGE" ? "Discount percent" : "Amount (minor units)"} /></label>}<label><span className="visually-hidden">Minimum cart amount</span><input min="0" step="1" type="number" value={minimumCart} onChange={(event) => setMinimumCart(event.target.value)} placeholder="Minimum cart (minor units)" /></label><label><span className="visually-hidden">Usage limit</span><input min="1" type="number" value={usageLimit} onChange={(event) => setUsageLimit(event.target.value)} placeholder="Usage limit (optional)" /></label><button className="admin-button admin-button-primary" type="submit">Create inactive code</button></form>{coupons.map((coupon) => <div className="team-row" key={coupon.id}><span><strong>{coupon.code}</strong><small>{coupon.couponType === "PERCENTAGE" ? `${coupon.valueMinor / 100}%` : coupon.couponType === "FLAT" ? `${coupon.valueMinor} minor units` : "Free shipping"} · minimum cart {coupon.minimumCartMinor} minor units · used {coupon.usedCount}{coupon.usageLimit ? ` / ${coupon.usageLimit}` : ""}</small></span><button className="admin-button admin-button-outline" type="button" onClick={() => setCouponActive(coupon, !coupon.active)}>{coupon.active ? "Deactivate" : "Activate"}</button></div>)}</section>;

  if (section === "Reviews") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Review moderation</h2><p>{reviews.length} customer reviews · verified-purchase status is server-derived</p></div></div>{statusMessages}{reviews.map((review) => <article className="management-entry" key={review.id}><span className="management-entry-copy"><strong>{review.productName} · {review.rating}/5</strong><small>{review.reviewer} · {review.verifiedPurchase ? "Verified purchase" : "Unverified"} · {review.status}</small><small>{review.body}</small></span><select aria-label={`Moderation status for review by ${review.reviewer}`} value={review.status} onChange={(event) => moderateReview(review, event.target.value)}><option value="PENDING">Pending</option><option value="APPROVED">Approved</option><option value="REJECTED">Rejected</option><option value="HIDDEN">Hidden</option></select></article>)}</section>;

  if (section === "Storefront") return <section className="admin-panel management-panel"><div className="panel-heading"><div><h2>Storefront content</h2><p>Sections with content are editable; visibility is persisted server-side.</p></div></div>{statusMessages}{storeSections.map((storeSection) => <article className="management-entry cms-section" key={storeSection.sectionKey}><label className="cms-toggle-row"><span><strong>{storeSection.title}</strong><small>{storeSection.sectionKey} · updated {new Date(storeSection.updatedAt).toLocaleString()}</small></span><input type="checkbox" checked={storeSection.visible} onChange={(event) => setStoreSections((current) => current.map((item) => item.sectionKey === storeSection.sectionKey ? { ...item, visible: event.target.checked } : item))} /></label><textarea aria-label={`Content JSON for ${storeSection.title}`} rows={6} value={contentDrafts[storeSection.sectionKey] ?? "{}"} onChange={(event) => setContentDrafts((current) => ({ ...current, [storeSection.sectionKey]: event.target.value }))} /><button className="admin-button admin-button-outline" type="button" onClick={() => saveSection(storeSection)}>Save section</button></article>)}{storeSections.length === 0 && <p className="management-note">No storefront sections are configured yet.</p>}</section>;

  return <form className="admin-panel management-panel settings-preview" onSubmit={saveSettings}><div className="panel-heading"><div><h2>Checkout settings</h2><p>Checkout remains disabled until approved business settings are saved.</p></div></div>{statusMessages}{settingsDraft && <><div className="settings-grid"><label className="form-field"><span>Store currency</span><input required maxLength={3} pattern="[A-Z]{3}" value={settingsDraft.currency ?? ""} onChange={(event) => setSettingsDraft({ ...settingsDraft, currency: event.target.value.toUpperCase() })} placeholder="e.g. INR" /></label><label className="form-field"><span>Tax rate (basis points)</span><input required min={0} max={10000} type="number" value={settingsDraft.taxRateBasisPoints ?? ""} onChange={(event) => setSettingsDraft({ ...settingsDraft, taxRateBasisPoints: event.target.value === "" ? null : Number(event.target.value) })} /></label><label className="form-field"><span>Flat shipping amount (minor units)</span><input required min={0} type="number" value={settingsDraft.flatShippingMinor ?? ""} onChange={(event) => setSettingsDraft({ ...settingsDraft, flatShippingMinor: event.target.value === "" ? null : Number(event.target.value) })} /></label><label className="form-field"><span>Return window (days)</span><input required min={1} max={365} type="number" value={settingsDraft.returnWindowDays ?? ""} onChange={(event) => setSettingsDraft({ ...settingsDraft, returnWindowDays: event.target.value === "" ? null : Number(event.target.value) })} /></label><label className="form-field"><span>Prices include tax</span><input type="checkbox" checked={settingsDraft.pricesIncludeTax ?? false} onChange={(event) => setSettingsDraft({ ...settingsDraft, pricesIncludeTax: event.target.checked })} /></label><label className="form-field"><span>Enable checkout</span><input type="checkbox" checked={settingsDraft.checkoutEnabled} onChange={(event) => setSettingsDraft({ ...settingsDraft, checkoutEnabled: event.target.checked })} /></label></div><p className="management-note">Currency, tax treatment, shipping, and return-window values are business decisions. Provider credentials are configured only through server environment variables.</p><button className="admin-button admin-button-primary" type="submit">Save checkout settings</button></>}</form>;
}
