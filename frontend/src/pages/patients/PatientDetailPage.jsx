// Detail view of patient profile including visits history, biospecimen samples, and demographics.
import { useEffect, useState } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import { FiArrowLeft, FiLock, FiCalendar, FiLayers, FiPlus, FiPackage, FiFileText } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import { patientService } from '../../services/patientService';
import { visitService } from '../../services/visitService';
import { sampleService } from '../../services/sampleService';
import { extractErrorMessage } from '../../utils/errors';
import { PATIENT_STATUS_TONE, PATIENT_EDIT_ROLES, isMaskedPatient } from '../../constants/patient';
import { VISIT_STATUS_TONE, VISIT_SCHEDULE_ROLES, VISIT_UPDATE_ROLES } from '../../constants/visit';
import { SAMPLE_STATUS_TONE, SAMPLE_REGISTER_ROLES, SAMPLE_UPDATE_STATUS_ROLES } from '../../constants/sample';
import StatusBadge from '../../components/ui/StatusBadge';
import HasRole from '../../components/security/HasRole';
import EditPatientModal from './components/EditPatientModal';
import ChangeStatusModal from './components/ChangeStatusModal';

// Modals for Visits & Samples
import ScheduleVisitModal from '../visits/components/ScheduleVisitModal';
import UpdateVisitStatusModal from '../visits/components/UpdateVisitStatusModal';
import RegisterSampleModal from '../samples/components/RegisterSampleModal';
import UpdateSampleStatusModal from '../samples/components/UpdateSampleStatusModal';
import SampleDetailsModal from '../samples/components/SampleDetailsModal';

function Field({ label, value }) {
  return (
    <div className="mb-3">
      <div className="small text-uppercase" style={{ color: 'var(--lc-text-muted)', letterSpacing: '0.04em', fontSize: '0.7rem' }}>
        {label}
      </div>
      <div>{value || <span style={{ color: 'var(--lc-text-muted)' }}>&mdash;</span>}</div>
    </div>
  );
}

