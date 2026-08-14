// Oversight dashboard displaying protocol regulatory metrics and compliance files count.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiRefreshCw, FiAlertCircle, FiTrendingUp, FiFolderMinus, FiPlus, FiDownload, FiEye } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { complianceService } from '../../services/complianceService';
import { RISK_LEVEL_TONE, COMPLIANCE_STATUS_TONE } from '../../constants/compliance';
import StatusBadge from '../../components/ui/StatusBadge';
import Modal from '../../components/ui/Modal';
import Pagination from '../../components/ui/Pagination';
import { protocolService } from '../../services/protocolService';
import { siteService } from '../../services/siteService';

export default function ComplianceDashboard() {
  const { user } = useAuth();
  const [dashboard, setDashboard] = useState(null);
  const [reports, setReports] = useState([]);
  const [loading, setLoading] = useState(true);
  const [reportsLoading, setReportsLoading] = useState(false);
  const [error, setError] = useState('');
  
  // Modal state
  const [generateOpen, setGenerateOpen] = useState(false);
  const [scope, setScope] = useState('GLOBAL');
  const [protocolId, setProtocolId] = useState('');
  const [siteId, setSiteId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [generating, setGenerating] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);

  const [protocols, setProtocols] = useState([]);
  const [sites, setSites] = useState([]);
  const [loadingLists, setLoadingLists] = useState(false);

  // Report Preview state
  const [previewOpen, setPreviewOpen] = useState(false);
  const [previewReport, setPreviewReport] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);

  useEffect(() => {
    if (!generateOpen) return;
    const loadDropdownLists = async () => {
      setLoadingLists(true);
      try {
        if (scope === 'PROTOCOL') {
          const prList = await protocolService.search({});
          setProtocols(prList);
          setProtocolId(prList[0]?.protocolId || '');
        } else if (scope === 'SITE') {
          const sList = await siteService.getAll();
          // Filter unique sites by siteId
          const uniqueSites = [];
          const seen = new Set();
          for (const s of sList) {
            if (!seen.has(s.siteId)) {
              seen.add(s.siteId);
              uniqueSites.push(s);
            }
          }
          setSites(uniqueSites);
          setSiteId(uniqueSites[0]?.siteId || '');
        }
      } catch (err) {
        console.error('Error loading dropdown lists in ComplianceDashboard:', err);
      } finally {
        setLoadingLists(false);
      }
    };
    loadDropdownLists();
  }, [generateOpen, scope]);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      // Fetch compliance dashboard metrics
      const dashData = await complianceService.getDashboard({ scope: 'GLOBAL' });
      setDashboard(dashData);

      // Fetch compliance reports
      setReportsLoading(true);
      const reportsList = await complianceService.searchReports();
      setReports(reportsList);
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to retrieve compliance metrics.'));
    } finally {
      setLoading(false);
      setReportsLoading(false);
    }
  };

  useEffect(() => {
    if (user) {
      loadData();
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [user]);

  const handleGenerateReport = async (e) => {
    e.preventDefault();
    setGenerating(true);
    try {
      const params = {};
      if (scope) params.scope = scope;
      if (protocolId.trim()) params.protocolId = protocolId.trim();
      if (siteId.trim()) params.siteId = siteId.trim();
      if (startDate) params.startDate = new Date(startDate).toISOString();
      if (endDate) params.endDate = new Date(endDate).toISOString();

      const created = await complianceService.createReport(params);
      toast.success(`Compliance Report ${created.reportId} generated successfully.`);
      setGenerateOpen(false);
      
      // Reload lists
      loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to generate compliance report.'));
    } finally {
      setGenerating(false);
    }
  };

  const handleExportCSV = async (reportId) => {
    try {
      const blob = await complianceService.exportReport(reportId);
      const url = window.URL.createObjectURL(new Blob([blob], { type: 'text/csv' }));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `compliance_report_${reportId}.csv`);
      document.body.appendChild(link);
      link.click();
      link.parentNode.removeChild(link);
      toast.success('Report exported to CSV successfully.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to export compliance report.'));
    }
  };

  const handlePreview = async (reportId) => {
    setPreviewOpen(true);
    setPreviewReport(null);
    setPreviewLoading(true);
    try {
      const data = await complianceService.getReportById(reportId);
      setPreviewReport(data);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load report preview.'));
      setPreviewOpen(false);
    } finally {
      setPreviewLoading(false);
    }
  };

  const getScoreColor = (score) => {
    if (score >= 90) return 'var(--lc-success)';
    if (score >= 75) return 'var(--lc-warning)';
    return 'var(--lc-danger)';
  };

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Regulatory & Compliance</h1>
          <p className="text-muted small mb-0">Overview of trial adherence metrics, active protocol compliance audits, and regulatory inspection logs.</p>
        </div>
        <button
          type="button"
          className="btn btn-sm rounded-2 d-flex align-items-center gap-1"
          style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
          onClick={loadData}
        >
          <FiRefreshCw size={14} /> Refresh Metrics
        </button>
      </div>

      {loading ? (
        <div className="d-flex justify-content-center py-5">
          <div className="spinner-border text-primary" role="status">
            <span className="visually-hidden">Loading…</span>
          </div>
        </div>
      ) : error ? (
        <div className="alert alert-danger rounded-2">{error}</div>
      ) : (
        <div className="row g-4">
          {/* Main Adherence Circular Ring Card */}
          <div className="col-md-4">
            <div className="glass-card text-center d-flex flex-column align-items-center justify-content-center py-4" style={{ minHeight: 280 }}>
              <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Compliance Health Score</h3>
              
              {/* Circular gauge */}
              <div className="position-relative d-flex align-items-center justify-content-center mb-3" style={{ width: 140, height: 140 }}>
                <svg width="100%" height="100%" viewBox="0 0 40 40" className="transform-gauge">
                  <circle cx="20" cy="20" r="15.915" fill="transparent" stroke="var(--lc-border)" strokeWidth="3" />
                  <circle
                    cx="20"
                    cy="20"
                    r="15.915"
                    fill="transparent"
                    stroke={getScoreColor(dashboard?.overallComplianceScore || 0)}
                    strokeWidth="3.2"
                    strokeDasharray={`${dashboard?.overallComplianceScore || 0} ${100 - (dashboard?.overallComplianceScore || 0)}`}
                    strokeDashoffset="25"
                    strokeLinecap="round"
                    style={{ transition: 'stroke-dasharray 0.35s' }}
                  />
                </svg>
                <div className="position-absolute text-center">
                  <span className="h2 mb-0 fw-bold">{dashboard?.overallComplianceScore}%</span>
                </div>
              </div>
              <StatusBadge
                status={dashboard?.complianceStatus || 'NO_DATA'}
                tone={COMPLIANCE_STATUS_TONE[dashboard?.complianceStatus] || 'neutral'}
                className="py-1 px-3"
              />
            </div>
          </div>

          {/* Metric Counts Grid */}
          <div className="col-md-8">
            <div className="row g-3">
              <div className="col-sm-6 col-md-4">
                <div className="glass-card p-3 d-flex align-items-center gap-3">
                  <div className="rounded-2 p-2" style={{ backgroundColor: 'rgba(76, 215, 246, 0.08)', color: 'var(--lc-primary)' }}>
                    <FiTrendingUp size={22} />
                  </div>
                  <div>
                    <div className="h3 mb-0 fw-bold">{dashboard?.activeStudiesCount || 0}</div>
                    <div className="text-muted small">Active Studies</div>
                  </div>
                </div>
              </div>

              <div className="col-sm-6 col-md-4">
                <div className="glass-card p-3 d-flex align-items-center gap-3">
                  <div className="rounded-2 p-2" style={{ backgroundColor: 'rgba(239, 68, 68, 0.08)', color: 'var(--lc-danger)' }}>
                    <FiAlertCircle size={22} />
                  </div>
                  <div>
                    <div className="h3 mb-0 fw-bold text-danger">{dashboard?.studiesWithIssuesCount || 0}</div>
                    <div className="text-muted small">Studies with Issues</div>
                  </div>
                </div>
              </div>

              <div className="col-sm-6 col-md-4">
                <div className="glass-card p-3 d-flex align-items-center gap-3">
                  <div className="rounded-2 p-2" style={{ backgroundColor: 'rgba(245, 158, 11, 0.08)', color: 'var(--lc-warning)' }}>
                    <FiFolderMinus size={22} />
                  </div>
                  <div>
                    <div className="h3 mb-0 fw-bold text-warning">{dashboard?.pendingRegulatoryActionsCount || 0}</div>
                    <div className="text-muted small">Pending Filings</div>
                  </div>
                </div>
              </div>

              {/* Sub categories breakdowns — these are the factors that lower the health score */}
              <div className="col-12">
                <div className="glass-surface p-3">
                  <h4 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Compliance Domain Index</h4>
                  <div className="row g-3 text-center">
                    <div className="col-4 col-md-2">
                      <div className="h5 mb-0 fw-bold">{dashboard?.protocolsMissingDocs || 0}</div>
                      <div className="text-muted small" style={{ fontSize: '0.75rem' }}>Missing Docs</div>
                    </div>
                    <div className="col-4 col-md-2 border-start" style={{ borderColor: 'var(--lc-border)' }}>
                      <div className="h5 mb-0 fw-bold text-danger">{dashboard?.overdueVisits || 0}</div>
                      <div className="text-muted small" style={{ fontSize: '0.75rem' }}>Overdue Visits</div>
                    </div>
                    <div className="col-4 col-md-2 border-start" style={{ borderColor: 'var(--lc-border)' }}>
                      <div className="h5 mb-0 fw-bold text-danger">{dashboard?.missedVisits || 0}</div>
                      <div className="text-muted small" style={{ fontSize: '0.75rem' }}>Missed Visits</div>
                    </div>
                    <div className="col-4 col-md-2 border-start" style={{ borderColor: 'var(--lc-border)' }}>
                      <div className="h5 mb-0 fw-bold text-warning">{dashboard?.samplesRejected || 0}</div>
                      <div className="text-muted small" style={{ fontSize: '0.75rem' }}>Rejected Samples</div>
                    </div>
                    <div className="col-4 col-md-2 border-start" style={{ borderColor: 'var(--lc-border)' }}>
                      <div className="h5 mb-0 fw-bold text-danger">{dashboard?.criticalLabResults || 0}</div>
                      <div className="text-muted small" style={{ fontSize: '0.75rem' }}>Critical Labs</div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Compliance Issues Panel */}
          <div className="col-lg-6">
            <div className="glass-card" style={{ minHeight: 350 }}>
              <div className="d-flex align-items-center justify-content-between mb-3">
                <h3 className="h6 text-uppercase text-muted mb-0" style={{ letterSpacing: '0.04em' }}>Identified Compliance Issues</h3>
                <span className="badge bg-danger">{dashboard?.complianceIssues?.length || 0} Active</span>
              </div>
              <div className="d-flex flex-column gap-2 overflow-y-auto" style={{ maxHeight: 260 }}>
                {!dashboard?.complianceIssues || dashboard.complianceIssues.length === 0 ? (
                  <div className="text-center py-5 text-muted small">No active compliance issues detected.</div>
                ) : (
                  dashboard.complianceIssues.map((issue, idx) => (
                    <div
                      key={idx}
                      className="p-3 rounded-2 d-flex align-items-start gap-2 border"
                      style={{
                        backgroundColor: 'rgba(255,255,255,0.01)',
                        borderColor: 'var(--lc-border)'
                      }}
                    >
                      <FiAlertCircle className="text-danger flex-shrink-0 mt-0.5" size={16} />
                      <div className="flex-grow-1">
                        <div className="small fw-semibold">{issue.issue}</div>
                        <StatusBadge
                          status={issue.severity}
                          tone={RISK_LEVEL_TONE[issue.severity]}
                          className="py-0 px-2 mt-1"
                          style={{ fontSize: '0.65rem' }}
                        />
                      </div>
                    </div>
                  ))
                )}
              </div>
            </div>
          </div>

          {/* Regulatory Reports List Panel */}
          <div className="col-lg-6">
            <div className="glass-card" style={{ minHeight: 350 }}>
              <div className="d-flex align-items-center justify-content-between mb-3">
                <h3 className="h6 text-uppercase text-muted mb-0" style={{ letterSpacing: '0.04em' }}>Regulatory Compliance Reports</h3>
                {user?.roleName !== 'ROLE_CLINICAL_TRIAL_MANAGER' && (
                  <button
                    type="button"
                    className="btn btn-xs btn-primary rounded-2 d-flex align-items-center gap-1"
                    onClick={() => setGenerateOpen(true)}
                  >
                    <FiPlus size={12} /> Generate Report
                  </button>
                )}
              </div>

              <div className="table-responsive overflow-y-auto" style={{ maxHeight: 260 }}>
                {reportsLoading ? (
                  <div className="d-flex justify-content-center py-4">
                    <div className="spinner-border spinner-border-sm text-primary" role="status">
                      <span className="visually-hidden">Loading…</span>
                    </div>
                  </div>
                ) : reports.length === 0 ? (
                  <div className="text-center py-5 text-muted small">No reports generated yet.</div>
                ) : (
                  <table className="divider-table mb-0" style={{ fontSize: '0.85rem' }}>
                    <thead>
                      <tr>
                        <th>Report ID</th>
                        <th>Scope</th>
                        <th>Status</th>
                        <th>Generated By</th>
                        <th className="text-end">Export</th>
                      </tr>
                    </thead>
                    <tbody>
                      {reports.slice((currentPage - 1) * 10, currentPage * 10).map((rep) => (
                        <tr key={rep.reportId}>
                          <td className="text-mono small fw-semibold">{rep.reportId}</td>
                          <td className="small">{rep.scope}</td>
                          <td>
                            <StatusBadge
                              status={rep.complianceStatus}
                              tone={COMPLIANCE_STATUS_TONE[rep.complianceStatus] || 'neutral'}
                              className="py-0 px-2"
                            />
                          </td>
                          <td className="small">{rep.generatedBy}</td>
                          <td className="text-end">
                            <div className="d-flex justify-content-end gap-1">
                              <button
                                type="button"
                                className="btn btn-xs btn-outline-primary rounded px-2"
                                onClick={() => handlePreview(rep.reportId)}
                                title="Preview Report"
                              >
                                <FiEye size={12} /> Preview
                              </button>
                              <button
                                type="button"
                                className="btn btn-xs btn-outline-info rounded px-2"
                                onClick={() => handleExportCSV(rep.reportId)}
                                title="Export CSV"
                              >
                                <FiDownload size={12} /> CSV
                              </button>
                            </div>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                )}
              </div>
              <Pagination
                currentPage={currentPage}
                totalPages={Math.ceil(reports.length / 10)}
                onPageChange={setCurrentPage}
              />
            </div>
            </div>
          </div>
      )}

      {/* Compliance Report Preview Modal */}
      <Modal
        open={previewOpen}
        onClose={() => { setPreviewOpen(false); setPreviewReport(null); }}
        title="Compliance Report Preview"
        size="lg"
        footer={
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => { setPreviewOpen(false); setPreviewReport(null); }}>
            Close
          </button>
        }
      >
        {previewLoading ? (
          <div className="d-flex justify-content-center py-4">
            <div className="spinner-border text-primary" role="status"><span className="visually-hidden">Loading…</span></div>
          </div>
        ) : previewReport ? (
          <div>
            {/* Header Info */}
            <div className="row g-3 mb-4">
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Report ID</div>
                <div className="text-mono fw-semibold">{previewReport.reportId}</div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Scope</div>
                <div>{previewReport.scope || '—'}</div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Compliance Status</div>
                <div>
                  {previewReport.complianceStatus ? (
                    <StatusBadge status={previewReport.complianceStatus} tone={COMPLIANCE_STATUS_TONE[previewReport.complianceStatus] || 'neutral'} />
                  ) : '—'}
                </div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Generated By</div>
                <div>{previewReport.generatedBy || '—'}</div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Generated Date</div>
                <div>{previewReport.generatedDate ? new Date(previewReport.generatedDate).toLocaleString() : '—'}</div>
              </div>
              {previewReport.protocolId && (
                <div className="col-md-4">
                  <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Protocol</div>
                  <div className="text-mono">{previewReport.protocolId}</div>
                </div>
              )}
              {previewReport.siteId && (
                <div className="col-md-4">
                  <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Site</div>
                  <div className="text-mono">{previewReport.siteId}{previewReport.siteName ? ` — ${previewReport.siteName}` : ''}</div>
                </div>
              )}
            </div>

            {/* Metrics */}
            {previewReport.metrics && (
              <>
                <div className="small text-uppercase fw-semibold mb-3" style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.06em' }}>Compliance Metrics</div>
                <div className="row g-3">
                  {[
                    { label: 'Compliance Score', value: `${(previewReport.metrics.overallComplianceScore || 0).toFixed(1)}%` },
                    { label: 'Active Studies', value: previewReport.metrics.activeStudiesCount ?? '—' },
                    { label: 'Studies w/ Issues', value: previewReport.metrics.studiesWithIssuesCount ?? '—' },
                    { label: 'Pending Filings', value: previewReport.metrics.pendingRegulatoryActionsCount ?? '—' },
                    { label: 'Missed Visits', value: previewReport.metrics.missedVisits ?? '—' },
                    { label: 'Overdue Visits', value: previewReport.metrics.overdueVisits ?? '—' },
                    { label: 'Rejected Samples', value: previewReport.metrics.samplesRejected ?? '—' },
                    { label: 'Critical Labs', value: previewReport.metrics.criticalLabResults ?? '—' },
                    { label: 'Missing Docs', value: previewReport.metrics.protocolsMissingDocs ?? '—' },
                  ].map(({ label, value }) => (
                    <div key={label} className="col-sm-6 col-md-4 col-lg-3">
                      <div className="glass-surface p-3 text-center h-100">
                        <div className="h5 mb-1 fw-bold">{value}</div>
                        <div className="small" style={{ color: 'var(--lc-text-muted)', fontSize: '0.75rem' }}>{label}</div>
                      </div>
                    </div>
                  ))}
                </div>
              </>
            )}
          </div>
        ) : null}
      </Modal>

      {/* Generate Report Modal */}
      <Modal
        open={generateOpen}
        onClose={() => setGenerateOpen(false)}
        title="Generate Regulatory Compliance Report"
        size="md"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setGenerateOpen(false)}>
              Cancel
            </button>
            <button
              type="submit"
              form="generate-compliance-report-form"
              className="btn btn-primary rounded-2"
              disabled={generating}
            >
              {generating ? 'Generating…' : 'Generate'}
            </button>
          </>
        }
      >
        <form onSubmit={handleGenerateReport} id="generate-compliance-report-form">
          <div className="mb-3">
            <label className="form-label small">Scope</label>
            <select className="form-select" value={scope} onChange={(e) => setScope(e.target.value)}>
              <option value="GLOBAL">GLOBAL (Overall Summary)</option>
              <option value="PROTOCOL">PROTOCOL (Specific Protocol)</option>
              <option value="SITE">SITE (Specific Site)</option>
            </select>
          </div>

          {scope === 'PROTOCOL' && (
            <div className="mb-3">
              <label className="form-label small">Protocol <span className="required-asterisk">*</span></label>
              <select
                className="form-select"
                value={protocolId}
                onChange={(e) => setProtocolId(e.target.value)}
                required
                disabled={loadingLists}
              >
                <option value="" disabled>-- Select Protocol --</option>
                {protocols.map((p) => (
                  <option key={p.protocolId} value={p.protocolId}>
                    {p.title} ({p.protocolId})
                  </option>
                ))}
              </select>
            </div>
          )}

          {scope === 'SITE' && (
            <div className="mb-3">
              <label className="form-label small">Site <span className="required-asterisk">*</span></label>
              <select
                className="form-select"
                value={siteId}
                onChange={(e) => setSiteId(e.target.value)}
                required
                disabled={loadingLists}
              >
                <option value="" disabled>-- Select Site --</option>
                {sites.map((s) => (
                  <option key={s.siteId} value={s.siteId}>
                    {s.name} ({s.siteId})
                  </option>
                ))}
              </select>
            </div>
          )}

          <div className="row g-2 mb-3">
            <div className="col-md-6">
              <label className="form-label small">Start Date (Optional)</label>
              <input
                type="date"
                className="form-control"
                value={startDate}
                onChange={(e) => setStartDate(e.target.value)}
                max={new Date().toISOString().split('T')[0]}
              />
            </div>
            <div className="col-md-6">
              <label className="form-label small">End Date (Optional)</label>
              <input
                type="date"
                className="form-control"
                value={endDate}
                onChange={(e) => setEndDate(e.target.value)}
                min={startDate || undefined}
                max={new Date().toISOString().split('T')[0]}
              />
            </div>
          </div>
        </form>
      </Modal>
    </div>
  );
}

