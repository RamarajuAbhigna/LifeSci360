// Dashboard to display, register, search, and delete clinical trial protocols.

import { useEffect, useState } from 'react';

import { useNavigate, Link } from 'react-router-dom';

import { toast } from 'react-toastify';

import { FiPlus, FiSearch, FiX } from 'react-icons/fi';

import { protocolService } from '../../services/protocolService';

import { extractErrorMessage } from '../../utils/errors';

import { PHASE_OPTIONS, PROTOCOL_STATUS_OPTIONS, PROTOCOL_STATUS_TONE, phaseLabel } from '../../constants/protocol';

import StatusBadge from '../../components/ui/StatusBadge';

import HasRole from '../../components/security/HasRole';

import CreateProtocolModal from './components/CreateProtocolModal';

import Pagination from '../../components/ui/Pagination';

const EMPTY_FILTERS = { title: '', phase: '', status: '', studyCode: '' };

export default function ProtocolsDashboard() {

  const navigate = useNavigate();

  const [protocols, setProtocols] = useState([]);

  const [loading, setLoading] = useState(true);

  const [loadError, setLoadError] = useState('');

  const [filters, setFilters] = useState(EMPTY_FILTERS);

  const [createOpen, setCreateOpen] = useState(false);

  const [currentPage, setCurrentPage] = useState(1);

  const loadProtocols = async (activeFilters = filters) => {

    setLoading(true);

    setLoadError('');

    try {

      const data = await protocolService.search(activeFilters);

      setProtocols(data);

      setCurrentPage(1);

    } catch (err) {

      setLoadError(extractErrorMessage(err, 'Could not load protocols.'));

    } finally {

      setLoading(false);

    }

  };

  useEffect(() => {

    loadProtocols(EMPTY_FILTERS);

    // eslint-disable-next-line react-hooks/exhaustive-deps

  }, []);

  const handleFilterChange = (field) => (e) =>
    setFilters((f) => ({ ...f, [field]: e.target.value }));

  const handleSearch = (e) => {

    e.preventDefault();

    loadProtocols(filters);

  };

  const handleClear = () => {

    setFilters(EMPTY_FILTERS);

    loadProtocols(EMPTY_FILTERS);

  };

  const handleCreated = (created) => {

    setCreateOpen(false);

    toast.success(`Protocol ${created.protocolId} created successfully.`);

    navigate(`/protocols/${created.protocolId}`);

  };

  return (

    <div className="container py-5">

      <div className="d-flex align-items-center justify-content-between mb-4 flex-wrap gap-2">

        <div>

          <h1 className="h4 mb-1">Clinical Protocols</h1>

          <p
            className="mb-0 small"
            style={{ color: 'var(--lc-text-muted)' }}
          >

            {protocols.length} protocol{protocols.length === 1 ? '' : 's'}

          </p>

        </div>

        <HasRole roles={['RESEARCH_SCIENTIST']}>

          <button
            type="button"
            className="btn btn-primary rounded-2 d-flex align-items-center gap-2"
            onClick={() => setCreateOpen(true)}
          >

            <FiPlus /> Create Protocol

          </button>

        </HasRole>

      </div>

      <form onSubmit={handleSearch} className="glass-surface p-3 mb-4">

        <div className="row g-2 align-items-end">

          <div className="col-md-4">

            <label className="form-label small">Title</label>

            <input
              className="form-control"
              value={filters.title}
              onChange={handleFilterChange('title')}
              placeholder="Search by Objective"
            />

          </div>

          <div className="col-md-2">

            <label className="form-label small">Phase</label>

            <select
              className="form-select"
              value={filters.phase}
              onChange={handleFilterChange('phase')}
            >

              <option value="">All</option>

              {PHASE_OPTIONS.map((p) => (

                <option key={p.value} value={p.value}>

                  {p.label}

                </option>

              ))}

            </select>

          </div>

          <div className="col-md-2">

            <label className="form-label small">Status</label>

            <select
              className="form-select"
              value={filters.status}
              onChange={handleFilterChange('status')}
            >

              <option value="">All</option>

              {PROTOCOL_STATUS_OPTIONS.map((s) => (

                <option key={s} value={s}>

                  {s}

                </option>

              ))}

            </select>

          </div>

          <div className="col-md-2">

            <label className="form-label small">Study Code</label>

            <input
              className="form-control"
              value={filters.studyCode}
              onChange={handleFilterChange('studyCode')}
              placeholder="Search by Study Code"
            />

          </div>

          <div className="col-md-2 d-flex gap-2">

            <button
              type="submit"
              className="btn btn-primary rounded-2 flex-grow-1 d-flex align-items-center justify-content-center gap-1"
            >

              <FiSearch size={14} /> Search

            </button>

            <button
              type="button"
              className="btn btn-outline-secondary rounded-2"
              onClick={handleClear}
              title="Clear filters"
            >

              <FiX size={14} />

            </button>

          </div>

        </div>

      </form>

      <div className="glass-surface p-0">

        {loading ? (

          <div className="d-flex justify-content-center py-5">

            <div className="spinner-border text-primary" role="status">

              <span className="visually-hidden">Loading…</span>

            </div>

          </div>

        ) : loadError ? (

          <div className="alert alert-danger rounded-2 m-3 mb-0">
            {loadError}
          </div>

        ) : (

          <div className="table-responsive">

            <table className="divider-table mb-0">

              <thead>

                <tr>

                  <th>Protocol ID</th>
                  <th>Title</th>
                  <th>Phase</th>
                  <th>Study Code</th>
                  <th>Status</th>
                  <th>Created By</th>

                </tr>

              </thead>

              <tbody>

                {protocols
                  .slice((currentPage - 1) * 10, currentPage * 10)
                  .map((protocol) => (

                    <tr key={protocol.protocolId}>

                      <td className="text-mono">

                        <Link
                          to={`/protocols/${protocol.protocolId}`}
                          className="text-decoration-none fw-semibold"
                          style={{ color: 'var(--lc-primary)' }}
                        >

                          {protocol.protocolId}

                        </Link>

                      </td>

                      <td>{protocol.title}</td>

                      <td>{phaseLabel(protocol.phase)}</td>

                      <td className="text-mono">
                        {protocol.studyCode || '—'}
                      </td>

                      <td>

                        <StatusBadge
                          status={protocol.status}
                          tone={PROTOCOL_STATUS_TONE[protocol.status]}
                        />

                      </td>

                      <td className="text-mono">
                        {protocol.createdBy}
                      </td>

                    </tr>

                  ))}

                {!protocols.length && (

                  <tr>

                    <td
                      colSpan={6}
                      className="text-center py-4"
                      style={{ color: 'var(--lc-text-muted)' }}
                    >

                      No protocols match your search.

                    </td>

                  </tr>

                )}

              </tbody>

            </table>

          </div>

        )}

        <Pagination
          currentPage={currentPage}
          totalPages={Math.ceil(protocols.length / 10) || 1}
          onPageChange={setCurrentPage}
        />

      </div>

      <CreateProtocolModal
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        onCreated={handleCreated}
      />

    </div>

  );

}