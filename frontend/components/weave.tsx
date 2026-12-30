/** The Skilloom mark: two threads crossing. */
export function Mark({ size = 32 }: { size?: number }) {
  return (
    <svg width={size} height={size} viewBox="0 0 32 32" aria-hidden="true">
      <rect width="32" height="32" rx="8" fill="#0f172a" />
      <g fill="none" strokeWidth="4">
        <path stroke="#60a5fa" d="M11 5v22" />
        <path stroke="#93c5fd" d="M21 5v22" />
        <path stroke="#fbbf24" d="M5 11h22M5 21h22" />
        <path stroke="#60a5fa" d="M11 17v8" />
        <path stroke="#93c5fd" d="M21 7v8" />
      </g>
    </svg>
  );
}

/** A woven cloth: vertical threads go over, then under, the horizontal ones. */
export function Weave({ colors, columns = 12, rows = 10, className }: { colors: string[]; columns?: number; rows?: number; className?: string }) {
  const step = 40;
  const thread = 22;
  return (
    <svg viewBox={`0 0 ${columns * step} ${rows * step}`} preserveAspectRatio="xMidYMid slice" className={className} aria-hidden="true">
      {Array.from({ length: columns }, (_, x) => (
        <rect key={x} x={x * step + 9} width={thread} height={rows * step} fill={colors[x % colors.length]} />
      ))}
      {Array.from({ length: rows }, (_, y) => (
        <rect key={y} y={y * step + 9} width={columns * step} height={thread} fill="#1e3a8a" />
      ))}
      {Array.from({ length: columns * rows }, (_, i) => {
        const x = i % columns;
        const y = Math.floor(i / columns);
        return (x + y) % 2 === 0 ? (
          <rect key={i} x={x * step + 9} y={y * step} width={thread} height={step} fill={colors[x % colors.length]} />
        ) : null;
      })}
    </svg>
  );
}
