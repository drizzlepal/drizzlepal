import type { MDXComponents } from "mdx/types";

export function useMDXComponents(components: MDXComponents): MDXComponents {
  return {
    h1: ({ children }) => (
      <h2 className="mb-3 mt-8 text-xl font-bold text-foreground first:mt-0">{children}</h2>
    ),
    h2: ({ children }) => (
      <h3 className="mb-2 mt-6 text-lg font-semibold text-foreground">{children}</h3>
    ),
    h3: ({ children }) => (
      <h4 className="mb-2 mt-4 text-base font-semibold text-foreground">{children}</h4>
    ),
    p: ({ children }) => (
      <p className="my-2 text-sm leading-relaxed text-muted-foreground">{children}</p>
    ),
    a: ({ children, ...props }) => (
      <a className="text-primary underline underline-offset-4 hover:text-primary/80" {...props}>
        {children}
      </a>
    ),
    ul: ({ children }) => <ul className="my-2 list-disc space-y-1 pl-5">{children}</ul>,
    ol: ({ children }) => <ol className="my-2 list-decimal space-y-1 pl-5">{children}</ol>,
    li: ({ children }) => <li className="text-sm leading-relaxed text-muted-foreground">{children}</li>,
    code: ({ children }) => (
      <code className="rounded bg-muted px-1.5 py-0.5 font-mono text-[12px] text-foreground">
        {children}
      </code>
    ),
    pre: ({ children }) => (
      <pre className="my-3 overflow-x-auto rounded-lg border border-border bg-muted/40 p-3 font-mono text-[12.5px] leading-relaxed text-foreground">
        {children}
      </pre>
    ),
    blockquote: ({ children }) => (
      <blockquote className="my-3 border-l-2 border-primary pl-4 text-sm italic text-muted-foreground">
        {children}
      </blockquote>
    ),
    table: ({ children }) => (
      <div className="my-4 overflow-x-auto rounded-lg border border-border">
        <table className="w-full border-collapse text-sm">{children}</table>
      </div>
    ),
    th: ({ children }) => (
      <th className="border-b border-border bg-muted/40 px-3 py-2 text-left text-xs font-semibold text-muted-foreground">
        {children}
      </th>
    ),
    td: ({ children }) => (
      <td className="border-b border-border/60 px-3 py-2 text-[12.5px] text-muted-foreground">
        {children}
      </td>
    ),
    ...components,
  };
}
