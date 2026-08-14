// Constants, options, and tones for laboratory result test types and severity categories.
export const LAB_RESULT_TEST_TYPES = [
  'COMPLETE_BLOOD_COUNT',
  'METABOLIC_PANEL',
  'LIPID_PANEL',
  'LIVER_FUNCTION',
  'RENAL_FUNCTION',
  'URINALYSIS',
  'PCR',
  'ELISA',
  'OTHER'
];

export const LAB_RESULT_SEVERITY_OPTIONS = ['NORMAL', 'ABNORMAL', 'CRITICAL'];

export const LAB_RESULT_STATUS_OPTIONS = ['PENDING', 'APPROVED', 'REJECTED'];

export const LAB_RESULT_STATUS_TONE = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger'
};

export const LAB_RESULT_SEVERITY_TONE = {
  NORMAL: 'success',
  ABNORMAL: 'warning',
  CRITICAL: 'danger'
};

export const LAB_RESULT_RECORD_ROLES = ['LAB_TECHNICIAN'];
export const LAB_RESULT_REVIEW_ROLES = ['RESEARCH_SCIENTIST'];

export const LAB_RESULT_VIEW_ROLES = [
  'ADMIN',
  'CLINICAL_TRIAL_MANAGER',
  'RESEARCH_SCIENTIST',
  'INVESTIGATOR',
  'LAB_TECHNICIAN',
  'DATA_MANAGER',
  'REGULATORY_OFFICER'
];
