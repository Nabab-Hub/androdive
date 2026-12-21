import React from "react";
import { cn } from "@/lib/utils";

export const BentoGrid = ({
  className,
  children,
}: {
  className?: string;
  children?: React.ReactNode;
}) => {
  return (
    <div
      className={cn(
        "mx-auto grid max-w-6xl grid-cols-1 gap-4 md:auto-rows-[19rem] md:grid-cols-3",
        className
      )}
    >
      {children}
    </div>
  );
};

export const BentoGridItem = ({
  className,
  title,
  description,
  header,
  icon,
}: {
  className?: string;
  title?: string | React.ReactNode;
  description?: string | React.ReactNode;
  header?: React.ReactNode;
  icon?: React.ReactNode;
}) => {
  return (
    <div
      className={cn(
        "group/bento row-span-1 flex flex-col justify-between space-y-4 rounded-xl border border-zinc-800/90 bg-zinc-950/80 p-5 transition duration-200 hover:border-zinc-700 hover:bg-zinc-900/60",
        className
      )}
    >
      {header}
      <div className="transition duration-200 group-hover/bento:translate-x-1">
        <div className="mb-2 flex items-center gap-2 text-zinc-400">{icon}</div>
        <div className="mb-1.5 font-sans text-base font-semibold tracking-tight text-zinc-100">
          {title}
        </div>
        <div className="font-sans text-xs leading-relaxed text-zinc-400">
          {description}
        </div>
      </div>
    </div>
  );
};
