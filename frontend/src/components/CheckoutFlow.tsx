"use client";

import Image from "next/image";
import Link from "next/link";
import Script from "next/script";
import { useEffect, useMemo, useState } from "react";
import { useForm } from "react-hook-form";
import { z } from "zod";
import { zodResolver } from "@hookform/resolvers/zod";
import { ArrowLeft, ArrowRight, Check, LockKeyhole, MapPin, PackageCheck, ShoppingBag, WalletCards } from "lucide-react";
import ShopPageFrame from "@/components/ShopPageFrame";
import { apiRequest, getApiCart, restoreApiSession, type ApiCart, type ApiCheckoutAddress, type ApiCheckoutQuote, type ApiPlaceOrder } from "@/lib/api-client";

const addressSchema = z.object({
  fullName: z.string().trim().min(2, "Enter your name").max(160),
  email: z.email("Enter a valid email address").max(320),
  phone: z.string().trim().regex(/^\+?[1-9][0-9]{6,14}$/, "Enter a valid international phone number"),
  addressLine: z.string().trim().min(5, "Enter your street address").max(300),
  city: z.string().trim().min(2, "Enter your city").max(120),
  region: z.string().trim().min(2, "Enter your state or region").max(120),
  postalCode: z.string().trim().min(3).max(16),
  countryCode: z.string().trim().regex(/^[A-Z]{2}$/, "Use a two-letter country code"),
});

type AddressForm = z.infer<typeof addressSchema>;
const steps = ["Address", "Delivery", "Payment", "Confirmation"];

function formatMinor(amount: number, currency: string) {
  return new Intl.NumberFormat("en-IN", { style: "currency", currency }).format(amount / 100);
}

