import type { Metadata } from "next";

import "@workspace/ui/globals.css";
import { Providers } from "@workspace/ui/components/providers";
import { Toaster } from "@workspace/ui/lib/sonner";

export const metadata: Metadata = {
  title: "仿生生态浴缸 · Bionic Aquarium",
  description: "一个基于 WebGL 的仿生 3D 生态浴缸，鱼群、水草、气泡与光束实时演算。",
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="zh-CN" suppressHydrationWarning>
      <body className="font-sans antialiased">
        <Providers>
          {children}
          <Toaster />
        </Providers>
      </body>
    </html>
  );
}