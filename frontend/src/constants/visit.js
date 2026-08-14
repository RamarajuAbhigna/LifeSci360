// Constants, schedule status options, and tone settings for clinical visits.
export const VISIT_STATUS_OPTIONS = [
  'SCHEDULED',
  'RESCHEDULED',
  'COMPLETED',
  'MISSED',
  'CANCELLED'
];

export const VISIT_STATUS_TONE = {
  SCHEDULED: 'info',
  RESCHEDULED: 'warning',
  COMPLETED: 'success',
  MISSED: 'danger',
  CANCELLED: 'danger'
};

export const VISIT_SCHEDULE_ROLES = ['INVESTIGATOR'];
export const VISIT_UPDATE_ROLES = ['INVESTIGATOR'];
export const VISIT_DELETE_ROLES = ['ADMIN', 'CLINICAL_TRIAL_MANAGER'];

// Who is allowed to access the Visits dashboard
export const VISIT_VIEW_ROLES = [
  'ADMIN',
  'CLINICAL_TRIAL_MANAGER',
  'RESEARCH_SCIENTIST',
  'DATA_MANAGER',
  'REGULATORY_OFFICER',
  'INVESTIGATOR'
];
