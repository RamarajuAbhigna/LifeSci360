// Constants, phases, options, and status tones for clinical trial protocols.
export const PHASE_OPTIONS = [
  { value: 'PRECLINICAL', label: 'Preclinical' },
  { value: 'PHASE_I', label: 'Phase I' },
  { value: 'PHASE_II', label: 'Phase II' },
  { value: 'PHASE_III', label: 'Phase III' },
  { value: 'PHASE_IV', label: 'Phase IV' },
];

export const phaseLabel = (phase) => PHASE_OPTIONS.find((p) => p.value === phase)?.label || phase;

export const PROTOCOL_STATUS_OPTIONS = ['ACTIVE', 'COMPLETED', 'SUSPENDED'];

export const PROTOCOL_STATUS_TONE = {
  ACTIVE: 'success',
  COMPLETED: 'info',
  SUSPENDED: 'danger',
};

export const SITE_STATUS_TONE = {
  ACTIVE: 'success',
  INACTIVE: 'neutral',
};

// PUT /api/protocols/{id}/status state machine, mirrored exactly from
// ProtocolService.transitionProtocolStatus — COMPLETED is terminal.
export const PROTOCOL_STATUS_TRANSITIONS = {
  ACTIVE: ['COMPLETED', 'SUSPENDED'],
  SUSPENDED: ['ACTIVE', 'COMPLETED'],
  COMPLETED: [],
};

export const SAMPLE_TYPE_OPTIONS = ['BLOOD', 'URINE', 'TISSUE', 'SALIVA', 'CSF', 'PLASMA', 'SERUM', 'OTHER'];

// Roles allowed to view the Sites module (GET /api/sites) — Investigator and
// Lab Technician are intentionally excluded per SiteController's @PreAuthorize.
export const SITES_VIEW_ROLES = [
  'ADMIN',
  'CLINICAL_TRIAL_MANAGER',
  'DATA_MANAGER',
  'RESEARCH_SCIENTIST',
  'REGULATORY_OFFICER',
];
