import { redirect } from "next/navigation";
import { getAccessToken } from "@/lib/server/session";
import { DashboardShell } from "./dashboard-shell";

export default async function DashboardLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  const accessToken = await getAccessToken();
  if (!accessToken) {
    redirect("/");
  }
  return <DashboardShell>{children}</DashboardShell>;
}
