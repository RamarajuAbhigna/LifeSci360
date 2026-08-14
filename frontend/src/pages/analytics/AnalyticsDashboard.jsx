// Page view component for AnalyticsDashboard.
import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import { FiRefreshCw, FiPlus, FiDownload, FiEye } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { extractErrorMessage } from '../../utils/errors';
import { analyticsService } from '../../services/analyticsService';
import { protocolService } from '../../services/protocolService';
import LineChart from '../../components/ui/LineChart';
import BarChart from '../../components/ui/BarChart';
import Modal from '../../components/ui/Modal';
import Pagination from '../../components/ui/Pagination';

export default function AnalyticsDashboard() {
  const { user } = useAuth();
  const [studyProgress, setStudyProgress] = useState(null);
  const [kpiSummary, setKpiSummary] = useState(null);
  const [trendData, setTrendData] = useState(null);
  const [reports, setReports] = useState([]);

  const [loading, setLoading] = useState(true);
  const [reportsLoading, setReportsLoading] = useState(false);
  const [error, setError] = useState('');

  // Active trend chart selection tab
  const [activeTrendTab, setActiveTrendTab] = useState('enrollment'); // 'enrollment', 'sample', 'visit', 'compliance'

  // Modal state
  const [generateOpen, setGenerateOpen] = useState(false);
  const [currentPage, setCurrentPage] = useState(1);
  const [scope, setScope] = useState('GLOBAL');
  const [protocolId, setProtocolId] = useState('');
  const [globalProtocolId, setGlobalProtocolId] = useState('');
  const [globalSiteId, setGlobalSiteId] = useState('');
  const [sites, setSites] = useState([]);
  const [siteId, setSiteId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [generating, setGenerating] = useState(false);
  const [protocols, setProtocols] = useState([]);

  // Report Preview state
  const [previewOpen, setPreviewOpen] = useState(false);
  const [previewReport, setPreviewReport] = useState(null);
  const [previewLoading, setPreviewLoading] = useState(false);

  const loadData = async () => {
    setLoading(true);
    setError('');
    try {
      // Load dashboards and trends. Errors are NOT swallowed here â if any call
      // fails we surface it in the error banner instead of silently showing zeros.
      const [prog, kpis, trends] = await Promise.all([
        analyticsService.getDashboard(),
        analyticsService.getKPISummary({ protocolId: globalProtocolId || undefined, siteId: globalSiteId || undefined }),
        analyticsService.getTrendData()
      ]);

      setStudyProgress(prog);
      setKpiSummary(kpis);
      setTrendData(trends);

      // Load KPI reports
      setReportsLoading(true);
      const reportsList = await analyticsService.searchReports();
      setReports(reportsList);
      setCurrentPage(1);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to fetch analytics metrics.'));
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

  // Load protocol list on mount
  useEffect(() => {
    protocolService.search({})
      .then((data) => setProtocols(data || []))
      .catch(() => setProtocols([]));

    import('../../services/siteService').then(({ siteService }) => {
      siteService.getAll()
        .then((data) => setSites(data || []))
        .catch(() => setSites([]));
    });
  }, []);

  // Reset modal state when it opens
  useEffect(() => {
    if (generateOpen) {
      setProtocolId('');
      setSiteId('');
    }
  }, [generateOpen]);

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

      const created = await analyticsService.createReport(params);
      toast.success(`KPI Report ${created.reportId} generated successfully.`);
      setGenerateOpen(false);

      // Reload lists
      loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to generate KPI report.'));
    } finally {
      setGenerating(false);
    }
  };

  const handleExportCSV = async (reportId) => {
    try {
      const blob = await analyticsService.exportReport(reportId);
      const url = window.URL.createObjectURL(new Blob([blob], { type: 'text/csv' }));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', `kpi_report_${reportId}.csv`);
      document.body.appendChild(link);
      link.click();
      link.parentNode.removeChild(link);
      toast.success('Report exported to CSV successfully.');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to export KPI report.'));
    }
  };

  const handlePreview = async (reportId) => {
    setPreviewOpen(true);
    setPreviewReport(null);
    setPreviewLoading(true);
    try {
      const data = await analyticsService.getReportById(reportId);
      setPreviewReport(data);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load report preview.'));
      setPreviewOpen(false);
    } finally {
      setPreviewLoading(false);
    }
  };

  const getActiveTrendDataset = () => {
    if (!trendData) return [];
    switch (activeTrendTab) {
      case 'sample':
        return trendData.sampleTrends || [];
      case 'visit':
        return trendData.visitTrends || [];
      case 'compliance':
        return trendData.complianceTrends || [];
      default:
        return trendData.enrollmentTrends || [];
    }
  };

  const getActiveTrendYKey = () => {
    switch (activeTrendTab) {
      case 'sample':
        return 'samples';
      case 'visit':
        return 'visits';
      case 'compliance':
        return 'compliance';
      default:
        return 'enrollments';
    }
  };

  return (
    <div className="container py-5">
      <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-4">
        <div>
          <h1 className="h3 mb-1">Trial Analytics & Reporting</h1>
          <p className="text-muted small mb-0">Overview of trial milestones, patient enrollment tracking, operational throughput, and performance KPIs.</p>
        </div>
        <div className="d-flex gap-2"><select className="form-select form-select-sm" style={{ width: "200px" }} value={globalSiteId} onChange={(e) => { setGlobalSiteId(e.target.value); setTimeout(loadData, 0); }}><option value="">All Sites</option>{sites.map(s => <option key={s.siteId} value={s.siteId}>{s.name} ({s.siteId})</option>)}</select><select className="form-select form-select-sm" style={{ width: "200px" }} value={globalProtocolId} onChange={(e) => { setGlobalProtocolId(e.target.value); setTimeout(loadData, 0); }}><option value="">All Protocols</option>{protocols.map(p => <option key={p.protocolId} value={p.protocolId}>{p.title} ({p.protocolId})</option>)}</select><button type="button" className="btn btn-sm rounded-2 d-flex align-items-center gap-1" style={{ border: "1px solid var(--lc-border)", color: "var(--lc-text)" }} onClick={loadData}><FiRefreshCw size={14} /> Refresh Analytics</button></div>
      </div>

      {loading ? (
        <div className="d-flex justify-content-center py-5">
          <div className="spinner-border text-primary" role="status">
            <span className="visually-hidden">Loadingâ¦</span>
          </div>
        </div>
      ) : error ? (
        <div className="alert alert-danger rounded-2">{error}</div>
      ) : (
        <div className="d-flex flex-column gap-4">

          {/* Key Summary Cards */}
          <div className="row g-3">
            <div className="col-sm-6 col-md-3">
              <div className="glass-card p-3">
                <div className="text-muted small text-uppercase">Active Studies</div>
                <div className="h2 mb-1 fw-bold">{studyProgress?.activeStudies || 0}</div>
                <div className="small text-muted">Completed: {studyProgress?.completedStudies || 0}</div>
              </div>
            </div>

            <div className="col-sm-6 col-md-3">
              <div className="glass-card p-3">
                <div className="text-muted small text-uppercase">Enrollment Rate</div>
                <div className="h2 mb-1 fw-bold">{(kpiSummary?.enrollmentRate || 0).toFixed(1)}%</div>
                <div className="small text-muted">Target Enrolled: {kpiSummary?.patientsEnrolled || 0} / {kpiSummary?.enrollmentTarget || 0}</div>
              </div>
            </div>

            <div className="col-sm-6 col-md-3">
              <div className="glass-card p-3">
                <div className="text-muted small text-uppercase">Visit Completion</div>
                <div className="h2 mb-1 fw-bold">{(kpiSummary?.visitCompletionRate || 0).toFixed(1)}%</div>
                <div className="small text-muted">Missed Visits: {kpiSummary?.visitsMissed || 0}</div>
              </div>
            </div>

            <div className="col-sm-6 col-md-3">
              <div className="glass-card p-3">
                <div className="text-muted small text-uppercase">Avg Turnaround Time</div>
                <div className="h2 mb-1 fw-bold">{(kpiSummary?.labResultTurnaroundTime || 0).toFixed(1)}h</div>
                <div className="small text-muted">Critical Results: {kpiSummary?.criticalResultsCount || 0}</div>
              </div>
            </div>
          </div>

          {/* Charts Row */}
          <div className="row g-4">

            {/* SVG Line Chart for Trends */}
            <div className="col-lg-7">
              <div className="glass-card" style={{ minHeight: 330 }}>
                <div className="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3">
                  <h3 className="h6 text-uppercase text-muted mb-0" style={{ letterSpacing: '0.04em' }}>Performance Trends</h3>
                  <div className="d-flex gap-1">
                    <button
                      type="button"
                      className={`btn btn-xs rounded px-2 ${activeTrendTab === 'enrollment' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setActiveTrendTab('enrollment')}
                    >
                      Patients
                    </button>
                    <button
                      type="button"
                      className={`btn btn-xs rounded px-2 ${activeTrendTab === 'sample' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setActiveTrendTab('sample')}
                    >
                      Samples
                    </button>
                    <button
                      type="button"
                      className={`btn btn-xs rounded px-2 ${activeTrendTab === 'visit' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setActiveTrendTab('visit')}
                    >
                      Visits
                    </button>
                    <button
                      type="button"
                      className={`btn btn-xs rounded px-2 ${activeTrendTab === 'compliance' ? 'btn-primary' : 'btn-outline-secondary'}`}
                      onClick={() => setActiveTrendTab('compliance')}
                    >
                      Compliance
                    </button>
                  </div>
                </div>

                <div className="py-2">
                  <LineChart
                    data={getActiveTrendDataset()}
                    xKey="month"
                    yKey={getActiveTrendYKey()}
                    height={210}
                  />
                </div>
              </div>
            </div>

            {/* SVG Bar Chart for Site Performance */}
            <div className="col-lg-5">
              <div className="glass-card" style={{ minHeight: 330 }}>
                <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Enrollment By Research Site</h3>
                <div className="py-2">
                  <BarChart
                    data={studyProgress?.sitePerformance || {}}
                    height={210}
                    color="var(--lc-primary)"
                  />
                </div>
              </div>
            </div>

          </div>

          {/* Operational Breakdown: Samples / Lab Results / Visits */}
          <div className="row g-4">
            <div className="col-md-4">
              <div className="glass-card h-100">
                <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Samples</h3>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Total</span><span className="fw-semibold">{kpiSummary?.totalSamples || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Processing</span><span className="fw-semibold">{kpiSummary?.samplesProcessing || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Analyzed</span><span className="fw-semibold">{kpiSummary?.samplesAnalyzed || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Stored</span><span className="fw-semibold">{kpiSummary?.samplesStored || 0}</span></div>
                <div className="d-flex justify-content-between"><span className="text-muted small">Rejected</span><span className="fw-semibold text-danger">{kpiSummary?.samplesRejected || 0}</span></div>
              </div>
            </div>

            <div className="col-md-4">
              <div className="glass-card h-100">
                <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Lab Results</h3>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Total</span><span className="fw-semibold">{kpiSummary?.totalLabResults || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Normal</span><span className="fw-semibold text-success">{kpiSummary?.labResultsNormal || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Abnormal</span><span className="fw-semibold text-warning">{kpiSummary?.labResultsAbnormal || 0}</span></div>
                <div className="d-flex justify-content-between"><span className="text-muted small">Critical</span><span className="fw-semibold text-danger">{kpiSummary?.labResultsCritical || 0}</span></div>
              </div>
            </div>

            <div className="col-md-4">
              <div className="glass-card h-100">
                <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Visits</h3>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Total</span><span className="fw-semibold">{kpiSummary?.totalVisits || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Completed</span><span className="fw-semibold text-success">{kpiSummary?.visitsCompleted || 0}</span></div>
                <div className="d-flex justify-content-between mb-2"><span className="text-muted small">Missed</span><span className="fw-semibold text-danger">{kpiSummary?.visitsMissed || 0}</span></div>
                <div className="d-flex justify-content-between"><span className="text-muted small">Rescheduled</span><span className="fw-semibold text-warning">{kpiSummary?.visitsRescheduled || 0}</span></div>
              </div>
            </div>
          </div>

          {/* Protocol Progress */}
          <div className="glass-card">
            <h3 className="h6 text-uppercase text-muted mb-3" style={{ letterSpacing: '0.04em' }}>Protocol Progress (Visit Completion)</h3>
            {!kpiSummary?.protocolProgressList || kpiSummary.protocolProgressList.length === 0 ? (
              <div className="text-center py-3 text-muted small">No protocol progress data available.</div>
            ) : (
              <div className="d-flex flex-column gap-3">
                {kpiSummary.protocolProgressList.map((p) => (
                  <div key={p.protocolId}>
                    <div className="d-flex justify-content-between mb-1">
                      <span className="small fw-semibold">{p.protocolTitle} <span className="text-mono text-muted">({p.protocolId})</span></span>
                      <span className="small fw-semibold">{(p.progress || 0).toFixed(1)}%</span>
                    </div>
                    <div className="progress" style={{ height: 6, backgroundColor: 'var(--lc-border)' }}>
                      <div
                        className="progress-bar"
                        role="progressbar"
                        style={{ width: `${p.progress || 0}%`, backgroundColor: 'var(--lc-primary)' }}
                        aria-valuenow={p.progress || 0}
                        aria-valuemin={0}
                        aria-valuemax={100}
                      />
                    </div>
                  </div>
                ))}
              </div>
            )}
          </div>

          {/* Operational Reports List */}
          <div className="glass-surface p-4">
            <div className="d-flex align-items-center justify-content-between mb-3">
              <div>
                <h3 className="h5 mb-0">KPI & Performance Reports</h3>
                <p className="text-muted small mb-0">Generate and export study performance summaries, investigator analytics, and patient tracking datasets.</p>
              </div>
              {user?.roleName !== 'ROLE_CLINICAL_TRIAL_MANAGER' && (
                <button
                  type="button"
                  className="btn btn-sm btn-primary rounded-2 d-flex align-items-center gap-1"
                  onClick={() => setGenerateOpen(true)}
                >
                  <FiPlus size={14} /> Generate Report
                </button>
              )}
            </div>

            <div className="table-responsive">
              {reportsLoading ? (
                <div className="d-flex justify-content-center py-4">
                  <div className="spinner-border spinner-border-sm text-primary" role="status">
                    <span className="visually-hidden">Loadingâ¦</span>
                  </div>
                </div>
              ) : reports.length === 0 ? (
                <div className="text-center py-4 text-muted small">No analytics reports generated yet.</div>
              ) : (
                <table className="divider-table mb-0" style={{ fontSize: '0.9rem' }}>
                  <thead>
                    <tr>
                      <th>Report ID</th>
                      <th>Scope</th>
                      <th>Generated By</th>
                      <th>Date</th>
                      <th className="text-end">Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {reports.slice((currentPage - 1) * 10, currentPage * 10).map((rep) => (
                      <tr key={rep.reportId}>
                        <td className="text-mono small fw-semibold">{rep.reportId}</td>
                        <td className="small">{rep.scope}</td>
                        <td>{rep.generatedBy}</td>
                        <td>{new Date(rep.generatedDate).toLocaleString()}</td>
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
      )}

      {/* KPI Report Preview Modal */}
      <Modal
        open={previewOpen}
        onClose={() => { setPreviewOpen(false); setPreviewReport(null); }}
        title="KPI Report Preview"
        size="lg"
        footer={
          <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => { setPreviewOpen(false); setPreviewReport(null); }}>
            Close
          </button>
        }
      >
        {previewLoading ? (
          <div className="d-flex justify-content-center py-4">
            <div className="spinner-border text-primary" role="status"><span className="visually-hidden">Loadingâ¦</span></div>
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
                <div>{previewReport.scope || 'â'}</div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Generated By</div>
                <div>{previewReport.generatedBy || 'â'}</div>
              </div>
              <div className="col-md-4">
                <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', fontSize: '0.7rem', letterSpacing: '0.04em' }}>Generated Date</div>
                <div>{previewReport.generatedDate ? new Date(previewReport.generatedDate).toLocaleString() : 'â'}</div>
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
                  <div className="text-mono">{previewReport.siteId}{previewReport.siteName ? ` â ${previewReport.siteName}` : ''}</div>
                </div>
              )}
            </div>

            {/* Metrics */}
            {previewReport.metrics && (
              <>
                <div className="small text-uppercase fw-semibold mb-3" style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.06em' }}>KPI Metrics</div>
                <div className="row g-3">
                  {[
                    { label: 'Enrollment Rate', value: `${(previewReport.metrics.enrollmentRate || 0).toFixed(1)}%` },
                    { label: 'Sample Processing Rate', value: `${(previewReport.metrics.sampleProcessingRate || 0).toFixed(1)}%` },
                    { label: 'Visit Completion Rate', value: `${(previewReport.metrics.visitCompletionRate || 0).toFixed(1)}%` },
                    { label: 'Compliance Score', value: `${(previewReport.metrics.complianceScore || 0).toFixed(1)}%` },
                    { label: 'Lab Turnaround (hrs)', value: (previewReport.metrics.labResultTurnaroundTime || 0).toFixed(1) },
                    { label: 'Active Studies', value: previewReport.metrics.activeStudies ?? 'â' },
                    { label: 'Patients Enrolled', value: previewReport.metrics.patientsEnrolled ?? 'â' },
                    { label: 'Enrollment Target', value: previewReport.metrics.enrollmentTarget ?? 'â' },
                    { label: 'Total Samples', value: previewReport.metrics.totalSamples ?? 'â' },
                    { label: 'Total Lab Results', value: previewReport.metrics.totalLabResults ?? 'â' },
                    { label: 'Total Visits', value: previewReport.metrics.totalVisits ?? 'â' },
                    { label: 'Visits Completed', value: previewReport.metrics.visitsCompleted ?? 'â' },
                    { label: 'Critical Results', value: previewReport.metrics.criticalResultsCount ?? 'â' },
                    { label: 'Samples Rejected', value: previewReport.metrics.samplesRejected ?? 'â' },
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
        title="Generate KPI Analytics Report"
        size="md"
        footer={
          <>
            <button type="button" className="btn btn-outline-secondary rounded-2" onClick={() => setGenerateOpen(false)}>
              Cancel
            </button>
            <button
              type="submit"
              form="generate-kpi-report-form"
              className="btn btn-primary rounded-2"
              disabled={generating}
            >
              {generating ? 'Generatingâ¦' : 'Generate'}
            </button>
          </>
        }
      >
        <form onSubmit={handleGenerateReport} id="generate-kpi-report-form">
          <div className="mb-3">
            <label className="form-label small">Scope</label>
            <select className="form-select" value={scope} onChange={(e) => setScope(e.target.value)}>
              <option value="GLOBAL">GLOBAL (Overall Trial Summary)</option>
              <option value="PROTOCOL">PROTOCOL (Specific Protocol)</option>
              <option value="SITE">SITE (Specific Site)</option>
            </select>
          </div>

          {scope === 'PROTOCOL' && (
            <div className="mb-3">
              <label className="form-label small">Protocol</label>
              <select
                className="form-select"
                value={protocolId}
                onChange={(e) => setProtocolId(e.target.value)}
                required
              >
                <option value="" disabled>Select a protocolâ¦</option>
                {protocols.map((p) => (
                  <option key={p.protocolId} value={p.protocolId}>
                    {p.title} ({p.protocolId})
                  </option>
                ))}
              </select>
              {protocols.length === 0 && (
                <p className="small mt-1 mb-0" style={{ color: 'var(--lc-text-muted)' }}>No protocols available.</p>
              )}
            </div>
          )}

          {scope === 'SITE' && (
            <div className="mb-3">
              <label className="form-label small">Site</label>
              <select
                className="form-select"
                value={siteId}
                onChange={(e) => setSiteId(e.target.value)}
                required
              >
                <option value="" disabled>Select a site</option>
                {sites.map((s) => (
                  <option key={s.siteId} value={s.siteId}>
                    {s.name} ({s.siteId})
                  </option>
                ))}
              </select>
              {sites.length === 0 && (
                <p className="small mt-1 mb-0" style={{ color: 'var(--lc-text-muted)' }}>No sites available.</p>
              )}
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

