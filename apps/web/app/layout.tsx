import { Geist, Geist_Mono } from "next/font/google";

import "@workspace/ui/globals.css";
import {
  PageLayout,
  PageLayoutBody,
} from "@workspace/ui/components/page-layout";
import { Providers } from "@workspace/ui/components/providers";
import { Toaster } from "@workspace/ui/lib/sonner";
import { AuthProvider } from "@/components/auth-context";

const fontSans = Geist({
  subsets: ["latin"],
  variable: "--font-sans",
});

const fontMono = Geist_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
});

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="zh-CN" suppressHydrationWarning>
      <body
        className={`${fontSans.variable} ${fontMono.variable} font-sans antialiased`}
        style={{ background: "var(--bg)", color: "var(--text)", minHeight: "100vh" }}
      >
        <Providers>
          <PageLayout className="min-h-screen">
            <PageLayoutBody>
              <AuthProvider>{children}</AuthProvider>
            </PageLayoutBody>
          </PageLayout>
          <Toaster />
        </Providers>
      </body>
    </html>
  );
}
