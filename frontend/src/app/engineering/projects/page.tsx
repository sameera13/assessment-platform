"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FormEvent, useState } from "react";
import { apiGet, apiPost } from "@/lib/api";

type Project = {
  id: string;
  name: string;
  repositoryLocation: string;
  defaultBranch: string;
  createdAt: string;
};

type ProjectPage = {
  items: Project[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
};

export default function ProjectsPage() {
  const queryClient = useQueryClient();
  const [name, setName] = useState("");
  const [repositoryLocation, setRepositoryLocation] = useState("");
  const [defaultBranch, setDefaultBranch] = useState("main");
  const projects = useQuery({
    queryKey: ["projects"],
    queryFn: () => apiGet<ProjectPage>("/api/projects?page=0&size=20"),
  });
  const createProject = useMutation({
    mutationFn: () =>
      apiPost<Project>("/api/projects", {
        name,
        repositoryLocation,
        defaultBranch,
      }),
    onSuccess: () => {
      setName("");
      setRepositoryLocation("");
      setDefaultBranch("main");
      queryClient.invalidateQueries({ queryKey: ["projects"] });
    },
  });

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    createProject.mutate();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Projects</h1>
        <p className="mt-1 text-sm text-slate-500">
          Register repositories and view branch settings.
        </p>
      </div>

      <form onSubmit={submit} className="grid gap-3 rounded-lg border border-slate-200 bg-white p-5 md:grid-cols-4">
        <label className="text-sm">
          Name
          <input
            required
            value={name}
            onChange={(event) => setName(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
            placeholder="URL Shortener"
          />
        </label>
        <label className="text-sm">
          Repository location
          <input
            required
            value={repositoryLocation}
            onChange={(event) => setRepositoryLocation(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
            placeholder="D:\\work\\repo or git URL"
          />
        </label>
        <label className="text-sm">
          Default branch
          <input
            required
            value={defaultBranch}
            onChange={(event) => setDefaultBranch(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
          />
        </label>
        <button
          type="submit"
          disabled={createProject.isPending}
          className="mt-auto rounded-md bg-slate-950 px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
        >
          {createProject.isPending ? "Registering..." : "Register project"}
        </button>
      </form>

      {createProject.isError && (
        <p className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {createProject.error.message}
        </p>
      )}

      <section className="overflow-hidden rounded-lg border border-slate-200 bg-white">
        {projects.isLoading && <p className="p-5 text-sm text-slate-500">Loading projects...</p>}
        {projects.isError && (
          <p className="p-5 text-sm text-red-700">{projects.error.message}</p>
        )}
        {projects.data && (
          <table className="w-full text-left text-sm">
            <thead className="border-b border-slate-200 bg-slate-50 text-slate-500">
              <tr>
                <th className="px-5 py-3 font-medium">Name</th>
                <th className="px-5 py-3 font-medium">Repository</th>
                <th className="px-5 py-3 font-medium">Branch</th>
              </tr>
            </thead>
            <tbody>
              {projects.data.items.map((project) => (
                <tr key={project.id} className="border-b border-slate-100 last:border-0">
                  <td className="px-5 py-3 font-medium">{project.name}</td>
                  <td className="max-w-lg px-5 py-3 text-slate-600">{project.repositoryLocation}</td>
                  <td className="px-5 py-3 text-slate-600">{project.defaultBranch}</td>
                </tr>
              ))}
              {projects.data.items.length === 0 && (
                <tr>
                  <td colSpan={3} className="px-5 py-8 text-center text-slate-500">
                    No projects registered.
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        )}
      </section>
    </div>
  );
}