export default function CheckoutFlow() {
  const [cart, setCart] = useState<ApiCart | null>(null);
  const [step, setStep] = useState(0);
  const [address, setAddress] = useState<ApiCheckoutAddress | null>(null);
  const [quote, setQuote] = useState<ApiCheckoutQuote | null>(null);
  const [order, setOrder] = useState<ApiPlaceOrder | null>(null);
  const [idempotencyKey, setIdempotencyKey] = useState<string | null>(null);
  const [apiError, setApiError] = useState("");
  const [paymentNotice, setPaymentNotice] = useState("");
  const [loading, setLoading] = useState(true);
  const [submitting, setSubmitting] = useState(false);
  const [razorpayReady, setRazorpayReady] = useState(false);
  const { register, handleSubmit, formState: { errors } } = useForm<AddressForm>({ resolver: zodResolver(addressSchema), mode: "onTouched", defaultValues: { countryCode: "IN" } });

  useEffect(() => {
    let active = true;
    void restoreApiSession().then(() => getApiCart()).then((loadedCart) => {
      if (active) setCart(loadedCart);
    }).catch((error: Error) => {
      if (active) setApiError(error.message);
    }).finally(() => {
      if (active) setLoading(false);
    });
    return () => { active = false; };
  }, []);

  const items = useMemo(() => cart?.items ?? [], [cart]);

  const submitAddress = handleSubmit(async (formValues) => {
    if (!cart?.id) return;
    setApiError("");
    const shippingAddress: ApiCheckoutAddress = formValues;
    setAddress(shippingAddress);
    try {
      const currentQuote = await apiRequest<ApiCheckoutQuote>("/checkout/quotes", {
        method: "POST",
        body: JSON.stringify({ cartId: cart.id, address: shippingAddress }),
      });
      setQuote(currentQuote);
      setStep(1);
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to quote this order.");
    }
  });

  const beginPayment = async () => {
    if (!cart || !address || !quote) return;
    if (!window.Razorpay) {
      setApiError("Secure payment is not available. Check the payment provider setup and try again.");
      return;
    }
    setSubmitting(true);
    setApiError("");
    try {
      const key = idempotencyKey ?? crypto.randomUUID();
      setIdempotencyKey(key);
      const createdOrder = order ?? await apiRequest<ApiPlaceOrder>("/checkout/orders", {
        method: "POST",
        headers: { "Idempotency-Key": key },
        body: JSON.stringify({ cartId: cart.id, address }),
      });
      setOrder(createdOrder);
      const payment = new window.Razorpay({
        key: createdOrder.publicKeyId,
        amount: createdOrder.amountMinor,
        currency: createdOrder.currency,
        name: "vrindarajsi",
        description: `Order ${createdOrder.orderNumber}`,
        order_id: createdOrder.providerOrderId,
        prefill: { name: address.fullName, email: address.email, contact: address.phone },
        handler: () => {
          setPaymentNotice("Payment response received. The order will update after the signed provider webhook is verified.");
          setStep(3);
        },
        modal: { ondismiss: () => setPaymentNotice("Payment window closed. Your order remains unpaid until the provider confirms payment.") },
        theme: { color: "#934a35" },
      });
      payment.open();
    } catch (error) {
      setApiError(error instanceof Error ? error.message : "Unable to start secure payment.");
    } finally {
      setSubmitting(false);
    }
  };

  if (loading) return <ShopPageFrame><div className="flow-loading" role="status">Loading your server cart…</div></ShopPageFrame>;

  return (
    <ShopPageFrame>
      <Script src="https://checkout.razorpay.com/v1/checkout.js" strategy="afterInteractive" onLoad={() => setRazorpayReady(true)} onError={() => setApiError("Secure payment could not be loaded.")} />
      <div className="flow-title"><div><p className="eyebrow">A few final details</p><h1>Checkout</h1><p>Secure checkout · prices and stock are verified by the store API</p></div><Link className="text-link" href="/#shop"><ArrowLeft size={15} /> Back to shopping</Link></div>
      {!cart?.items.length ? <section className="flow-empty"><ShoppingBag size={30} /><h2>Your bag is empty</h2><p>Add an available product variant before checkout.</p><Link className="button button-primary" href="/#shop">Explore the collection <ArrowRight size={15} /></Link></section> : <>
        <div className="checkout-steps" aria-label="Checkout progress">{steps.map((label, index) => <div key={label} className={`checkout-step ${step === index ? "current" : step > index ? "complete" : ""}`} aria-current={step === index ? "step" : undefined}><span>{step > index ? <Check size={14} /> : index + 1}</span><strong>{label}</strong></div>)}</div>
        <div className="checkout-layout">
          <section className="checkout-main-panel">
            {step === 0 && <form className="checkout-form" onSubmit={submitAddress} noValidate><div className="flow-panel-heading"><span className="flow-icon"><MapPin size={17} /></span><div><h2>Delivery address</h2><p>Used to request a shipping quote and create your order.</p></div></div><div className="form-grid"><Field label="Full name" error={errors.fullName?.message}><input autoComplete="name" {...register("fullName")} /></Field><Field label="Email" error={errors.email?.message}><input type="email" autoComplete="email" {...register("email")} /></Field><Field label="Mobile number" error={errors.phone?.message}><input type="tel" autoComplete="tel" placeholder="+919876543210" {...register("phone")} /></Field><Field label="Country code" error={errors.countryCode?.message}><input maxLength={2} autoComplete="country" {...register("countryCode")} /></Field><Field label="Street address" error={errors.addressLine?.message} wide><input autoComplete="street-address" {...register("addressLine")} /></Field><Field label="City" error={errors.city?.message}><input autoComplete="address-level2" {...register("city")} /></Field><Field label="State / region" error={errors.region?.message}><input autoComplete="address-level1" {...register("region")} /></Field><Field label="Postal code" error={errors.postalCode?.message}><input autoComplete="postal-code" {...register("postalCode")} /></Field></div><div className="preview-warning"><LockKeyhole size={15} /><span>Your address is sent to the store API to calculate checkout. No card details are collected by this page.</span></div>{apiError && <p className="field-error" role="alert">{apiError}</p>}<button className="button button-primary flow-next" type="submit">Get delivery quote <ArrowRight size={15} /></button></form>}
            {step === 1 && <div className="checkout-form"><div className="flow-panel-heading"><span className="flow-icon"><PackageCheck size={17} /></span><div><h2>Delivery quote</h2><p>Charges are from the currently configured store settings.</p></div></div><div className="delivery-choice selected"><PackageCheck size={17} /><span><strong>Configured delivery</strong><small>Serviceability must be confirmed by the shipping provider.</small></span><span className="choice-note">{formatMinor(quote?.shippingMinor ?? 0, quote?.currency ?? "INR")}</span></div><div className="preview-warning"><PackageCheck size={15} /><span>{quote?.message}</span></div>{apiError && <p className="field-error" role="alert">{apiError}</p>}<div className="flow-actions"><button className="button button-outline" type="button" onClick={() => setStep(0)}><ArrowLeft size={14} /> Back to address</button><button className="button button-primary" type="button" onClick={() => setStep(2)}>Continue to payment <ArrowRight size={15} /></button></div></div>}
            {step === 2 && <div className="checkout-form"><div className="flow-panel-heading"><span className="flow-icon"><WalletCards size={17} /></span><div><h2>Secure payment</h2><p>Payment is confirmed only by the signed provider webhook.</p></div></div><div className="payment-unavailable"><WalletCards size={25} /><div><strong>Razorpay secure checkout</strong><p>Payment details are entered directly in Razorpay Checkout. This application does not receive card numbers, CVV, UPI PINs, or bank credentials.</p></div></div>{apiError && <p className="field-error" role="alert">{apiError}</p>}{paymentNotice && <p className="checkout-notice" role="status">{paymentNotice}</p>}<div className="flow-actions"><button className="button button-outline" type="button" onClick={() => setStep(1)}><ArrowLeft size={14} /> Back to delivery</button><button className="button button-primary" type="button" disabled={!razorpayReady || submitting || !quote} onClick={() => void beginPayment()}>{submitting ? "Starting payment…" : `Pay ${formatMinor(quote?.totalMinor ?? 0, quote?.currency ?? "INR")}`} <ArrowRight size={15} /></button></div></div>}
            {step === 3 && <div className="checkout-form"><div className="flow-panel-heading"><span className="flow-icon"><Check size={17} /></span><div><h2>Payment verification pending</h2><p>Your order is not marked paid until the provider webhook is verified.</p></div></div><div className="review-detail"><strong>{order?.orderNumber ?? "Order pending"}</strong><span>{order?.paymentStatus ?? "PENDING"}</span></div><div className="preview-warning"><LockKeyhole size={15} /><span>{paymentNotice || "The order status will update after Razorpay confirms payment to the backend."}</span></div><Link className="button button-outline" href="/account">View account & orders <ArrowRight size={14} /></Link></div>}
          </section>
          <aside className="checkout-summary"><div className="summary-title"><h2>Your bag</h2><span>{cart.itemCount} items</span></div><div className="summary-lines">{items.map((item) => <div className="summary-item" key={item.id}><div className="summary-item-image">{item.imageUrl && <Image src={item.imageUrl} alt={item.imageAlt ?? ""} fill sizes="56px" />}</div><div><strong>{item.productName}</strong><small>{[item.color, item.size].filter(Boolean).join(" · ")} · Qty {item.quantity}</small></div><span>{formatMinor(item.unitPriceMinor * item.quantity, item.currency)}</span></div>)}</div><div className="summary-totals"><div><span>Subtotal</span><strong>{formatMinor(quote?.subtotalMinor ?? cart.subtotalMinor, quote?.currency ?? cart.currency ?? "INR")}</strong></div><div><span>Shipping</span><span>{quote ? formatMinor(quote.shippingMinor, quote.currency) : "Quote required"}</span></div><div><span>Tax</span><span>{quote ? formatMinor(quote.taxMinor, quote.currency) : "Quote required"}</span></div><div className="summary-grand-total"><strong>Order total</strong><span>{quote ? formatMinor(quote.totalMinor, quote.currency) : "Unconfirmed"}</span></div></div><p className="summary-disclaimer">The backend recalculates all monetary values and stock before creating the payment order.</p></aside>
        </div>
      </>}
    </ShopPageFrame>
  );
}

function Field({ label, error, wide, children }: { label: string; error?: string; wide?: boolean; children: React.ReactNode }) {
  return <label className={`form-field ${wide ? "wide" : ""}`}><span>{label} <i>*</i></span>{children}{error && <small className="field-error" role="alert">{error}</small>}</label>;
}