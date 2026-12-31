import { ResumesShell } from "./components/resumes-shell";

export default function ResumesLayout({ children }: { children: React.ReactNode }) {
  return <ResumesShell>{children}</ResumesShell>;
}
