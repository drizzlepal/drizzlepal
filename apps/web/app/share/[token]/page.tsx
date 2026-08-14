import { fetchSharedContent } from "@/lib/content-api";
import { SharedContentView } from "./shared-content-view";

interface SharePageProps {
  params: Promise<{ token: string }>;
}

export default async function SharePage({ params }: SharePageProps) {
  const { token } = await params;
  let content = null;
  try {
    content = await fetchSharedContent(token);
  } catch {
    content = null;
  }
  return <SharedContentView content={content} />;
}
