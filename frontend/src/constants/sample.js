// Constants, sample status options, and visual tones for biospecimen samples.
export const SAMPLE_STATUS_OPTIONS = [
  'REQUESTED',
  'COLLECTED',
  'PROCESSING',
  'ANALYZED',
  'STORED',
  'DISPOSED',
  'REJECTED'
];

export const SAMPLE_STATUS_TONE = {
  REQUESTED: 'primary',
  COLLECTED: 'info',
  PROCESSING: 'warning',
  ANALYZED: 'success',
  STORED: 'primary',
  DISPOSED: 'neutral',
  REJECTED: 'danger'
};

export const SAMPLE_REGISTER_ROLES = ['INVESTIGATOR'];
export const SAMPLE_UPDATE_STATUS_ROLES = ['LAB_TECHNICIAN'];

// All roles can access the Samples list but results are scoped by role in backend
export const SAMPLE_VIEW_ROLES = [
  'ADMIN',
  'CLINICAL_TRIAL_MANAGER',
  'RESEARCH_SCIENTIST',
  'INVESTIGATOR',
  'LAB_TECHNICIAN',
  'DATA_MANAGER',
  'REGULATORY_OFFICER'
];
