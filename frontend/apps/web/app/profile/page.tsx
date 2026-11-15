import { ProfilePageClient } from "./profile-page-client";

export const dynamic = "force-dynamic";

export const metadata = { title: "个人中心" };

export default function ProfilePage() {
  return <ProfilePageClient />;
}
