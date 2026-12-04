"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { FormEvent, useState } from "react";
import { ApiError, apiGet, apiPost } from "@/lib/api";

type Workflow = {
  id: string;
  requirementId: string;
  requirementVersionId: string;
  status: string;
  currentStage: string;
  retryCount: number;
  createdAt: string;
  updatedAt: string;
};

type EventItem = {
  id: string;
  eventType: string;
  actor: string;
  details: string;
  createdAt: string;
};

type Requirement = { projectId: string };
type Analysis = { status: string; normalized: { ambiguities: string[] } };

export default function WorkflowsPage() {
  const queryClient = useQueryClient();
  const [requirementId, setRequirementId] = useState("");
  const [workflowId, setWorkflowId] = useState("");
  const [preparationStep, setPreparationStep] = useState("");

  const workflow = useQuery({
    queryKey: ["workflow", workflowId],
    enabled: Boolean(workflowId),
    queryFn: () => apiGet<Workflow>(`/api/workflows/${workflowId}`),
  });
  const events = useQuery({
    queryKey: ["workflow-events", workflowId],
    enabled: Boolean(workflowId),
    queryFn: () => apiGet<EventItem[]>(`/api/workflows/${workflowId}/events`),
  });
  const start = useMutation({
    mutationFn: async () => {
      const id = requirementId.trim();
      try {
        return await apiPost<Workflow>("/api/workflows", { requirementId: id });
      } catch (error) {
        if (!(error instanceof ApiError) || error.status !== 409) throw error;
      }

      setPreparationStep("Checking the requirement and existing task plan...");
      const requirement = await apiGet<Requirement>(`/api/requirements/${id}`);
      let hasPlan = false;
      try {
        await apiGet<unknown[]>(`/api/requirements/${id}/plan`);
        hasPlan = true;
      } catch (error) {
        if (!(error instanceof ApiError) || error.status !== 404) throw error;
      }

      if (!hasPlan) {
        setPreparationStep("Analyzing the requirement...");
        const analysis = await apiPost<Analysis>(`/api/requirements/${id}/analyze`, {});
        if (analysis.status === "AWAITING_CLARIFICATION") {
          throw new Error(
            `The requirement needs clarification before a plan can be created: ${analysis.normalized.ambiguities.join(" ")} Submit a more specific requirement or resolve the clarifications.`
          );
        }
        setPreparationStep("Analyzing the project repository...");
        try {
          await apiPost(`/api/projects/${requirement.projectId}/analyze`, {});
        } catch (error) {
          if (error instanceof ApiError && error.status === 422) {
            throw new Error(`${error.message}. Check that the project's repository location is a readable local directory, not a remote URL.`);
          }
          throw error;
        }
        setPreparationStep("Creating the architecture analysis and task plan...");
        await apiPost(`/api/requirements/${id}/architecture`, {});
        await apiPost(`/api/requirements/${id}/plan`, {});
      }
      setPreparationStep("Starting the workflow...");
      return apiPost<Workflow>("/api/workflows", { requirementId: id });
    },
    onSuccess: (created) => setWorkflowId(created.id),
    onSettled: () => setPreparationStep(""),
  });
  const stop = useMutation({
    mutationFn: () => apiPost<Workflow>(`/api/workflows/${workflowId}/stop`, {}),
    onSuccess: () => invalidateWorkflow(),
  });
  const resume = useMutation({
    mutationFn: () => apiPost<Workflow>(`/api/workflows/${workflowId}/resume`, {}),
    onSuccess: () => invalidateWorkflow(),
  });

  function invalidateWorkflow() {
    queryClient.invalidateQueries({ queryKey: ["workflow", workflowId] });
    queryClient.invalidateQueries({ queryKey: ["workflow-events", workflowId] });
  }

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setWorkflowId("");
    start.mutate();
  }

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Workflows</h1>
        <p className="mt-1 text-sm text-slate-500">
          Start, inspect, stop, and resume persisted workflows. Starting prepares a task plan if one does not exist.
        </p>
      </div>

      <form onSubmit={submit} className="grid gap-3 rounded-lg border border-slate-200 bg-white p-5 md:grid-cols-[1fr_1fr_auto]">
        <label className="text-sm">
          Requirement ID
          <input
            required
            disabled={start.isPending}
            value={requirementId}
            onChange={(event) => setRequirementId(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
          />
        </label>
        <label className="text-sm">
          Workflow ID
          <input
            value={workflowId}
            onChange={(event) => setWorkflowId(event.target.value)}
            className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
          />
        </label>
        <button
          type="submit"
          disabled={start.isPending}
          className="mt-auto rounded-md bg-slate-950 px-4 py-2 text-sm font-medium text-white disabled:opacity-50"
        >
          {start.isPending ? "Preparing..." : "Start workflow"}
        </button>
      </form>

      {start.isPending && preparationStep && (
        <p className="text-sm text-slate-600" role="status">{preparationStep}</p>
      )}
      {(start.isError || stop.isError || resume.isError) && (
        <p className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {(start.error ?? stop.error ?? resume.error)?.message}
        </p>
      )}

      {workflowId && (
        <div className="grid gap-4 lg:grid-cols-2">
          <section className="rounded-lg border border-slate-200 bg-white p-5">
            <div className="flex items-center justify-between">
              <h2 className="font-medium">Workflow status</h2>
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => stop.mutate()}
                  disabled={!workflow.data || workflow.data.status !== "RUNNING"}
                  className="rounded-md border border-slate-300 px-3 py-1.5 text-xs disabled:opacity-40"
                >
                  Safe stop
                </button>
                <button
                  type="button"
                  onClick={() => resume.mutate()}
                  disabled={!workflow.data || workflow.data.status !== "STOPPED"}
                  className="rounded-md bg-slate-950 px-3 py-1.5 text-xs text-white disabled:opacity-40"
                >
                  Resume
                </button>
              </div>
            </div>
            {workflow.isLoading && <p className="mt-3 text-sm text-slate-500">Loading workflow...</p>}
            {workflow.isError && <p className="mt-3 text-sm text-red-700">{workflow.error.message}</p>}
            {workflow.data && (
              <>
                <div className="mt-4 rounded-md border border-slate-200 bg-slate-50 p-3">
                  <p className="text-xs text-slate-500">Workflow ID</p>
                  <code className="mt-1 block break-all text-sm font-medium">{workflow.data.id}</code>
                </div>
                <dl className="mt-4 grid grid-cols-2 gap-3 text-sm">
                  <div><dt className="text-slate-500">Status</dt><dd className="font-medium">{workflow.data.status}</dd></div>
                  <div><dt className="text-slate-500">Stage</dt><dd className="font-medium">{workflow.data.currentStage}</dd></div>
                  <div><dt className="text-slate-500">Retries</dt><dd>{workflow.data.retryCount}</dd></div>
                  <div><dt className="text-slate-500">Updated</dt><dd>{new Date(workflow.data.updatedAt).toLocaleString()}</dd></div>
                </dl>
              </>
            )}
          </section>

          <section className="rounded-lg border border-slate-200 bg-white p-5">
            <h2 className="font-medium">Audit timeline</h2>
            {events.isLoading && <p className="mt-3 text-sm text-slate-500">Loading events...</p>}
            {events.data && (
              <ol className="mt-3 space-y-3">
                {events.data.map((item) => (
                  <li key={item.id} className="border-l-2 border-slate-300 pl-3 text-sm">
                    <p className="font-medium">{item.eventType}</p>
                    <p className="text-slate-600">{item.details}</p>
                    <p className="text-xs text-slate-400">{item.actor} · {new Date(item.createdAt).toLocaleString()}</p>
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
