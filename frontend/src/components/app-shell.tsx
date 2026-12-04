import type { ReactNode } from "react";
import Link from "next/link";

const navItems = [
  { href: "/engineering", label: "Engineering" },
  { href: "/engineering/projects", label: "Projects" },
  { href: "/engineering/requirements", label: "Requirements" },
  { href: "/engineering/workflows", label: "Workflows" },
  { href: "/engineering/approvals", label: "Approvals" },
  { href: "/shortener", label: "URL Shortener" },
];

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-950">
      <aside className="fixed inset-y-0 left-0 w-60 border-r border-slate-200 bg-white">
        <div className="border-b border-slate-200 px-5 py-5">
          <Link href="/engineering" className="text-sm font-bold tracking-tight">
            Engineering Platform
          </Link>
        </div>
        <nav className="space-y-1 px-3 py-4" aria-label="Primary navigation">
          {navItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="block rounded-md px-3 py-2 text-sm text-slate-600 hover:bg-slate-100 hover:text-slate-950"
            >
              {item.label}
            </Link>
          ))}
        </nav>
      </aside>
      <main className="ml-60 min-h-screen">
        <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white px-8">
          <div>
            <p className="text-xs font-medium uppercase tracking-wider text-slate-400">
              Controlled agent workspace
            </p>
          </div>
          <span className="rounded-full border border-emerald-200 bg-emerald-50 px-3 py-1 text-xs font-medium text-emerald-700">
            Backend status pending
          </span>
        </header>
        <div className="p-8">{children}</div>
      </main>
    </div>
  );
}
