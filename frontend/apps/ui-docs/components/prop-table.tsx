export interface PropItem {
  name: string;
  type: string;
  default?: string;
  description: string;
}

export interface PropTableProps {
  props: PropItem[];
}

export function PropTable({ props }: PropTableProps) {
  return (
    <div className="my-4 overflow-x-auto rounded-lg border border-border">
      <table className="w-full border-collapse text-sm">
        <thead>
          <tr className="border-b border-border bg-muted/40 text-left">
            <th className="px-3 py-2 text-xs font-semibold text-muted-foreground">属性</th>
            <th className="px-3 py-2 text-xs font-semibold text-muted-foreground">类型</th>
            <th className="px-3 py-2 text-xs font-semibold text-muted-foreground">默认值</th>
            <th className="px-3 py-2 text-xs font-semibold text-muted-foreground">说明</th>
          </tr>
        </thead>
        <tbody>
          {props.map((prop) => (
            <tr key={prop.name} className="border-b border-border/60 last:border-0">
              <td className="px-3 py-2 font-mono text-[12.5px] text-foreground">{prop.name}</td>
              <td className="px-3 py-2 font-mono text-[12.5px] text-blue-600 dark:text-blue-400">
                {prop.type}
              </td>
              <td className="px-3 py-2 font-mono text-[12.5px] text-muted-foreground">
                {prop.default ?? "-"}
              </td>
              <td className="px-3 py-2 text-[12.5px] text-muted-foreground">{prop.description}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
