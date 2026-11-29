import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "vrindarajsi | Everyday, in your own rhythm",
  description:
    "A considered edit of Indian ethnic wear for the days that are yours.",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
