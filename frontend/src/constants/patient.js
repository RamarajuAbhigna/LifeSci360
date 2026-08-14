// Constants, options, and status tones for patient registries and demographics.
export const PATIENT_STATUS_OPTIONS = [
  'SCREENING',
  'SCREEN_FAILED',
  'ENROLLED',
  'ACTIVE',
  'COMPLETED',
  'WITHDRAWN',
];

// No formal state-machine exists in PatientService (unlike Protocols) — any
// status may transition to any other. The only backend guard is a duplicate
// -active-enrollment check when moving into SCREENING/ENROLLED/ACTIVE, which
// surfaces as a normal 400 error to display, not a disabled transition.
export const PATIENT_STATUS_TONE = {
  SCREENING: 'warning',
  SCREEN_FAILED: 'danger',
  ENROLLED: 'primary',
  ACTIVE: 'info',
  COMPLETED: 'success',
  WITHDRAWN: 'danger',
};

export const GENDER_OPTIONS = ['MALE', 'FEMALE', 'OTHER'];

// GET /api/patients (full list): ADMIN, CTM, DATA_MANAGER, REGULATORY_OFFICER
// GET /api/patients/search: ADMIN, CTM, DATA_MANAGER, INVESTIGATOR
// The directory page needs the union to decide whether to render at all,
// and the narrower search-capable set to decide whether server-side
// name/status filters are available or only a static full list.
export const PATIENT_DIRECTORY_ROLES = [
  'ADMIN',
  'CLINICAL_TRIAL_MANAGER',
  'DATA_MANAGER',
  'REGULATORY_OFFICER',
  'INVESTIGATOR',
];

export const PATIENT_SEARCH_ROLES = ['ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'INVESTIGATOR'];

// GET /api/patients/{id} allows: Admin, CTM, Data Manager, Investigator, and now Regulatory Officer.
// RO receives a PII-masked response (name/phone/DOB/contact = 'MASKED') from the service layer.
export const PATIENT_DETAIL_ROLES = ['ADMIN', 'CLINICAL_TRIAL_MANAGER', 'DATA_MANAGER', 'INVESTIGATOR', 'REGULATORY_OFFICER'];

export const PATIENT_REGISTER_ROLES = ['INVESTIGATOR'];

export const PATIENT_EDIT_ROLES = ['INVESTIGATOR'];

// True when PatientService.mapToDto has masked this record's PII because the
// caller's role isn't INVESTIGATOR/CTM/DATA_MANAGER (e.g. Admin, Regulatory
// Officer viewing the full registry).
export const isMaskedPatient = (patient) => patient?.name === 'MASKED';
