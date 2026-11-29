"use client";

import Image from "next/image";
import Link from "next/link";
import {
  ArrowDown,
  ArrowLeft,
  ArrowRight,
  ChevronDown,
  Heart,
  Menu,
  Minus,
  Plus,
  Search,
  ShoppingBag,
  SlidersHorizontal,
  Sparkles,
  UserRound,
  X,
} from "lucide-react";
import { useEffect, useMemo, useState } from "react";
import { imageUrl, type Product, type ProductVariantOption } from "@/lib/store-utils";
import {
  apiRequest,
  currentApiUser,
  getApiCart,
  getOrCreateCartId,
  restoreApiSession,
  type ApiUser,
  type ApiCart,
  type ApiProduct,
} from "@/lib/api-client";

function formatCurrency(minorAmount: number, currency = "INR") {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency }).format(
    minorAmount / 100,
  );
}

function fromApiProduct(product: ApiProduct, index: number): Product {
  const firstVariant = product.variants[0];
  const firstImage = product.media.find((item) => item.mediaType === "IMAGE");
  return {
    id: index + 1,
    backendId: product.id,
    name: product.name,
    category: product.category.name,
    price: firstVariant ? firstVariant.sellingPriceMinor / 100 : 0,
    currency: firstVariant?.currency ?? "INR",
    image: firstImage?.mediaUrl ?? "",
    color: firstVariant?.color ?? "",
    variants: product.variants,
    description: product.description,
    shortDescription: product.shortDescription,
  };
}

function productImage(product: Product, width: number) {
  return product.image.startsWith("http")
    ? product.image
    : imageUrl(product.image, width);
}

