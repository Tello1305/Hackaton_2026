import logo from '@/assets/brand/boss-logo-blue.png'
import { PRIORITY_LABELS, RISK_LEVEL_LABELS } from '@/features/requirements/types'
import { fileUrl } from '@/lib/files'
import { formatDate, formatDateTime } from '@/lib/format'
import { formatPeriod } from '../format'
import type { ReportDetail } from '../types'
import { SummaryText } from './summary-text'

/**
 * El reporte como documento formal. Solo existe al imprimir o guardar como PDF (en pantalla está oculto):
 * membrete, datos del documento, secciones numeradas, tablas y espacio para las firmas.
 * Su aspecto está en styles/index.css, bajo ".report-doc".
 */
export function ReportDocument({ report }: { report: ReportDetail }) {
  const { stats } = report
  const project = report.project?.name ?? 'BOSS'
  const client = report.project?.client
  const number = `RA-${String(report.id).padStart(4, '0')}`

  // Las secciones se numeran según las que tenga este reporte
  const sections = [
    'Resumen',
    'Cifras del periodo',
    ...(report.progress.length > 0 ? ['Avance por requerimiento'] : []),
    ...(report.closed.length > 0 ? ['Requerimientos cerrados'] : []),
    ...(report.created.length > 0 ? ['Requerimientos nuevos'] : []),
    'Riesgos abiertos',
  ]
  const next = (title: string) => `${sections.indexOf(title) + 1}. ${title}`

  const figures = [
    { label: 'Avances registrados', value: stats.updates },
    { label: 'Requerimientos con avance', value: stats.requirementsWithProgress },
    { label: 'Requerimientos cerrados', value: stats.closed },
    { label: 'Requerimientos nuevos', value: stats.created },
    { label: 'Riesgos abiertos', value: stats.openRisks },
    { label: 'Riesgos mitigados', value: stats.mitigatedRisks },
  ]

  return (
    <article className="report-doc">
      <header className="report-doc-head">
        <img src={logo} alt="BOSS, Back Office Smart System" />
        <p>
          <strong>Waytech Perú</strong>
          <br />
          Reporte de avance {number}
        </p>
      </header>

      <h1>{report.name}</h1>
      <p className="report-doc-lead">
        Reporte de avance del sistema {project}
        {client ? `, elaborado para ${client}` : ''}
      </p>

      <table className="report-doc-meta">
        <tbody>
          <tr>
            <th scope="row">Proyecto</th>
            <td>{project}</td>
            <th scope="row">Cliente</th>
            <td>{client ?? 'No indicado'}</td>
          </tr>
          <tr>
            <th scope="row">Periodo</th>
            <td colSpan={3}>{formatPeriod(report.periodStart, report.periodEnd)}</td>
          </tr>
          <tr>
            <th scope="row">Elaborado por</th>
            <td>{report.createdBy.name}</td>
            <th scope="row">Fecha de emisión</th>
            <td>{formatDateTime(report.createdAt)}</td>
          </tr>
        </tbody>
      </table>

      <section>
        <h2>{next('Resumen')}</h2>
        <SummaryText text={report.summary} />
      </section>

      <section>
        <h2>{next('Cifras del periodo')}</h2>
        <table className="report-doc-figures">
          <tbody>
            <tr>
              {figures.map((figure) => (
                <td key={figure.label}>
                  <strong>{figure.value}</strong>
                  <span>{figure.label}</span>
                </td>
              ))}
            </tr>
          </tbody>
        </table>
      </section>

      {report.progress.length > 0 && (
        <section>
          <h2>{next('Avance por requerimiento')}</h2>
          <table className="report-doc-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Requerimiento</th>
                <th>Prioridad</th>
                <th className="num">Al inicio</th>
                <th className="num">Al cierre</th>
              </tr>
            </thead>
            <tbody>
              {report.progress.map((item) => (
                <tr key={item.requirementId}>
                  <td className="code">{item.code}</td>
                  <td>{item.title}</td>
                  <td>{PRIORITY_LABELS[item.priority]}</td>
                  <td className="num">{item.percentBefore} %</td>
                  <td className="num">
                    <strong>{item.percentAfter} %</strong>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>

          {report.progress.map((item) => (
            <div key={item.requirementId} className="report-doc-detail">
              <h3>
                {item.code} {item.title}
              </h3>
              <table className="report-doc-table fixed">
                <colgroup>
                  <col style={{ width: '21%' }} />
                  <col style={{ width: '19%' }} />
                  <col />
                  <col style={{ width: '12%' }} />
                </colgroup>
                <thead>
                  <tr>
                    <th>Fecha</th>
                    <th>Registrado por</th>
                    <th>Qué se avanzó</th>
                    <th className="num">Quedó en</th>
                  </tr>
                </thead>
                <tbody>
                  {item.updates.map((update) => {
                    const images = update.evidences.filter((evidence) => !evidence.video)
                    const videos = update.evidences.filter((evidence) => evidence.video)
                    return (
                      <tr key={update.id}>
                        <td className="date">{formatDateTime(update.createdAt)}</td>
                        <td>{update.author.name}</td>
                        <td>
                          <p className="pre">{update.description}</p>
                          {images.length > 0 && (
                            <div className="report-doc-evidence">
                              {images.map((evidence) => (
                                <figure key={evidence.id}>
                                  <img src={fileUrl(evidence.url)} alt={`Evidencia: ${evidence.fileName}`} />
                                  <figcaption>{evidence.fileName}</figcaption>
                                </figure>
                              ))}
                            </div>
                          )}
                          {videos.length > 0 && <p className="note">Video adjunto en el sistema: {videos.map((evidence) => evidence.fileName).join(', ')}</p>}
                        </td>
                        <td className="num">{update.percent} %</td>
                      </tr>
                    )
                  })}
                </tbody>
              </table>
            </div>
          ))}
        </section>
      )}

      {report.closed.length > 0 && (
        <section>
          <h2>{next('Requerimientos cerrados')}</h2>
          <table className="report-doc-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Requerimiento</th>
                <th>Fecha de cierre</th>
                <th>Cerrado por</th>
                <th>Nota de cierre</th>
              </tr>
            </thead>
            <tbody>
              {report.closed.map((item) => (
                <tr key={item.requirementId}>
                  <td className="code">{item.code}</td>
                  <td>{item.title}</td>
                  <td className="date">{formatDateTime(item.closedAt)}</td>
                  <td>{item.closedBy?.name ?? ''}</td>
                  <td>{item.closureNote ?? ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}

      {report.created.length > 0 && (
        <section>
          <h2>{next('Requerimientos nuevos')}</h2>
          <table className="report-doc-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Requerimiento</th>
                <th>Prioridad</th>
                <th>Pedido por</th>
                <th>Fecha</th>
              </tr>
            </thead>
            <tbody>
              {report.created.map((item) => (
                <tr key={item.requirementId}>
                  <td className="code">{item.code}</td>
                  <td>{item.title}</td>
                  <td>{PRIORITY_LABELS[item.priority]}</td>
                  <td>{item.createdBy.name}</td>
                  <td className="date">{formatDate(item.createdAt)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}

      <section>
        <h2>{next('Riesgos abiertos')}</h2>
        {report.openRisks.length === 0 ? (
          <p>No quedan riesgos abiertos al cierre del periodo.</p>
        ) : (
          <table className="report-doc-table">
            <thead>
              <tr>
                <th>Código</th>
                <th>Requerimiento</th>
                <th>Nivel</th>
                <th>Riesgo</th>
                <th>Plan de mitigación</th>
              </tr>
            </thead>
            <tbody>
              {report.openRisks.map((risk, index) => (
                <tr key={`${risk.requirementId}-${index}`}>
                  <td className="code">{risk.code}</td>
                  <td>{risk.title}</td>
                  <td>{RISK_LEVEL_LABELS[risk.level]}</td>
                  <td>{risk.description}</td>
                  <td>{risk.mitigation ?? ''}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </section>

      <section className="report-doc-signs">
        <div>
          <span className="line" />
          <strong>{report.createdBy.name}</strong>
          <span>Elaborado por, Waytech Perú</span>
        </div>
        <div>
          <span className="line" />
          <strong>Nombre y firma</strong>
          <span>Conformidad del cliente{client ? `, ${client}` : ''}</span>
        </div>
      </section>

      <p className="report-doc-foot">
        Documento generado por el sistema BOSS (Back Office Smart System) el {formatDateTime(report.createdAt)}. Las cifras y el detalle salen de los
        avances, cierres y riesgos registrados en el sistema{report.aiGenerated ? '; el resumen fue redactado con apoyo de inteligencia artificial a partir de esos datos' : ''}.
      </p>
    </article>
  )
}
