declare module "*.mdx" {
  import type { ComponentProps } from "react";
  const MDXComponent: (props: ComponentProps<"div">) => React.ReactNode;
  export default MDXComponent;
}
