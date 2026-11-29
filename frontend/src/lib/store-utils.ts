export type ProductVariantOption = {
  id: string;
  sku: string;
  size: string | null;
  color: string | null;
  fabric: string | null;
  mrpMinor: number;
  sellingPriceMinor: number;
  currency: string;
  availableQuantity: number;
  lowStockThreshold: number;
};

export type Product = {
  id: number;
  name: string;
  category: string;
  price: number;
  image: string;
  color: string;
  label?: string;
  backendId?: string;
  variants?: ProductVariantOption[];
  currency?: string;
  description?: string | null;
  shortDescription?: string | null;
};

export const imageUrl = (id: string, width = 900) =>
  `https://images.unsplash.com/${id}?auto=format&fit=crop&w=${width}&q=85`;
