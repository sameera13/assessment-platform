"use client";

import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { useState } from "react";
import { apiGet, apiPost } from "@/lib/api";

type Approval = {
  id: string;
  workflowId: string;
  action: string;
  status: string;
  requester: string;
  evidenceRefs: string;
  requestedAt: string;
};

export default function ApprovalsPage() {
  const queryClient = useQueryClient();
  const [comments, setComments] = useState<Record<string, string>>({});
  const [approver, setApprover] = useState("");
  const pending = useQuery({
    queryKey: ["pending-approvals"],
    queryFn: () => apiGet<Approval[]>("/api/approvals"),
  });
  const approve = useMutation({
    mutationFn: (id: string) =>
      apiPost<Approval>(`/api/approvals/${id}/approve`, {
        approver,
        comments: comments[id] ?? "",
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["pending-approvals"] }),
  });
  const reject = useMutation({
    mutationFn: (id: string) =>
      apiPost<Approval>(`/api/approvals/${id}/reject`, {
        approver,
        comments: comments[id] ?? "",
      }),
    onSuccess: () => queryClient.invalidateQueries({ queryKey: ["pending-approvals"] }),
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-semibold">Approvals</h1>
        <p className="mt-1 text-sm text-slate-500">
          Review evidence and make explicit human decisions.
        </p>
      </div>

      <label className="block max-w-md text-sm">
        Approver identity
        <input
          required
          value={approver}
          onChange={(event) => setApprover(event.target.value)}
          placeholder="name or email"
          className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
        />
      </label>

      {pending.isLoading && <p className="text-sm text-slate-500">Loading approvals...</p>}
      {pending.isError && <p className="text-sm text-red-700">{pending.error.message}</p>}
      {pending.data && (
        <div className="space-y-4">
          {pending.data.map((approval) => (
            <section key={approval.id} className="rounded-lg border border-slate-200 bg-white p-5">
              <div className="flex flex-col justify-between gap-4 md:flex-row">
                <div>
                  <h2 className="font-medium">{approval.action}</h2>
                  <p className="mt-1 text-xs text-slate-500">
                    Workflow {approval.workflowId} · Requested {new Date(approval.requestedAt).toLocaleString()}
                  </p>
                  {approval.evidenceRefs && (
                    <p className="mt-3 text-sm text-slate-600">Evidence: {approval.evidenceRefs}</p>
                  )}
                </div>
                <span className="h-fit rounded-full bg-amber-50 px-3 py-1 text-xs font-medium text-amber-700">
                  {approval.status}
                </span>
              </div>
              <label className="mt-4 block text-sm">
                Decision comments
                <textarea
                  rows={3}
                  value={comments[approval.id] ?? ""}
                  onChange={(event) =>
                    setComments((current) => ({ ...current, [approval.id]: event.target.value }))
                  }
                  className="mt-1 block w-full rounded-md border border-slate-300 px-3 py-2"
                />
              </label>
              <div className="mt-3 flex gap-2">
                <button
                  type="button"
                  disabled={!approver || approve.isPending}
                  onClick={() => approve.mutate(approval.id)}
                  className="rounded-md bg-emerald-700 px-4 py-2 text-sm font-medium text-white disabled:opacity-40"
                >
                  Approve
                </button>
                <button
                  type="button"
                  disabled={!approver || reject.isPending}
                  onClick={() => reject.mutate(approval.id)}
                  className="rounded-md border border-red-300 px-4 py-2 text-sm font-medium text-red-700 disabled:opacity-40"
                >
                  Reject
                </button>
              </div>
            </section>
          ))}
          {pending.data.length === 0 && (
            <section className="rounded-lg border border-slate-200 bg-white p-8 text-center text-sm text-slate-500">
              No pending approvals.
            </section>
          )}
        </div>
      )}
      {(approve.isError || reject.isError) && (
        <p className="rounded-md border border-red-200 bg-red-50 px-4 py-3 text-sm text-red-700">
          {(approve.error ?? reject.error)?.message}
        </p>
      )}
    </div>
  );
}
