import React from "react";
import { cn } from "@/lib/utils";

export function GridBackground({
  children,
  className,
}: {
  children?: React.ReactNode;
  className?: string;
}) {
  return (
    <div className={cn("relative w-full bg-zinc-950 bg-dot-white/[0.16]", className)}>
      <div className="pointer-events-none absolute inset-0 flex items-center justify-center bg-zinc-950 [mask-image:radial-gradient(ellipse_at_center,transparent_25%,black_80%)]" />
      <div className="relative z-10">{children}</div>
    </div>
  );
}
