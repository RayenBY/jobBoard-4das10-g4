export default function Loading() {
  return (
    <div role="status" aria-label="Chargement" className="animate-pulse">
      <div className="h-9 w-64 rounded-control bg-line" />
      <div className="mt-3 h-5 w-96 max-w-full rounded-control bg-line" />
      <div className="mt-8 grid gap-5 md:grid-cols-2">
        {[1, 2, 3, 4].map((n) => <div key={n} className="h-44 rounded-card bg-line" />)}
      </div>
    </div>
  );
}
