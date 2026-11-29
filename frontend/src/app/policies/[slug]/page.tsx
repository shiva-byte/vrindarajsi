import Link from "next/link";
import { ArrowRight, FileText } from "lucide-react";
import ShopPageFrame from "@/components/ShopPageFrame";

const policyTitles: Record<string, string> = {
  shipping: "Shipping information",
  returns: "Returns information",
  privacy: "Privacy information",
  terms: "Terms & conditions",
};

export function generateStaticParams() {
  return Object.keys(policyTitles).map((slug) => ({ slug }));
}

export default async function PolicyPage({ params }: { params: Promise<{ slug: string }> }) {
  const { slug } = await params;
  const title = policyTitles[slug] ?? "Store information";
  return <ShopPageFrame><div className="flow-title"><div><p className="eyebrow">vrindarajsi information</p><h1>{title}</h1><p>Approved store information will appear here.</p></div></div><article className="policy-document"><span className="flow-icon"><FileText size={18} /></span><h2>Content pending business approval</h2><p>This page intentionally does not invent a shipping promise, return window, privacy term, or legal condition. The published policy must be reviewed and supplied by the business before launch.</p><ul><li>Shipping: serviceability, delivery estimates, and charges.</li><li>Returns: eligible items, return window, condition, pickup, and refund timing.</li><li>Privacy: data collected, purpose, retention, rights, and contact.</li><li>Terms: pricing, taxes, cancellations, disputes, and applicable law.</li></ul><Link className="text-link" href="/contact">Contact the store team <ArrowRight size={14} /></Link></article></ShopPageFrame>;
}