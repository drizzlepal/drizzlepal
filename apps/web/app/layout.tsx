import { Geist, Geist_Mono } from "next/font/google";
import Script from "next/script";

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
      <head>
        {process.env.NODE_ENV === "development" ? (
          <Script id="dev-perf-measure-patch" strategy="beforeInteractive">
            {`(function () {
              if (typeof window === "undefined") return;
              var originalMeasure = window.performance.measure.bind(window.performance);
              window.performance.measure = function (name, startMark, endMark) {
                try {
                  return originalMeasure(name, startMark, endMark);
                } catch (e) {
                  if (e && typeof e === "object" && "message" in e && /end cannot be negative/.test(String(e.message))) {
                    return 0;
                  }
                  throw e;
                }
              };
            })();`}
          </Script>
        ) : null}
      </head>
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
