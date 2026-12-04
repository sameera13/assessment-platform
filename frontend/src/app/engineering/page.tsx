import Link from "next/link";

const cards = [
  { title: "Projects", detail: "Register and inspect repositories", href: "/engineering/projects" },
  { title: "Requirements", detail: "Submit and analyze engineering work", href: "/engineering/requirements" },
  { title: "Workflows", detail: "Monitor orchestration and task execution", href: "/engineering/workflows" },
  { title: "Approvals", detail: "Review high-impact actions", href: "/engineering/approvals" },
];

export default function EngineeringOverview() {
  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Engineering overview</h1>
        <p className="mt-1 text-sm text-slate-500">
          Controlled software engineering execution workspace
        </p>
      </div>
      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        {cards.map((card) => (
          <Link
            key={card.title}
            href={card.href}
            className="rounded-lg border border-slate-200 bg-white p-5 shadow-sm transition hover:border-slate-300"
          >
            <h2 className="font-medium">{card.title}</h2>
            <p className="mt-2 text-sm text-slate-500">{card.detail}</p>
          </Link>
        ))}
      </div>
      <section className="rounded-lg border border-slate-200 bg-white p-5">
        <h2 className="font-medium">System status</h2>
        <p className="mt-2 text-sm text-slate-500">
          Live backend metrics will appear here after API connectivity is configured.
        </p>
      </section>
    </div>
  );
}
