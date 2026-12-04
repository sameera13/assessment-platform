"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FormEvent, useState } from "react";
import { apiDelete, apiGet, apiPatch, apiPost, API_BASE_URL } from "@/lib/api";

type ShortUrl = {
  id: string;
  originalUrl: string;
  shortCode: string;
  expiresAt: string | null;
  active: boolean;
  createdAt: string;
  updatedAt: string;
};

type ShortUrlPage = {
  content: ShortUrl[];
  totalElements: number;
};

type Analytics = {
  id: string;
  shortCode: string;
  totalClicks: number;
  recentClicks: Array<{
    id: string;
    clickedAt: string;
    referrer: string | null;
    deviceType: string | null;
    browser: string | null;
    operatingSystem: string | null;
  }>;
};

export default function ShortenerPage() {
  const queryClient = useQueryClient();
  const [originalUrl, setOriginalUrl] = useState("");
  const [customAlias, setCustomAlias] = useState("");
  const [expiresAt, setExpiresAt] = useState("");
  const [selectedId, setSelectedId] = useState("");

  const urls = useQuery({
    queryKey: ["short-urls"],
    queryFn: () => apiGet<ShortUrlPage>("/api/urls?page=0&size=20"),
  });
  const analytics = useQuery({
    queryKey: ["url-analytics", selectedId],
    enabled: Boolean(selectedId),
    queryFn: () => apiGet<Analytics>(`/api/urls/${selectedId}/analytics`),
  });

  const createUrl = useMutation({
    mutationFn: () =>
      apiPost<ShortUrl>("/api/urls", {
        originalUrl,
        customAlias: customAlias || null,
        expiresAt: expiresAt ? new Date(expiresAt).toISOString() : null,
      }),
    onSuccess: (created) => {
      setOriginalUrl("");
      setCustomAlias("");
      setExpiresAt("");
      setSelectedId(created.id);
      queryClient.invalidateQueries({ queryKey: ["short-urls"] });
    },
  });
  const deactivate = useMutation({
    mutationFn: (id: string) => apiDelete(`/api/urls/${id}`),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ["short-urls"] });
      if (selectedId) queryClient.invalidateQueries({ queryKey: ["url-analytics", selectedId] });
    },
  });
  const reactivate = useMutation({
    mutationFn: (id: string) => apiPatch<ShortUrl>(`/api/urls/${id}`, { active: true }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["short-urls"] }),
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    createUrl.mutate();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">URL Shortener</h1>
        <p className="mt-1 text-sm text-slate-500">
          Create, manage, and inspect real shortened URLs.
        </p>
      </div>

      <form onSubmit={submit} className="grid gap-3 rounded-lg border border-slate-200 bg-white p-5 md:grid-cols-4">
        <label className="text-sm md:col-span-2">
          Original URL
          <input
            required
            type="url"
            value={originalUrl}
            onChange={(event) => setOriginalUrl(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
            placeholder="https://example.com/article"
          />
        </label>
        <label className="text-sm">
          Custom alias
          <input
            value={customAlias}
            onChange={(event) => setCustomAlias(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
            placeholder="optional"
          />
        </label>
        <label className="text-sm">
          Expiration
          <input
            type="datetime-local"
            value={expiresAt}
            onChange={(event) => setExpiresAt(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
          />
        </label>
        <button
          type="submit"
          disabled={createUrl.isPending}
          className="rounded-md bg-slate-950 px-4 py-2 text-sm font-medium text-white disabled:opacity-50 md:col-start-4"
        >
          {createUrl.isPending ? "Creating..." : "Create link"}
        </button>
      </form>

      {(createUrl.isError || deactivate.isError || reactivate.isError) && (
        <p className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {(createUrl.error ?? deactivate.error ?? reactivate.error)?.message}
        </p>
      )}

      <div className="grid gap-4 lg:grid-cols-[1fr_320px]">
        <section className="overflow-hidden rounded-lg border border-slate-200 bg-white">
          {urls.isLoading && <p className="p-5 text-sm text-slate-500">Loading links...</p>}
          {urls.isError && <p className="p-5 text-sm text-red-700">{urls.error.message}</p>}
          {urls.data && (
            <div className="divide-y divide-slate-100">
              {urls.data.content.map((url) => (
                <div key={url.id} className="grid gap-3 px-5 py-4 md:grid-cols-[1fr_auto]">
                  <button
                    type="button"
                    onClick={() => setSelectedId(url.id)}
                    className="text-left"
                  >
                    <p className="font-medium text-slate-900">{url.shortCode}</p>
                    <p className="mt-1 max-w-xl truncate text-sm text-slate-500">{url.originalUrl}</p>
                    <p className="mt-1 text-xs text-slate-400">
                      {url.active ? "Active" : "Inactive"} ·{" "}
                      {url.expiresAt ? `Expires ${new Date(url.expiresAt).toLocaleString()}` : "No expiration"}
                    </p>
                  </button>
                  <div className="flex items-start gap-2">
                    <a
                      href={`${API_BASE_URL}/${url.shortCode}`}
                      target="_blank"
                      rel="noreferrer"
                      className="rounded-md border border-slate-300 px-3 py-1.5 text-xs"
                    >
                      Open
                    </a>
                    {url.active ? (
                      <button
                        type="button"
                        onClick={() => deactivate.mutate(url.id)}
                        className="rounded-md border border-red-300 px-3 py-1.5 text-xs text-red-700"
                      >
                        Deactivate
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => reactivate.mutate(url.id)}
                        className="rounded-md border border-emerald-300 px-3 py-1.5 text-xs text-emerald-700"
                      >
                        Reactivate
                      </button>
                    )}
                  </div>
                </div>
              ))}
              {urls.data.content.length === 0 && (
                <p className="p-8 text-center text-sm text-slate-500">No shortened URLs.</p>
              )}
            </div>
          )}
        </section>

        <aside className="rounded-lg border border-slate-200 bg-white p-5">
          <h2 className="font-medium">Analytics</h2>
          {!selectedId && <p className="mt-3 text-sm text-slate-500">Select a link to view its analytics.</p>}
          {analytics.isLoading && <p className="mt-3 text-sm text-slate-500">Loading analytics...</p>}
          {analytics.isError && <p className="mt-3 text-sm text-red-700">{analytics.error.message}</p>}
          {analytics.data && (
            <div className="mt-4 space-y-4">
              <div>
                <p className="text-xs text-slate-500">Total clicks</p>
                <p className="text-3xl font-semibold">{analytics.data.totalClicks}</p>
              </div>
              <div>
                <p className="text-xs text-slate-500">Recent activity</p>
                {analytics.data.recentClicks.length === 0 ? (
                  <p className="mt-2 text-sm text-slate-500">No recorded clicks.</p>
                ) : (
                  <ul className="mt-2 space-y-2">
                    {analytics.data.recentClicks.slice(0, 10).map((click) => (
                      <li key={click.id} className="text-xs text-slate-600">
                        {new Date(click.clickedAt).toLocaleString()}
                        {click.deviceType ? ` · ${click.deviceType}` : ""}
                        {click.browser ? ` · ${click.browser}` : ""}
                      </li>
                    ))}
                  </ul>
                )}
              </div>
            </div>
          )}
        </aside>
      </div>
    </div>
  );
}
