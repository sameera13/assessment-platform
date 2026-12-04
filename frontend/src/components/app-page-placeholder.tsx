export function AppPagePlaceholder({
  title,
  description,
}: {
  title: string;
  description: string;
}) {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">{title}</h1>
        <p className="mt-1 text-sm text-slate-500">{description}</p>
      </div>
      <section className="min-h-72 rounded-lg border border-dashed border-slate-300 bg-white p-6">
        <p className="text-sm text-slate-500">
          Live module UI not yet implemented. Backend endpoints are available for integration.
        </p>
      </section>
    </div>
  );
}
