// Detail tabbed view of protocol including steps, sites allocations, and documents.
import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { FiArrowLeft, FiPackage, FiFileText } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { protocolService } from '../../services/protocolService';
import { extractErrorMessage } from '../../utils/errors';
import { PROTOCOL_STATUS_TONE, phaseLabel } from '../../constants/protocol';
import StatusBadge from '../../components/ui/StatusBadge';
import OverviewTab from './components/OverviewTab';
import StepsTab from './components/StepsTab';
import DocumentsTab from './components/DocumentsTab';
import SitesTab from './components/SitesTab';

const TABS = [
  { key: 'overview', label: 'Overview' },
  { key: 'steps', label: 'Steps' },
  { key: 'documents', label: 'Documents' },
  { key: 'sites', label: 'Sites' },
];

export default function ProtocolDetailPage() {
  const { id } = useParams();
  const navigate = useNavigate();
  const { user } = useAuth();
  const isLabTechnician = user?.roleName === 'ROLE_LAB_TECHNICIAN';
  const visibleTabs = isLabTechnician ? TABS.filter((tab) => tab.key === 'overview') : TABS;

  const [protocol, setProtocol] = useState(null);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [activeTab, setActiveTab] = useState('overview');

  const loadProtocol = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await protocolService.getById(id);
      setProtocol(data);
    } catch (err) {
      setLoadError(extractErrorMessage(err, 'Could not load protocol.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadProtocol();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  if (loading) {
    return (
      <div className="container py-5 d-flex justify-content-center">
        <div className="spinner-border text-primary" role="status">
          <span className="visually-hidden">Loading…</span>
        </div>
      </div>
    );
  }

  if (loadError || !protocol) {
    return (
      <div className="container py-5">
        <div className="alert alert-danger rounded-2">{loadError || 'Protocol not found.'}</div>
        <Link to="/protocols" className="btn btn-outline-secondary rounded-2">
          Back to Protocols
        </Link>
      </div>
    );
  }

  return (
    <div className="container py-5">
      <button
        type="button"
        className="btn btn-sm rounded-2 d-flex align-items-center gap-2 mb-3"
        style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
        onClick={() => navigate('/protocols')}
      >
        <FiArrowLeft size={14} /> Back to Protocols
      </button>

      <div className="d-flex align-items-start justify-content-between flex-wrap gap-3 mb-4">
        <div>
          <div className="d-flex align-items-center gap-2 mb-1 flex-wrap">
            <h1 className="h4 mb-0">{protocol.title}</h1>
            <StatusBadge status={protocol.status} tone={PROTOCOL_STATUS_TONE[protocol.status]} />
          </div>
          <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
            {protocol.protocolId} &middot; {phaseLabel(protocol.phase)}
            {protocol.studyCode ? ` • ${protocol.studyCode}` : ''}
          </p>
        </div>

        {/* Grouped Header Actions */}
        <div className="d-flex align-items-center gap-2 flex-wrap">
          <Link
            to={`/protocols/${id}/samples`}
            className="btn btn-sm btn-outline-primary rounded-2 d-flex align-items-center gap-1"
          >
            <FiPackage size={14} /> View All Samples
          </Link>
          <Link
            to={`/protocols/${id}/lab-results`}
            className="btn btn-sm btn-outline-primary rounded-2 d-flex align-items-center gap-1"
          >
            <FiFileText size={14} /> View Lab Results
          </Link>
        </div>
      </div>

      <div className="d-flex gap-2 mb-4 flex-wrap">
        {visibleTabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            className="btn btn-sm rounded-2"
            style={
              activeTab === tab.key
                ? { background: 'var(--lc-primary)', color: 'var(--lc-primary-contrast)', border: '1px solid var(--lc-primary)' }
                : { border: '1px solid var(--lc-border)', color: 'var(--lc-text-muted)' }
            }
            onClick={() => setActiveTab(tab.key)}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {activeTab === 'overview' && (
        <OverviewTab protocol={protocol} onUpdated={setProtocol} onRefresh={loadProtocol} />
      )}
      {!isLabTechnician && activeTab === 'steps' && (
        <StepsTab protocol={protocol} onUpdated={setProtocol} onRefresh={loadProtocol} />
      )}
      {!isLabTechnician && activeTab === 'documents' && (
        <DocumentsTab protocol={protocol} onRefresh={loadProtocol} />
      )}
      {!isLabTechnician && activeTab === 'sites' && (
        <SitesTab protocol={protocol} onRefresh={loadProtocol} />
      )}
    </div>
  );
}