"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FormEvent, useState } from "react";
import { apiGet, apiPost } from "@/lib/api";

type ProjectPage = {
  items: Array<{ id: string; name: string }>;
};

type Requirement = {
  id: string;
  projectId: string;
  originalText: string;
  status: string;
  createdAt: string;
};

type Analysis = {
  status: string;
  category: string;
  title: string;
  summary: string;
  normalized: {
    ambiguities: string[];
    acceptanceCriteria: string[];
  };
};

type VersionPage = {
  items: Array<{ id: string; versionNumber: number; inputText: string; createdAt: string }>;
  totalElements: number;
};

export default function RequirementsPage() {
  const queryClient = useQueryClient();
  const [projectId, setProjectId] = useState("");
  const [originalText, setOriginalText] = useState("");
  const [requirementId, setRequirementId] = useState("");
  const projects = useQuery({
    queryKey: ["projects"],
    queryFn: () => apiGet<ProjectPage>("/api/projects?page=0&size=100"),
  });
  const submit = useMutation({
    mutationFn: () =>
      apiPost<Requirement>("/api/requirements", { projectId, originalText }),
    onSuccess: (requirement) => {
      setRequirementId(requirement.id);
      setOriginalText("");
      queryClient.invalidateQueries({ queryKey: ["requirement", requirement.id] });
    },
  });
  const analysis = useQuery({
    queryKey: ["requirement-analysis", requirementId],
    enabled: Boolean(requirementId),
    queryFn: () => apiPost<Analysis>(`/api/requirements/${requirementId}/analyze`, {}),
  });
  const versions = useQuery({
    queryKey: ["requirement-versions", requirementId],
    enabled: Boolean(requirementId),
    queryFn: () =>
      apiGet<VersionPage>(`/api/requirements/${requirementId}/versions?page=0&size=20`),
  });

  function submitRequirement(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    submit.mutate();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Requirements</h1>
        <p className="mt-1 text-sm text-slate-500">
          Submit, analyze, and inspect requirement versions.
        </p>
      </div>

      <form onSubmit={submitRequirement} className="rounded-lg border border-slate-200 bg-white p-5">
        <div className="grid gap-4 md:grid-cols-[220px_1fr]">
          <label className="text-sm">
            Project
            <select
              required
              value={projectId}
              onChange={(event) => setProjectId(event.target.value)}
              className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
            >
              <option value="">Select project</option>
              {projects.data?.items.map((project) => (
                <option key={project.id} value={project.id}>{project.name}</option>
              ))}
            </select>
          </label>
          <label className="text-sm">
            Natural-language requirement
            <textarea
              required
              rows={4}
              value={originalText}
              onChange={(event) => setOriginalText(event.target.value)}
              className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
              placeholder="Build or change the URL Shortener..."
            />
          </label>
        </div>
        <button
          type="submit"
          disabled={submit.isPending}
          className="mt-4 rounded-md bg-slate-950 px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
        >
          {submit.isPending ? "Submitting..." : "Submit requirement"}
        </button>
      </form>

      {submit.isError && (
        <p className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {submit.error.message}
        </p>
      )}

      {requirementId && (
        <div className="grid gap-4 lg:grid-cols-2">
          <section className="rounded-lg border border-emerald-200 bg-emerald-50 p-5 lg:col-span-2">
            <h2 className="font-medium text-emerald-900">Submitted requirement</h2>
            <p className="mt-2 text-sm text-emerald-800">
              Requirement ID:
            </p>
            <code className="mt-1 block break-all rounded-md border border-emerald-200 bg-white px-3 py-2 text-sm">
              {requirementId}
            </code>
          </section>
          <section className="rounded-lg border border-slate-200 bg-white p-5">
            <h2 className="font-medium">Analysis</h2>
            {analysis.isLoading && <p className="mt-3 text-sm text-slate-500">Analyzing requirement...</p>}
            {analysis.isError && <p className="mt-3 text-sm text-red-700">{analysis.error.message}</p>}
            {analysis.data && (
              <div className="mt-3 space-y-2 text-sm">
                <p><strong>Status:</strong> {analysis.data.status}</p>
                <p><strong>Category:</strong> {analysis.data.category}</p>
                <p><strong>Title:</strong> {analysis.data.title}</p>
                <p className="text-slate-600">{analysis.data.summary}</p>
                {analysis.data.normalized.ambiguities.length > 0 && (
                  <ul className="list-disc pl-5 text-amber-700">
                    {analysis.data.normalized.ambiguities.map((item) => <li key={item}>{item}</li>)}
                  </ul>
                )}
              </div>
            )}
          </section>
          <section className="rounded-lg border border-slate-200 bg-white p-5">
            <h2 className="font-medium">Version history</h2>
            {versions.isLoading && <p className="mt-3 text-sm text-slate-500">Loading versions...</p>}
            {versions.data && (
              <ol className="mt-3 space-y-3 text-sm">
                {versions.data.items.map((version) => (
                  <li key={version.id} className="border-l-2 border-slate-300 pl-3">
                    <strong>Version {version.versionNumber}</strong>
                    <p className="mt-1 text-slate-600">{version.inputText}</p>
                  </li>
                ))}
              </ol>
            )}
          </section>
        </div>
      )}
    </div>
  );
}
