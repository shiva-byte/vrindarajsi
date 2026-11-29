"use client";

import { FormEvent, useState } from "react";
import ShopPageFrame from "@/components/ShopPageFrame";
import { t } from "@/lib/i18n";

export default function ContactPage() {
  const supportEmail = process.env.NEXT_PUBLIC_SUPPORT_EMAIL;
  const [emailOpened, setEmailOpened] = useState(false);

  const openSupportEmail = (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (!supportEmail) return;
    const form = new FormData(event.currentTarget);
    const subject = encodeURIComponent(`Store support: ${String(form.get("order") || "general inquiry")}`);
    const body = encodeURIComponent(`${String(form.get("message"))}\n\nFrom: ${String(form.get("name"))} <${String(form.get("email"))}>`);
    window.location.href = `mailto:${supportEmail}?subject=${subject}&body=${body}`;
    setEmailOpened(true);
  };

  return <ShopPageFrame><div className="flow-title"><div><p className="eyebrow">{t("contact.supportUnavailable")}</p><h1>{t("contact.title")}</h1></div></div><div className="support-layout"><section className="support-copy"><h2>{t("contact.title")}</h2><p>{supportEmail ? supportEmail : t("contact.supportUnavailableDetail")}</p>{supportEmail && <div className="support-detail"><strong>{t("contact.emailLabel")}</strong><a href={`mailto:${supportEmail}`}>{supportEmail}</a></div>}</section><form className="support-form" onSubmit={openSupportEmail}><label className="form-field"><span>{t("contact.name")} <i>*</i></span><input name="name" autoComplete="name" required /></label><label className="form-field"><span>{t("contact.emailAddress")} <i>*</i></span><input name="email" type="email" autoComplete="email" required /></label><label className="form-field"><span>{t("contact.orderNumber")} <small>({t("contact.optional")})</small></span><input name="order" /></label><label className="form-field"><span>{t("contact.message")} <i>*</i></span><textarea name="message" rows={5} required /></label>{!supportEmail && <p className="form-privacy-note" role="status">{t("contact.supportUnavailable")}</p>}<button className="button button-primary" type="submit" disabled={!supportEmail}>{t("contact.openEmail")}</button>{emailOpened && <p className="checkout-notice" role="status">{t("contact.emailOpened")}</p>}</form></div></ShopPageFrame>;
}