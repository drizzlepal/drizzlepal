import { notFound } from "next/navigation";
import { docComponents } from "./docs";
import { getDocBySlug, getDocSlugs } from "@/lib/registry";

export const dynamicParams = false;

export function generateStaticParams() {
  return getDocSlugs().map((slug) => ({ slug }));
}

export default async function DocPage({
  params,
}: {
  params: Promise<{ slug: string }>;
}) {
  const { slug } = await params;
  const doc = getDocBySlug(slug);
  const Content = docComponents[slug];
  if (!doc || !Content) {
    notFound();
  }
  return (
    <article className="mx-auto max-w-6xl p-8 pb-24">
      <h1 className="font-mono text-2xl font-bold text-foreground">{doc.name}</h1>
      <p className="mt-2 text-sm text-muted-foreground">{doc.description}</p>
      <p className="mt-1 font-mono text-[11px] text-muted-foreground/70">来源：{doc.path}</p>
      <div className="mt-6">
        <Content />
      </div>
    </article>
  );
}
