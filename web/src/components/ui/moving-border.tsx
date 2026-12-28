"use client";

import React from "react";
import { motion } from "framer-motion";
import { cn } from "@/lib/utils";

/**
 * Animated gradient-border CTA link inspired by Aceternity UI Moving Border.
 */
export function MovingBorderButton({
  children,
  className,
  containerClassName,
  href,
}: {
  children: React.ReactNode;
  className?: string;
  containerClassName?: string;
  href: string;
}) {
  return (
    <a
      href={href}
      className={cn(
        "relative inline-flex h-11 overflow-hidden rounded-lg p-[1px] focus:outline-none focus:ring-2 focus:ring-sky-400 focus:ring-offset-2 focus:ring-offset-zinc-950",
        containerClassName
      )}
    >
      <motion.span
        animate={{ rotate: 360 }}
        transition={{ repeat: Infinity, duration: 4, ease: "linear" }}
        className="absolute inset-[-1000%] bg-[conic-gradient(from_90deg_at_50%_50%,#6EA8FE_0%,#5CE0A0_50%,#6EA8FE_100%)]"
      />
      <span
        className={cn(
          "inline-flex h-full w-full cursor-pointer items-center justify-center gap-2 rounded-[7px] bg-zinc-950 px-5 py-1 text-sm font-medium text-zinc-100 backdrop-blur-3xl transition hover:bg-zinc-900",
          className
        )}
      >
        {children}
      </span>
    </a>
  );
}