export default function Storefront() {
  const [category, setCategory] = useState("All pieces");
  const [query, setQuery] = useState("");
  const [sort, setSort] = useState("Featured");
  const [wishlistOnly, setWishlistOnly] = useState(false);
  const [catalogProducts, setCatalogProducts] = useState<Product[]>([]);
  const [apiCart, setApiCart] = useState<ApiCart | null>(null);
  const [apiConnected, setApiConnected] = useState(false);
  const [apiUser, setApiUser] = useState<ApiUser | null>(null);
  const [apiWishlist, setApiWishlist] = useState<string[]>([]);
  const [apiError, setApiError] = useState("");
  const [selectedProduct, setSelectedProduct] = useState<Product | null>(null);
  const [selectedSize, setSelectedSize] = useState("");
  const [selectedColor, setSelectedColor] = useState("");
  const [bagOpen, setBagOpen] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [searchOpen, setSearchOpen] = useState(false);

  useEffect(() => {
    let active = true;
    const loadStore = async () => {
      try {
        await restoreApiSession();
        const signedInUser = await currentApiUser().catch(() => null);
        const catalog = await apiRequest<{ items: ApiProduct[] }>(
          "/products?page=0&pageSize=100&availability=true",
        );
        if (!active) return;
        setApiUser(signedInUser);
        setCatalogProducts(catalog.items.map(fromApiProduct));
        setApiConnected(true);
        setApiCart(await getApiCart());
        if (signedInUser) {
          const savedItems = await apiRequest<{ variantId: string }[]>("/customer/wishlist");
          if (active) setApiWishlist(savedItems.map((item) => item.variantId));
        }
      } catch (error) {
        if (!active) return;
        setApiConnected(false);
        setCatalogProducts([]);
        setApiError(
          error instanceof Error
            ? error.message
            : "Store API is unavailable.",
        );
      }
    };
    void loadStore();
    return () => {
      active = false;
    };
  }, []);

  const visibleProducts = useMemo(() => {
    const filtered = catalogProducts.filter((product) => {
      const matchesCategory =
        category === "All pieces" || product.category === category;
      const matchesQuery =
        `${product.name} ${product.category} ${product.color}`
          .toLowerCase()
          .includes(query.toLowerCase());
      const isSaved = apiConnected && apiUser
        ? product.variants?.some((variant) => apiWishlist.includes(variant.id)) ?? false
        : false;
      const matchesWishlist = !wishlistOnly || isSaved;
      return matchesCategory && matchesQuery && matchesWishlist;
    });
    if (sort === "Price: low to high")
      return [...filtered].sort((a, b) => a.price - b.price);
    if (sort === "Price: high to low")
      return [...filtered].sort((a, b) => b.price - a.price);
    return filtered;
  }, [apiConnected, apiUser, apiWishlist, catalogProducts, category, query, sort, wishlistOnly]);
  const categoryOptions = useMemo(
    () => [
      "All pieces",
      ...new Set(catalogProducts.map((product) => product.category)),
    ],
    [catalogProducts],
  );

  const bagCount = apiCart?.itemCount ?? 0;

  const openProduct = (product: Product) => {
    setSelectedProduct(product);
    setSelectedSize("");
    setSelectedColor(
      product.variants?.find((variant) => variant.availableQuantity > 0)
        ?.color ?? product.color,
    );
  };

  const addToBag = async (product: Product, size: string) => {
    if (!size) return;
    const variant = product.variants?.find(
      (item: ProductVariantOption) =>
        item.size === size &&
        item.color === selectedColor &&
        item.availableQuantity > 0,
    );
    if (!variant) {
      setApiError("That variant is not available. Choose another size.");
      return;
    }
    try {
      const cartId = await getOrCreateCartId();
      const updatedCart = await apiRequest<ApiCart>(`/carts/${cartId}/items`, {
        method: "POST",
        body: JSON.stringify({ variantId: variant.id, quantity: 1 }),
      });
      setApiCart(updatedCart);
      setSelectedProduct(null);
      setBagOpen(true);
      setApiError("");
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to update your bag.");
    }
  };

  const toggleProductWishlist = async (product: Product) => {
    if (apiConnected && apiUser) {
      const variant = product.variants?.find((item) => item.availableQuantity > 0);
      if (!variant) {
        setApiError("No available variant can be saved right now.");
        return;
      }
      try {
        if (apiWishlist.includes(variant.id)) {
          await apiRequest(`/customer/wishlist/${variant.id}`, { method: "DELETE" });
          setApiWishlist((current) => current.filter((id) => id !== variant.id));
        } else {
          await apiRequest("/customer/wishlist", { method: "POST", body: JSON.stringify({ variantId: variant.id }) });
          setApiWishlist((current) => [...current, variant.id]);
        }
      } catch (error) {
        setApiError(error instanceof Error ? error.message : "Unable to update your wishlist.");
      }
      return;
    }
    setApiError("Sign in to save products to your wishlist.");
  };

  const isProductSaved = (product: Product) => Boolean(apiUser && product.variants?.some((variant) => apiWishlist.includes(variant.id)));
  const wishlistCount = apiUser ? apiWishlist.length : 0;

  const updateApiCartItem = async (itemId: string, quantity: number) => {
    const cartId = apiCart?.id;
    if (!cartId) return;
    try {
      if (quantity < 1) {
        await apiRequest(`/carts/${cartId}/items/${itemId}`, {
          method: "DELETE",
        });
        setApiCart(await apiRequest<ApiCart>(`/carts/${cartId}`));
      } else {
        setApiCart(
          await apiRequest<ApiCart>(`/carts/${cartId}/items/${itemId}`, {
            method: "PUT",
            body: JSON.stringify({ quantity }),
          }),
        );
      }
    } catch (error) {
      setApiError(
        error instanceof Error ? error.message : "Unable to update your bag.",
      );
    }
  };

  const selectableVariants = selectedProduct?.variants?.filter(
    (variant) => variant.availableQuantity > 0,
  );
  const colorOptions = selectedProduct?.variants
    ? [...new Set(selectableVariants?.map((variant) => variant.color).filter((color): color is string => Boolean(color)))]
    : [];
  const sizeOptions = selectedProduct?.variants
    ? [...new Set(selectableVariants?.filter((variant) => !selectedColor || variant.color === selectedColor).map((variant) => variant.size).filter((size): size is string => Boolean(size)))]
    : [];
  const selectedVariant = selectableVariants?.find(
    (variant) => variant.size === selectedSize && variant.color === selectedColor,
  );
  return (
    <main className="storefront" id="top">
      <div className="preview-note">
        <Sparkles aria-hidden="true" size={13} />
        <span>
          {apiConnected ? "Connected store catalog" : apiError || "Connecting to store…"}
        </span>
        <Link href="/admin">
          Admin portal <ArrowRight size={13} aria-hidden="true" />
        </Link>
      </div>
      <header className="site-header">
        <button
          className="icon-button mobile-menu-button"
          type="button"
          aria-label={menuOpen ? "Close navigation" : "Open navigation"}
          aria-expanded={menuOpen}
          onClick={() => setMenuOpen(!menuOpen)}
        >
          {menuOpen ? <X /> : <Menu />}
        </button>
        <Link className="wordmark" href="/" aria-label="vrindarajsi home">
          vrindarajsi<span className="wordmark-dot">.</span>
        </Link>
        <nav
          className={`main-nav ${menuOpen ? "main-nav-open" : ""}`}
          aria-label="Main navigation"
        >
          <a href="#new-arrivals" onClick={() => setMenuOpen(false)}>
            New arrivals
          </a>
          <a href="#shop" onClick={() => setMenuOpen(false)}>
            Clothing <ChevronDown size={13} aria-hidden="true" />
          </a>
          <a href="#collections" onClick={() => setMenuOpen(false)}>
            Collections
          </a>
          <a href="#story" onClick={() => setMenuOpen(false)}>
            Our story
          </a>
        </nav>
        <div className="header-actions">
          <button
            className="icon-button"
            type="button"
            aria-label="Search products"
            onClick={() => {
              setSearchOpen(!searchOpen);
              document
                .getElementById("shop")
                ?.scrollIntoView({ behavior: "smooth" });
            }}
          >
            <Search />
          </button>
          <button
            className={`icon-button wishlist-header ${wishlistOnly ? "is-saved" : ""}`}
            type="button"
            aria-label={`Wishlist, ${wishlistCount} saved items`}
            aria-pressed={wishlistOnly}
            onClick={() => {
              setCategory("All pieces");
              setQuery("");
              setWishlistOnly(!wishlistOnly);
              document
                .getElementById("shop")
                ?.scrollIntoView({ behavior: "smooth" });
            }}
          >
            <Heart fill={wishlistOnly ? "currentColor" : "none"} />
              {wishlistCount > 0 && (
                <span className="header-count">{wishlistCount}</span>
            )}
          </button>
          <Link
            className="icon-button account-header"
            href="/account"
            aria-label="Account and orders"
          >
            <UserRound />
          </Link>
          <button
            className="bag-button"
            type="button"
            onClick={() => setBagOpen(true)}
          >
            <ShoppingBag size={18} aria-hidden="true" />
            <span>Bag</span>
            <span className="bag-count">{bagCount}</span>
          </button>
        </div>
      </header>
      {searchOpen && (
        <div className="search-strip">
          <Search size={18} aria-hidden="true" />
          <label className="visually-hidden" htmlFor="store-search">
            Search products
          </label>
          <input
            autoFocus
            id="store-search"
            value={query}
            onChange={(event) => setQuery(event.target.value)}
            placeholder="Search styles, colours, categories"
          />
          <button
            type="button"
            aria-label="Close search"
            onClick={() => setSearchOpen(false)}
          >
            <X size={18} />
          </button>
        </div>
      )}

      <section className="hero" aria-labelledby="hero-title">
        <Image
          className="hero-image"
          src={imageUrl("photo-1610030469983-98e550d6193c", 2200)}
          alt="A softly lit editorial portrait in Indian occasion wear"
          fill
          priority
          sizes="100vw"
        />
        <div className="hero-shade" />
        <div className="hero-copy">
          <p className="eyebrow hero-eyebrow">A new season, softly told</p>
          <h1 id="hero-title">
            Everyday,
            <br />
            in your own rhythm.
          </h1>
          <p className="hero-description">
            A considered edit of Indian wear for the days that are yours.
          </p>
          <a className="button button-light" href="#new-arrivals">
            Explore the collection <ArrowRight size={16} aria-hidden="true" />
          </a>
        </div>
        <span className="hero-index">
          01 <span /> 03
        </span>
        <span className="hero-caption">The everyday edit · 2026</span>
      </section>

      <section className="intro-band" id="story">
        <p>Made for the in-between moments, and the ones you make memorable.</p>
        <span>Thoughtful silhouettes. Room to be yourself.</span>
      </section>

      <section className="collection-section" id="collections">
        <div className="section-heading collection-heading">
          <div>
            <p className="eyebrow">Find your feeling</p>
            <h2>Collections to come back to</h2>
          </div>
          <a className="text-link" href="#shop">
            View all collections <ArrowRight size={15} aria-hidden="true" />
          </a>
        </div>
        <div className="collection-grid">
          <a
            className="collection-tile collection-tile-large"
            href="#shop"
            onClick={() => setCategory("Kurta sets")}
          >
            <Image
              src={imageUrl("photo-1610030469983-98e550d6193c", 1100)}
              alt="A look from the everyday edit"
              fill
              sizes="(max-width: 700px) 100vw, 55vw"
            />
            <span className="collection-tile-copy">
              <small>01 / THE EVERYDAY EDIT</small>
              <strong>Ease, in every detail</strong>
              <span>
                Discover the edit <ArrowRight size={15} />
              </span>
            </span>
          </a>
          <a
            className="collection-tile collection-tile-small"
            href="#shop"
            onClick={() => setCategory("Anarkali suits")}
          >
            <Image
              src={imageUrl("photo-1617627143750-d86bc21e42bb", 900)}
              alt="An occasion-ready silhouette"
              fill
              sizes="(max-width: 700px) 100vw, 40vw"
            />
            <span className="collection-tile-copy">
              <small>02 / THE GATHERING EDIT</small>
              <strong>For the lovely occasions</strong>
              <span>
                Explore occasion wear <ArrowRight size={15} />
              </span>
            </span>
          </a>
        </div>
      </section>

      <section className="product-section" id="shop">
        <div className="section-heading product-heading" id="new-arrivals">
          <div>
            <p className="eyebrow">A little something new</p>
            <h2>Pieces to live in</h2>
          </div>
          <p className="sample-caption">{apiConnected ? "Prices and availability from the store API" : "Catalog is unavailable"}</p>
        </div>
        <div className="shop-toolbar">
          <div
            className="category-tabs"
            role="group"
            aria-label="Filter by category"
          >
            {categoryOptions.map((item) => (
              <button
                className={
                  category === item ? "category-tab active" : "category-tab"
                }
                type="button"
                key={item}
                onClick={() => setCategory(item)}
              >
                {item}
              </button>
            ))}
          </div>
          <label className="sort-control">
            <SlidersHorizontal size={15} aria-hidden="true" />
            <span className="visually-hidden">Sort products</span>
            <select
              value={sort}
              onChange={(event) => setSort(event.target.value)}
            >
              <option>Featured</option>
              <option>Price: low to high</option>
              <option>Price: high to low</option>
            </select>
          </label>
        </div>
        {apiError && (
          <p className="field-error" role="status">
            {apiError}
          </p>
        )}
        {visibleProducts.length ? (
          <div className="product-grid">
            {visibleProducts.map((product) => (
              <article className="product-card" key={product.id}>
                <button
                  className="product-image-button"
                  type="button"
                  onClick={() => openProduct(product)}
                  aria-label={`View ${product.name}`}
                >
                  <span className="product-image-wrap">
                    {product.image && (
                      <Image
                        src={productImage(product, 800)}
                        alt={`${product.name}${product.color ? ` in ${product.color}` : ""}`}
                        fill
                        sizes="(max-width: 600px) 50vw, (max-width: 1000px) 33vw, 25vw"
                      />
                    )}
                    {product.label && (
                      <span className="product-label">{product.label}</span>
                    )}
                  </span>
                </button>
                <button
                    className={`product-heart ${isProductSaved(product) ? "is-saved" : ""}`}
                  type="button"
                    aria-label={
                      isProductSaved(product)
                      ? `Remove ${product.name} from wishlist`
                      : `Add ${product.name} to wishlist`
                  }
                    onClick={() => void toggleProductWishlist(product)}
                >
                  <Heart
                    size={18}
                    fill={
                      isProductSaved(product) ? "currentColor" : "none"
                    }
                  />
                </button>
                <div className="product-info">
                  <p className="product-category">
                    {product.category}
                    {product.color && <span> · {product.color}</span>}
                  </p>
                  <button
                    className="product-name"
                    type="button"
                    onClick={() => openProduct(product)}
                  >
                    {product.name}
                  </button>
                  <div className="product-price-row">
                    <span>
                      {formatCurrency(
                        Math.round(product.price * 100),
                        product.currency,
                      )}
                    </span>
                    <button
                      type="button"
                      onClick={() => openProduct(product)}
                      aria-label={`Choose a size for ${product.name}`}
                    >
                      Choose size <Plus size={14} />
                    </button>
                  </div>
                </div>
              </article>
            ))}
          </div>
        ) : (
          <div className="empty-results">
            <Search size={23} />
            <h3>
              {wishlistOnly && apiWishlist.length === 0
                ? "Your wishlist is empty"
                : "No pieces found"}
            </h3>
            <p>
              {wishlistOnly && apiWishlist.length === 0
                ? "Save a piece with the heart to keep it close."
                : "Try a different search or browse all pieces."}
            </p>
            <button
              className="text-link"
              type="button"
              onClick={() => {
                setQuery("");
                setCategory("All pieces");
                setWishlistOnly(false);
              }}
            >
              Clear filters <ArrowRight size={15} />
            </button>
          </div>
        )}
        <div className="catalog-bottom">
          <span>
            Showing {visibleProducts.length}{" "}
            products
          </span>
          <button
            className="button button-outline"
            type="button"
            onClick={() => {
              setCategory("All pieces");
              setQuery("");
            }}
          >
            View all pieces <ArrowDown size={15} />
          </button>
        </div>
      </section>

      <section className="story-banner">
        <div className="story-copy">
          <p className="eyebrow">A note from us</p>
          <h2>
            Getting dressed
            <br />
            should feel like you.
          </h2>
          <p>
            Thoughtful colour, considered shapes, and space to make every piece
            your own.
          </p>
          <a className="text-link" href="#shop">
            Meet your next favourite <ArrowRight size={15} />
          </a>
        </div>
        <div className="story-image">
          <Image
            src={imageUrl("photo-1597983073493-88cd35cf93b0", 1100)}
            alt="Colour and texture inspiration from the collection"
            fill
            sizes="(max-width: 700px) 100vw, 50vw"
          />
        </div>
      </section>

      <footer className="site-footer">
        <div className="footer-main">
          <div className="footer-brand">
            <Link className="wordmark" href="/">
              vrindarajsi<span className="wordmark-dot">.</span>
            </Link>
            <p>Everyday, in your own rhythm.</p>
          </div>
          <div className="footer-links">
            <div>
              <strong>Explore</strong>
              <a href="#shop">Shop all</a>
              <a href="#collections">Collections</a>
              <a href="#story">Our story</a>
            </div>
            <div>
              <strong>Here to help</strong>
              <Link href="/contact">Contact us</Link>
              <Link href="/policies/shipping">Shipping information</Link>
              <Link href="/policies/returns">Returns information</Link>
            </div>
            <div id="footer-policies">
              <strong>Information</strong>
              <Link href="/policies/privacy">Privacy</Link>
              <Link href="/policies/terms">Terms</Link>
              <Link href="/account">Orders & returns</Link>
            </div>
          </div>
        </div>
        <div className="footer-bottom">
          <span>© 2026 vrindarajsi</span>
          <span>
            Customer support and store policies
          </span>
          <a href="#top" aria-label="Back to top">
            <ArrowLeft size={14} /> Back to top
          </a>
        </div>
      </footer>

      {selectedProduct && (
        <div
          className="overlay"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setSelectedProduct(null);
          }}
        >
          <section
            className="product-modal"
            role="dialog"
            aria-modal="true"
            aria-labelledby="detail-title"
          >
            <button
              className="modal-close icon-button"
              type="button"
              aria-label="Close product details"
              onClick={() => setSelectedProduct(null)}
            >
              <X />
            </button>
            <div className="detail-image">
              <Image
                src={productImage(selectedProduct, 1200)}
                alt={`${selectedProduct.name}${selectedColor ? ` in ${selectedColor}` : ""}`}
                fill
                sizes="(max-width: 700px) 100vw, 50vw"
              />
            </div>
            <div className="detail-copy">
              <p className="eyebrow">
                {selectedProduct.category} · Store catalog
              </p>
              <h2 id="detail-title">{selectedProduct.name}</h2>
              {colorOptions.length > 0 && (
                <div className="size-label">
                  <strong>Colour: {selectedColor}</strong>
                </div>
              )}
              {colorOptions.length > 1 && (
                <div className="size-grid" role="group" aria-label="Select a colour">
                  {colorOptions.map((color) => (
                    <button type="button" key={color} className={selectedColor === color ? "size-option selected" : "size-option"} aria-pressed={selectedColor === color} onClick={() => { setSelectedColor(color); setSelectedSize(""); }}>{color}</button>
                  ))}
                </div>
              )}
              <p className="detail-price">
                {formatCurrency(selectedVariant?.sellingPriceMinor ?? Math.round(selectedProduct.price * 100), selectedVariant?.currency ?? selectedProduct.currency)}
              </p>
              {selectedProduct.shortDescription && <p className="detail-disclaimer">{selectedProduct.shortDescription}</p>}
              <div className="size-label">
                <strong>Select size</strong>
              </div>
              <div
                className="size-grid"
                role="group"
                aria-label="Select a size"
              >
                {sizeOptions.map((size) => (
                  <button
                    type="button"
                    key={size}
                    className={
                      selectedSize === size
                        ? "size-option selected"
                        : "size-option"
                    }
                    aria-pressed={selectedSize === size}
                    disabled={!selectableVariants?.some((variant) => variant.size === size && variant.color === selectedColor)}
                    onClick={() => setSelectedSize(size)}
                  >
                    {size}
                  </button>
                ))}
              </div>
              <button
                className="button button-primary detail-add"
                type="button"
                disabled={!selectedVariant}
                onClick={() => addToBag(selectedProduct, selectedSize)}
              >
                <ShoppingBag size={17} /> Add to bag
              </button>
              <p className="detail-feedback" aria-live="polite">{apiError || (selectedSize ? `Size ${selectedSize} selected` : "Choose a size to continue")}</p>
              {selectedProduct.description && <details className="detail-accordion"><summary>Product details</summary><p>{selectedProduct.description}</p></details>}
            </div>
          </section>
        </div>
      )}

      {bagOpen && (
        <div
          className="overlay bag-overlay"
          role="presentation"
          onMouseDown={(event) => {
            if (event.target === event.currentTarget) setBagOpen(false);
          }}
        >
          <aside
            className="bag-drawer"
            role="dialog"
            aria-modal="true"
            aria-labelledby="bag-title"
          >
            <div className="bag-header">
              <div>
                <p className="eyebrow">Your selections</p>
                <h2 id="bag-title">
                  Shopping bag <span>({bagCount})</span>
                </h2>
              </div>
              <button
                className="icon-button"
                type="button"
                aria-label="Close bag"
                onClick={() => setBagOpen(false)}
              >
                <X />
              </button>
            </div>
            {apiCart?.items.length ? (
              <>
                <div className="bag-items">
                  {apiCart.items.map((item) => (
                    <div className="bag-item" key={item.id}>
                      <div className="bag-item-image">{item.imageUrl && <Image src={item.imageUrl} alt={item.imageAlt ?? ""} fill sizes="90px" />}</div>
                      <div className="bag-item-details">
                        <strong>{item.productName}</strong>
                        <span>{[item.color, item.size].filter(Boolean).join(" · ")}</span>
                        <span>{formatCurrency(item.unitPriceMinor, item.currency)}</span>
                        <div className="quantity-control">
                          <button type="button" aria-label={`Decrease ${item.productName} quantity`} onClick={() => void updateApiCartItem(item.id, item.quantity - 1)}><Minus size={13} /></button>
                          <span>{item.quantity}</span>
                          <button type="button" aria-label={`Increase ${item.productName} quantity`} onClick={() => void updateApiCartItem(item.id, item.quantity + 1)}><Plus size={13} /></button>
                        </div>
                      </div>
                      <button className="remove-item" type="button" onClick={() => void updateApiCartItem(item.id, 0)}>Remove</button>
                    </div>
                  ))}
                </div>
                <div className="bag-summary">
                  <div><span>Subtotal</span><strong>{formatCurrency(apiCart.subtotalMinor, apiCart.currency ?? "INR")}</strong></div>
                  <p>Tax and shipping are calculated by checkout settings. Stock is rechecked when you place the order.</p>
                  <Link className="button button-primary" href="/checkout" onClick={() => setBagOpen(false)}>Continue to checkout <ArrowRight size={16} /></Link>
                </div>
              </>
            ) : (
              <div className="bag-empty">
                <ShoppingBag size={32} />
                <h3>Your bag is taking a breather</h3>
                <p>Have a look around and find a piece that feels like you.</p>
                <button
                  className="button button-outline"
                  type="button"
                  onClick={() => setBagOpen(false)}
                >
                  Explore the collection
                </button>
              </div>
            )}
            <a
              className="continue-shopping"
              href="#shop"
              onClick={() => setBagOpen(false)}
            >
              <ArrowLeft size={15} /> Continue shopping
            </a>
          </aside>
        </div>
      )}
    </main>
  );
}
