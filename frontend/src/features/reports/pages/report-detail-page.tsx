import { format } from "date-fns";
import { ArrowLeft, Copy, Printer, Sparkles, Trash2 } from "lucide-react";
import { useState } from "react";
import { Link, useNavigate, useParams } from "react-router";
import { toast } from "sonner";
import { ErrorState } from "@/components/data/error-state";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Card, CardHeader } from "@/components/ui/card";
import { ConfirmDialog } from "@/components/ui/confirm-dialog";
import { Progress } from "@/components/ui/progress";
import { Skeleton } from "@/components/ui/skeleton";
import { MULTI_PROJECT } from "@/config/app";
import { useAuth } from "@/features/auth/auth-context";
import {
  PriorityBadge,
  RiskLevelBadge,
} from "@/features/requirements/components/badges";
import { ExportButton } from "@/features/requirements/components/export-button";
import { UpdateTimeline } from "@/features/requirements/components/update-timeline";
import { errorMessage } from "@/lib/api-error";
import { formatDate, formatDateTime } from "@/lib/format";
import { ReportDocument } from "../components/report-document";
import { SummaryText } from "../components/summary-text";
import { formatPeriod, movement, reportToText } from "../format";
import { useReport, useReportMutations } from "../hooks";

/** Un reporte de avance: el resumen para el cliente y, debajo, todo lo que pasó en el periodo. */
export function ReportDetailPage() {
  const id = Number(useParams().id);
  const navigate = useNavigate();
  const { hasRole } = useAuth();
  const isTeam = hasRole("ADMIN", "SUPERVISOR");
  const report = useReport(id);
  const { rewriteSummary, remove } = useReportMutations();
  const [deleting, setDeleting] = useState(false);

  const backLink = (
    <Link
      to="/reportes"
      className="mb-4 inline-flex items-center gap-1.5 text-sm text-muted hover:text-ink print:hidden"
    >
      <ArrowLeft className="size-4" aria-hidden />
      Reportes
    </Link>
  );

  if (report.isPending) {
    return (
      <>
        {backLink}
        <div
          className="space-y-4"
          aria-busy="true"
          aria-label="Cargando reporte"
        >
          <Skeleton className="h-10 w-2/3" />
          <Skeleton className="h-40 w-full" />
          <Skeleton className="h-64 w-full" />
        </div>
      </>
    );
  }
  if (report.isError) {
    return (
      <>
        {backLink}
        <Card>
          <ErrorState
            message={errorMessage(report.error)}
            onRetry={() => report.refetch()}
          />
        </Card>
      </>
    );
  }

  const data = report.data;
  const { stats } = data;

  const copyText = async () => {
    try {
      await navigator.clipboard.writeText(reportToText(data));
      toast.success(
        "Reporte copiado: ya puedes pegarlo en un correo o en WhatsApp",
      );
    } catch {
      toast.error(
        'El navegador no permitió copiar. Usa "Imprimir o guardar PDF"',
      );
    }
  };

  const writeWithAi = async () => {
    try {
      await rewriteSummary.mutateAsync(data.id);
      toast.success("Resumen redactado con IA");
    } catch (error) {
      toast.error(errorMessage(error));
    }
  };

  const confirmDelete = async () => {
    try {
      await remove.mutateAsync(data.id);
      toast.success("Reporte eliminado");
      navigate("/reportes");
    } catch (error) {
      toast.error(errorMessage(error));
    }
  };

  // El Excel va por días completos: los días que toca el periodo del reporte
  const excelRange = {
    from: data.periodStart
      ? format(new Date(data.periodStart), "yyyy-MM-dd")
      : undefined,
    to: format(new Date(data.periodEnd), "yyyy-MM-dd"),
    projectId: data.project?.id,
  };

  const figures = [
    { label: stats.updates === 1 ? "Avance" : "Avances", value: stats.updates },
    {
      label: "Requerimientos con avance",
      value: stats.requirementsWithProgress,
    },
    { label: stats.closed === 1 ? "Cerrado" : "Cerrados", value: stats.closed },
    {
      label: stats.openRisks === 1 ? "Riesgo abierto" : "Riesgos abiertos",
      value: stats.openRisks,
    },
  ];

  return (
    <>
      {/* Al imprimir o guardar como PDF sale el documento formal, no esta pantalla */}
      <ReportDocument report={data} />
      <div className="print:hidden">
        {backLink}

        <header className="mb-6 flex flex-wrap items-start justify-between gap-x-6 gap-y-4 lg:pr-72 print:pr-0">
          <div className="min-w-0">
            {MULTI_PROJECT && data.project && (
              <p className="text-sm text-muted">
                {data.project.name}
                {data.project.client && ` · Cliente: ${data.project.client}`}
              </p>
            )}
            <h1 className="font-display text-3xl leading-tight font-semibold tracking-tight">
              {data.name}
            </h1>
            <p className="mt-2">
              {formatPeriod(data.periodStart, data.periodEnd)}
            </p>
            <p className="mt-1 text-sm text-muted">
              Generado por {data.createdBy.name} el{" "}
              {formatDateTime(data.createdAt)}
            </p>
          </div>
          <div className="flex flex-wrap gap-2 print:hidden">
            <Button variant="secondary" onClick={copyText}>
              <Copy />
              Copiar texto
            </Button>
            <Button variant="secondary" onClick={() => window.print()}>
              <Printer />
              Imprimir o guardar PDF
            </Button>
            <ExportButton filters={excelRange} />
            {isTeam && (
              <Button variant="ghost" onClick={() => setDeleting(true)}>
                <Trash2 />
                Eliminar
              </Button>
            )}
          </div>
        </header>

        <div className="space-y-5">
          <Card>
            <CardHeader
              title="Resumen"
              actions={
                data.aiGenerated ? (
                  <Badge tone="brand">
                    <Sparkles aria-hidden />
                    Redactado con IA
                  </Badge>
                ) : (
                  <>
                    <Badge tone="neutral">Resumen automático</Badge>
                    {isTeam && (
                      <Button
                        variant="secondary"
                        size="sm"
                        loading={rewriteSummary.isPending}
                        onClick={writeWithAi}
                        className="print:hidden"
                      >
                        {!rewriteSummary.isPending && <Sparkles />}
                        Redactar con IA
                      </Button>
                    )}
                  </>
                )
              }
            />
            <SummaryText text={data.summary} />

            <dl className="mt-6 grid grid-cols-2 gap-x-6 gap-y-4 border-t border-line pt-5 sm:grid-cols-4">
              {figures.map((figure) => (
                <div key={figure.label}>
                  <dd className="tabular font-display text-3xl leading-none font-semibold">
                    {figure.value}
                  </dd>
                  <dt className="mt-1.5 text-sm text-muted">{figure.label}</dt>
                </div>
              ))}
            </dl>
          </Card>

          {data.progress.length > 0 && (
            <Card>
              <CardHeader title="Avance por requerimiento" />
              <div className="divide-y divide-line">
                {data.progress.map((item) => (
                  <section
                    key={item.requirementId}
                    className="py-6 first:pt-0 last:pb-0"
                  >
                    <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
                      <Link
                        to={`/requerimientos/${item.requirementId}`}
                        className="font-display text-lg leading-tight font-semibold hover:text-brand-strong hover:underline"
                      >
                        <span className="tabular font-sans text-sm font-normal text-muted">
                          {item.code}
                        </span>{" "}
                        {item.title}
                      </Link>
                      <PriorityBadge priority={item.priority} />
                    </div>
                    <div className="mt-3 flex items-center gap-4">
                      <Progress
                        value={item.percentAfter}
                        label={`Avance de ${item.code}`}
                        className="max-w-sm flex-1"
                      />
                      <p className="tabular text-sm">
                        <span className="font-semibold">
                          {item.percentAfter}%
                        </span>
                        <span className="text-muted">
                          {" "}
                          · {movement(item.percentBefore, item.percentAfter)}
                        </span>
                      </p>
                    </div>
                    <div className="mt-5">
                      <UpdateTimeline updates={[...item.updates].reverse()} />
                    </div>
                  </section>
                ))}
              </div>
            </Card>
          )}

          <div className="grid items-start gap-5 lg:grid-cols-2">
            {data.closed.length > 0 && (
              <Card>
                <CardHeader title="Cerrados en este periodo" />
                <ul className="divide-y divide-line">
                  {data.closed.map((item) => (
                    <li
                      key={item.requirementId}
                      className="py-3 first:pt-0 last:pb-0"
                    >
                      <Link
                        to={`/requerimientos/${item.requirementId}`}
                        className="font-medium hover:text-brand-strong hover:underline"
                      >
                        <span className="tabular text-sm font-normal text-muted">
                          {item.code}
                        </span>{" "}
                        {item.title}
                      </Link>
                      <p className="mt-1 text-sm text-muted">
                        Cerrado con {item.progress}% de avance
                        {item.closedBy ? ` por ${item.closedBy.name}` : ""} el{" "}
                        {formatDateTime(item.closedAt)}
                      </p>
                      {item.closureNote && (
                        <p className="mt-1 whitespace-pre-line">
                          {item.closureNote}
                        </p>
                      )}
                    </li>
                  ))}
                </ul>
              </Card>
            )}

            {data.openRisks.length > 0 && (
              <Card>
                <CardHeader
                  title="Riesgos abiertos"
                  description="Los que seguían sin resolver al terminar el periodo."
                />
                <ul className="divide-y divide-line">
                  {data.openRisks.map((risk, index) => (
                    <li key={index} className="py-3 first:pt-0 last:pb-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <RiskLevelBadge level={risk.level} />
                        <Link
                          to={`/requerimientos/${risk.requirementId}`}
                          className="text-sm hover:text-brand-strong hover:underline"
                        >
                          <span className="tabular text-muted">
                            {risk.code}
                          </span>{" "}
                          {risk.title}
                        </Link>
                      </div>
                      <p className="mt-2 whitespace-pre-line">
                        {risk.description}
                      </p>
                      {risk.mitigation && (
                        <p className="mt-1 text-sm whitespace-pre-line text-muted">
                          <span className="font-medium text-ink">Plan:</span>{" "}
                          {risk.mitigation}
                        </p>
                      )}
                    </li>
                  ))}
                </ul>
              </Card>
            )}

            {data.created.length > 0 && (
              <Card>
                <CardHeader title="Requerimientos nuevos" />
                <ul className="divide-y divide-line">
                  {data.created.map((item) => (
                    <li
                      key={item.requirementId}
                      className="flex flex-wrap items-center justify-between gap-x-4 gap-y-1 py-3 first:pt-0 last:pb-0"
                    >
                      <div className="min-w-0">
                        <Link
                          to={`/requerimientos/${item.requirementId}`}
                          className="font-medium hover:text-brand-strong hover:underline"
                        >
                          <span className="tabular text-sm font-normal text-muted">
                            {item.code}
                          </span>{" "}
                          {item.title}
                        </Link>
                        <p className="text-sm text-muted">
                          Pedido por {item.createdBy.name} el{" "}
                          {formatDate(item.createdAt)}
                        </p>
                      </div>
                      <PriorityBadge priority={item.priority} />
                    </li>
                  ))}
                </ul>
              </Card>
            )}
          </div>
        </div>
      </div>

      <ConfirmDialog
        open={deleting}
        onOpenChange={setDeleting}
        title="Eliminar reporte"
        description={`Se borrará "${data.name}". Los avances y los requerimientos no se tocan. Si era el último reporte, el siguiente volverá a cubrir este periodo.`}
        confirmLabel="Eliminar"
        destructive
        loading={remove.isPending}
        onConfirm={confirmDelete}
      />
    </>
  );
}
