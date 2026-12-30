"use client";

import { useRouter } from "next/navigation";
import { useEffect } from "react";

/** Reads the page again regularly, while something is being computed. */
export function AutoRefresh({ every = 1500 }: { every?: number }) {
  const router = useRouter();
  useEffect(() => {
    const timer = setInterval(() => router.refresh(), every);
    return () => clearInterval(timer);
  }, [router, every]);
  return null;
}
