import Link from "next/link";
import { ArrowRight, ShoppingBag, UserRound } from "lucide-react";
import type { ReactNode } from "react";
import { t } from "@/lib/i18n";

export default function ShopPageFrame({ children }: { children: ReactNode }) {
  return (
    <div className="shop-page-shell">
      <div className="preview-note"><span>{t("frame.storeInformation")}</span><Link href="/admin">{t("frame.adminPortal")} <ArrowRight size={13} /></Link></div>
      <header className="shop-subnav">
        <Link className="wordmark" href="/">vrindarajsi<span className="wordmark-dot">.</span></Link>
        <nav aria-label="Store navigation"><Link href="/#shop">{t("frame.shop")}</Link><Link href="/#collections">{t("frame.collections")}</Link><Link href="/contact">{t("frame.contact")}</Link></nav>
        <div><Link className="icon-button" href="/account" aria-label="Account and orders"><UserRound /></Link><Link className="icon-button" href="/checkout" aria-label="Shopping bag"><ShoppingBag /></Link></div>
      </header>
      <main className="flow-main">{children}</main>
      <footer className="flow-footer"><Link className="wordmark" href="/">vrindarajsi<span className="wordmark-dot">.</span></Link><span>{t("frame.storeInformation")}</span><Link href="/">{t("frame.continueShopping")} <ArrowRight size={14} /></Link></footer>
    </div>
  );
}