export default function PatientDetailPage() {
  const { user } = useAuth();
  const { id } = useParams();
  const navigate = useNavigate();
  const [patient, setPatient] = useState(null);
  const isAdmin = user?.roleName === 'ROLE_ADMIN';
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState('');
  const [editOpen, setEditOpen] = useState(false);
  const [statusOpen, setStatusOpen] = useState(false);
  const [detailsOpen, setDetailsOpen] = useState(false);
  const [selectedSampleId, setSelectedSampleId] = useState(null);

  // Nested Tabs state
  const [activeTab, setActiveTab] = useState('visits');
  const [visits, setVisits] = useState([]);
  const [visitsLoading, setVisitsLoading] = useState(false);
  const [samples, setSamples] = useState([]);
  const [samplesLoading, setSamplesLoading] = useState(false);

  // Modals state
  const [scheduleOpen, setScheduleOpen] = useState(false);
  const [visitStatusOpen, setVisitStatusOpen] = useState(false);
  const [selectedVisit, setSelectedVisit] = useState(null);

  const [registerOpen, setRegisterOpen] = useState(false);
  const [sampleStatusOpen, setSampleStatusOpen] = useState(false);
  const [selectedSample, setSelectedSample] = useState(null);

  const loadPatient = async () => {
    setLoading(true);
    setLoadError('');
    try {
      const data = await patientService.getById(id);
      setPatient(data);
    } catch (err) {
      setLoadError(extractErrorMessage(err, 'Could not load patient.'));
    } finally {
      setLoading(false);
    }
  };

  const loadVisits = async () => {
    setVisitsLoading(true);
    try {
      const data = await visitService.getByPatient(id);
      setVisits(data);
    } catch (err) {
      console.error('Error fetching patient visits:', err);
    } finally {
      setVisitsLoading(false);
    }
  };

  const loadSamples = async () => {
    setSamplesLoading(true);
    try {
      const data = await sampleService.getByPatient(id);
      setSamples(data);
    } catch (err) {
      console.error('Error fetching patient samples:', err);
    } finally {
      setSamplesLoading(false);
    }
  };

  useEffect(() => {
    loadPatient();
    loadVisits();
    loadSamples();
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

  if (loadError || !patient) {
    return (
      <div className="container py-5">
        <div className="alert alert-danger rounded-2">{loadError || 'Patient not found.'}</div>
        <Link to="/patients" className="btn btn-outline-secondary rounded-2">
          Back to Patients
        </Link>
      </div>
    );
  }

  const masked = isMaskedPatient(patient);

  return (
    <div className="container py-5">
      <button
        type="button"
        className="btn btn-sm rounded-2 d-flex align-items-center gap-2 mb-3"
        style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
        onClick={() => navigate('/patients')}
      >
        <FiArrowLeft size={14} /> Back to Patients
      </button>

      {/* Redesigned Header Section */}
      <div className="d-flex align-items-start justify-content-between flex-wrap gap-3 mb-4">
        <div>
          <div className="d-flex align-items-center gap-2 mb-1 flex-wrap">
            <h1 className="h4 mb-0">
              {masked ? (
                <span className="d-inline-flex align-items-center gap-2">
                  <FiLock size={18} style={{ color: 'var(--lc-text-muted)' }} /> Patient Record Masked
                </span>
              ) : (
                patient.name
              )}
            </h1>
            <StatusBadge status={patient.enrollmentStatus} tone={PATIENT_STATUS_TONE[patient.enrollmentStatus]} />
          </div>
          <p className="mb-0 small text-mono" style={{ color: 'var(--lc-text-muted)' }}>
            {patient.patientId}
          </p>
        </div>

        {/* Grouped Header Actions */}
        <div className="d-flex align-items-center gap-2 flex-wrap">
          <Link
            to={`/patients/${id}/samples`}
            className="btn btn-primary rounded-2 d-flex align-items-center gap-1"
          >
            <FiPackage size={14} /> View All Samples
          </Link>
          <Link
            to={`/patients/${id}/lab-results`}
            className="btn btn-primary rounded-2 d-flex align-items-center gap-1"
          >
            <FiFileText size={14} /> View Lab Results
          </Link>
        </div>
      </div>

      {masked && (
        <div className="alert alert-warning rounded-2 small mb-4">
          Your role does not permit viewing this patient's identifying information. Demographics are
          masked, but enrollment and protocol details remain visible.
        </div>
      )}

      <div className="row g-4">
        <div className="col-lg-8">
          {!masked && (
            <div className="glass-card mb-4">
              <h2 className="h6 mb-3">Demographics &amp; Contact</h2>
              <div className="row">
                <div className="col-md-6">
                  <Field label="Date of Birth" value={patient.dateOfBirth} />
                </div>
                <div className="col-md-6">
                  <Field label="Gender" value={patient.gender} />
                </div>
                <div className="col-md-6">
                  <Field label="Phone Number" value={patient.phoneNumber} />
                </div>
                <div className="col-12">
                  <Field label="Contact Address" value={patient.contactInfo} />
                </div>
              </div>
            </div>
          )}

          <div className="glass-card mb-4">
            <h2 className="h6 mb-3">Enrollment &amp; Protocol</h2>
            <div className="row">
              <div className="col-md-6">
                <Field label="Assigned Protocol" value={patient.protocolTitle} />
              </div>
              <div className="col-md-6">
                <Field label="Protocol ID" value={patient.protocolId} />
              </div>
              <div className="col-md-6">
                <Field label="Enrolled By" value={patient.enrolledBy} />
              </div>
              <div className="col-md-6">
                <Field label="Enrolled Date" value={patient.enrolledDate} />
              </div>
              <div className="col-md-6">
                <Field label="Registered At" value={patient.createdAt} />
              </div>
            </div>
          </div>

          {/* Visits & Samples Nested Tabs */}
          <div className="glass-card">
            <div className="d-flex align-items-center justify-content-between border-bottom pb-2 mb-3">
              <div className="d-flex gap-3">
                <button
                  type="button"
                  className="btn btn-sm d-flex align-items-center gap-1 border-0 fw-semibold"
                  style={{
                    color: activeTab === 'visits' ? 'var(--lc-primary)' : 'var(--lc-text-muted)',
                    borderBottom: activeTab === 'visits' ? '2px solid var(--lc-primary)' : 'none',
                    borderRadius: 0,
                    paddingBottom: '0.5rem',
                  }}
                  onClick={() => setActiveTab('visits')}
                >
                  <FiCalendar size={14} /> Visits
                </button>
                <button
                  type="button"
                  className="btn btn-sm d-flex align-items-center gap-1 border-0 fw-semibold"
                  style={{
                    color: activeTab === 'samples' ? 'var(--lc-primary)' : 'var(--lc-text-muted)',
                    borderBottom: activeTab === 'samples' ? '2px solid var(--lc-primary)' : 'none',
                    borderRadius: 0,
                    paddingBottom: '0.5rem',
                  }}
                  onClick={() => setActiveTab('samples')}
                >
                  <FiLayers size={14} /> Samples
                </button>
              </div>

              <div>
                {activeTab === 'visits' && (
                  <HasRole roles={VISIT_SCHEDULE_ROLES}>
                    <button
                      type="button"
                      className="btn btn-primary rounded-2 d-flex align-items-center gap-1"
                      onClick={() => setScheduleOpen(true)}
                    >
                      <FiPlus size={12} /> Schedule Visit
                    </button>
                  </HasRole>
                )}
                {activeTab === 'samples' && (
                  <HasRole roles={SAMPLE_REGISTER_ROLES}>
                    <button
                      type="button"
                      className="btn btn-primary rounded-2 d-flex align-items-center gap-1"
                      onClick={() => setRegisterOpen(true)}
                    >
                      <FiPlus size={12} /> Register Sample
                    </button>
                  </HasRole>
                )}
              </div>
            </div>

            {activeTab === 'visits' ? (
              visitsLoading ? (
                <div className="d-flex justify-content-center py-4">
                  <div className="spinner-border spinner-border-sm text-primary" role="status">
                    <span className="visually-hidden">Loading…</span>
                  </div>
                </div>
              ) : visits.length === 0 ? (
                <div className="text-center py-4 text-muted small">No visits scheduled for this patient.</div>
              ) : (
                <div className="table-responsive">
                  <table className="divider-table mb-0" style={{ fontSize: '0.9rem' }}>
                    <thead>
                      <tr>
                        <th>Visit ID</th>
                        <th>Visit Name</th>
                        <th>Scheduled Date</th>
                        <th>Status</th>
                        {!isAdmin && <th className="text-end">Actions</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {visits.map((v) => (
                        <tr key={v.visitId}>
                          <td className="text-mono small fw-semibold">{v.visitId}</td>
                          <td>{v.visitName}</td>
                          <td>{v.visitDate}</td>
                          <td>
                            <StatusBadge status={v.status} tone={VISIT_STATUS_TONE[v.status]} />
                          </td>
                          {!isAdmin && (
                            <td className="text-end">
                              <HasRole roles={VISIT_UPDATE_ROLES}>
                                <button
                                  type="button"
                                  className="btn btn-primary rounded-1 px-2 py-0.5"
                                  onClick={() => {
                                    setSelectedVisit(v);
                                    setVisitStatusOpen(true);
                                  }}
                                >
                                  Update Status
                                </button>
                              </HasRole>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
              )
            ) : samplesLoading ? (
              <div className="d-flex justify-content-center py-4">
                <div className="spinner-border spinner-border-sm text-primary" role="status">
                  <span className="visually-hidden">Loading…</span>
                </div>
              </div>
            ) : samples.length === 0 ? (
              <div className="text-center py-4 text-muted small">No biospecimen samples registered for this patient.</div>
            ) : (
              <div className="table-responsive">
                <table className="divider-table mb-0" style={{ fontSize: '0.9rem' }}>
                  <thead>
                    <tr>
                      <th>Sample ID</th>
                      <th>Type</th>
                      <th>Status</th>
                      <th>Tests</th>
                      <th>Collected</th>
                      {!isAdmin && <th className="text-end">Actions</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {samples.map((s) => (
                      <tr key={s.sampleId}>
                        <td className="text-mono small fw-semibold">
                          <button
                            type="button"
                            className="btn btn-link text-decoration-none p-0 small fw-bold text-mono"
                            style={{ color: 'var(--lc-primary)' }}
                            onClick={() => {
                              setSelectedSampleId(s.sampleId);
                              setDetailsOpen(true);
                            }}
                          >
                            {s.sampleId}
                          </button>
                        </td>
                        <td className="fw-semibold" style={{ color: 'var(--lc-primary)' }}>
                          {s.sampleType}
                        </td>
                        <td>
                          <StatusBadge status={s.status} tone={SAMPLE_STATUS_TONE[s.status]} />
                        </td>
                        <td className="small text-truncate" style={{ maxWidth: 120 }}>
                          {s.requestedTests || '—'}
                        </td>
                        <td className="small">{s.collectedDate || 'Pending'}</td>
                        {!isAdmin && (
                          <td className="text-end">
                            <HasRole roles={SAMPLE_UPDATE_STATUS_ROLES}>
                              <button
                                type="button"
                                className="btn btn-xs btn-outline-primary rounded-1 px-2 py-0.5"
                                onClick={() => {
                                  setSelectedSample(s);
                                  setSampleStatusOpen(true);
                                }}
                              >
                                Update Status
                              </button>
                            </HasRole>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </div>

        <div className="col-lg-4">
          <HasRole roles={PATIENT_EDIT_ROLES}>
            <div className="glass-card mb-4">
              <h2 className="h6 mb-3">Actions</h2>
              <div className="d-flex flex-column gap-2">
                <button
                  type="button"
                  className="btn btn-sm rounded-2 d-flex align-items-center justify-content-center gap-1"
                  style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
                  onClick={() => setEditOpen(true)}
                >
                  Edit
                </button>
                <button
                  type="button"
                  className="btn btn-sm btn-primary rounded-2"
                  onClick={() => setStatusOpen(true)}
                  disabled={['SCREEN_FAILED', 'COMPLETED', 'WITHDRAWN'].includes(patient?.enrollmentStatus)}
                  title={
                    ['SCREEN_FAILED', 'COMPLETED', 'WITHDRAWN'].includes(patient?.enrollmentStatus)
                      ? 'Patient is in terminal status'
                      : ''
                  }
                >
                  Change Status
                </button>
              </div>
            </div>
          </HasRole>
        </div>
      </div>

      <EditPatientModal
        open={editOpen}
        patient={patient}
        onClose={() => setEditOpen(false)}
        onUpdated={(updated) => {
          setPatient(updated);
          setEditOpen(false);
          toast.success('Patient updated successfully.');
        }}
      />

      <ChangeStatusModal
        open={statusOpen}
        patient={patient}
        onClose={() => setStatusOpen(false)}
        onUpdated={(updated) => {
          setPatient(updated);
          setStatusOpen(false);
          toast.success(`Status updated to ${updated.enrollmentStatus.replaceAll('_', ' ')}.`);
        }}
      />

      {/* Visits & Samples Modals */}
      <ScheduleVisitModal
        open={scheduleOpen}
        preselectedPatientId={patient.patientId}
        onClose={() => setScheduleOpen(false)}
        onCreated={(created) => {
          setScheduleOpen(false);
          toast.success(`Visit ${created.visitId} scheduled successfully.`);
          loadVisits();
        }}
      />

      <UpdateVisitStatusModal
        open={visitStatusOpen}
        visit={selectedVisit}
        onClose={() => setVisitStatusOpen(false)}
        onUpdated={(updated) => {
          setVisitStatusOpen(false);
          toast.success(`Visit ${updated.visitId} status updated to ${updated.status}.`);
          loadVisits();
        }}
      />

      <RegisterSampleModal
        open={registerOpen}
        preselectedPatientId={patient.patientId}
        preselectedProtocolId={patient.protocolId}
        onClose={() => setRegisterOpen(false)}
        onCreated={(created) => {
          setRegisterOpen(false);
          toast.success(`Sample ${created.sampleId} registered successfully.`);
          loadSamples();
        }}
      />

      <UpdateSampleStatusModal
        open={sampleStatusOpen}
        sample={selectedSample}
        onClose={() => setSampleStatusOpen(false)}
        onUpdated={(updated) => {
          setSampleStatusOpen(false);
          toast.success(`Sample ${updated.sampleId} status updated to ${updated.status}.`);
          loadSamples();
        }}
      />

      <SampleDetailsModal
        open={detailsOpen}
        sampleId={selectedSampleId}
        onClose={() => setDetailsOpen(false)}
      />
    </div>
  );
}
