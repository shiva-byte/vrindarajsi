"use client";

import { useSyncExternalStore } from "react";

export const API_BASE_URL = process.env.NEXT_PUBLIC_API_BASE_URL ?? "http://127.0.0.1:8080/api/v1";
export const CART_ID_KEY = "vrindarajsi.cart-id";

let accessToken: string | null = null;
let refreshInFlight: Promise<boolean> | null = null;
const authSubscribers = new Set<() => void>();

export type ApiUser = { id: string; email: string; displayName: string; role: string; emailVerified: boolean };
export type AuthResponse = { accessToken: string; tokenType: "Bearer"; accessTokenExpiresAt: string; user: ApiUser };
export type ApiVariant = { id: string; sku: string; size: string | null; color: string | null; fabric: string | null; mrpMinor: number; sellingPriceMinor: number; currency: string; availableQuantity: number; lowStockThreshold: number };
export type ApiProduct = { id: string; name: string; slug: string; shortDescription: string | null; description: string | null; status: string; featured: boolean; category: { id: string; name: string; slug: string }; variants: ApiVariant[]; media: { id: string; mediaUrl: string; mediaType: string; altText: string | null; sortOrder: number }[] };
export type ApiCartLine = { id: string; variantId: string; productName: string; sku: string; size: string | null; color: string | null; imageUrl: string | null; imageAlt: string | null; unitPriceMinor: number; currency: string; quantity: number; availableQuantity: number };
export type ApiCart = { id: string; items: ApiCartLine[]; itemCount: number; subtotalMinor: number; currency: string | null; expiresAt: string };
export type ApiCheckoutAddress = { fullName: string; email: string; phone: string; addressLine: string; city: string; region: string; postalCode: string; countryCode: string };
export type ApiCheckoutQuote = { cartId: string; currency: string; subtotalMinor: number; taxMinor: number; shippingMinor: number; totalMinor: number; taxIncludedInSubtotal: boolean; message: string };
export type ApiPlaceOrder = { orderId: string; orderNumber: string; paymentProvider: string; providerOrderId: string; publicKeyId: string; currency: string; amountMinor: number; paymentStatus: string };

function notifyAuthSubscribers() {
  authSubscribers.forEach((subscriber) => subscriber());
}

export function getAccessToken() { return accessToken; }

export function setAccessToken(token: string | null) {
  accessToken = token;
  notifyAuthSubscribers();
}

function subscribeToAuth(subscriber: () => void) {
  authSubscribers.add(subscriber);
  return () => authSubscribers.delete(subscriber);
}

export function useApiSession() {
  return useSyncExternalStore(subscribeToAuth, () => accessToken !== null, () => false);
}

async function refreshAccessToken() {
  if (refreshInFlight) return refreshInFlight;
  refreshInFlight = fetch(`${API_BASE_URL}/auth/refresh`, { method: "POST", credentials: "include" })
    .then(async (response) => {
      if (!response.ok) {
        setAccessToken(null);
        return false;
      }
      const session = await response.json() as AuthResponse;
      setAccessToken(session.accessToken);
      return true;
    })
    .catch(() => {
      setAccessToken(null);
      return false;
    })
    .finally(() => { refreshInFlight = null; });
  return refreshInFlight;
}

export async function restoreApiSession() {
  return accessToken !== null || refreshAccessToken();
}

export async function apiRequest<T>(path: string, init: RequestInit = {}, retry = true): Promise<T> {
  const headers = new Headers(init.headers);
  if (init.body && !headers.has("Content-Type")) headers.set("Content-Type", "application/json");
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);

  const response = await fetch(`${API_BASE_URL}${path}`, { ...init, headers, credentials: "include" });
  if (response.status === 401 && retry && !path.startsWith("/auth/")) {
    if (await refreshAccessToken()) return apiRequest<T>(path, init, false);
  }

  const contentType = response.headers.get("content-type") ?? "";
  const result = contentType.includes("application/json") ? await response.json() as unknown : null;
  if (!response.ok) {
    const body = result as { message?: string } | null;
    throw new Error(body?.message ?? `Request failed (${response.status}).`);
  }
  return result as T;
}

export async function apiDownload(path: string, retry = true): Promise<Blob> {
  const headers = new Headers();
  if (accessToken) headers.set("Authorization", `Bearer ${accessToken}`);
  const response = await fetch(`${API_BASE_URL}${path}`, { headers, credentials: "include" });
  if (response.status === 401 && retry && await refreshAccessToken()) return apiDownload(path, false);
  if (!response.ok) {
    const body = await response.json().catch(() => null) as { message?: string } | null;
    throw new Error(body?.message ?? `Request failed (${response.status}).`);
  }
  return response.blob();
}

export async function signIn(email: string, password: string) {
  const response = await apiRequest<AuthResponse>("/auth/login", { method: "POST", body: JSON.stringify({ email, password }) }, false);
  setAccessToken(response.accessToken);
  return response.user;
}

export async function signUp(email: string, password: string, displayName: string) {
  const response = await apiRequest<AuthResponse>("/auth/register", { method: "POST", body: JSON.stringify({ email, password, displayName }) }, false);
  setAccessToken(response.accessToken);
  return response.user;
}

export async function signOut() {
  try { await apiRequest("/auth/logout", { method: "POST" }, false); }
  finally { setAccessToken(null); }
}

export async function currentApiUser() {
  await restoreApiSession();
  if (!accessToken) return null;
  return apiRequest<ApiUser>("/auth/me");
}

export function getCartId() {
  return localStorage.getItem(CART_ID_KEY);
}

export async function getOrCreateCartId() {
  const currentId = getCartId();
  if (currentId) return currentId;
  const cart = await apiRequest<ApiCart>("/carts", { method: "POST" });
  localStorage.setItem(CART_ID_KEY, cart.id);
  return cart.id;
}

export async function getApiCart() {
  const cartId = getCartId();
  if (!cartId) return null;
  return apiRequest<ApiCart>(`/carts/${cartId}`);
}