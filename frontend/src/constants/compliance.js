// Source file compliance.
export const COMPLIANCE_VIEW_ROLES = ['ADMIN', 'REGULATORY_OFFICER', 'CLINICAL_TRIAL_MANAGER'];
export const AUDIT_LOG_VIEW_ROLES = ['ADMIN', 'REGULATORY_OFFICER'];

export const RISK_LEVEL_TONE = {
  LOW: 'success',
  MEDIUM: 'warning',
  HIGH: 'danger',
  CRITICAL: 'danger'
};

// Matches ComplianceService's compStatus / NO_DATA values.
export const COMPLIANCE_STATUS_TONE = {
  COMPLIANT: 'success',
  PARTIALLY_COMPLIANT: 'warning',
  NON_COMPLIANT: 'danger',
  NO_DATA: 'neutral'
};

export const AUDIT_ACTION_TONE = {
  CREATE: 'success',
  UPDATE: 'primary',
  DELETE: 'danger',
  LOGIN: 'info',
  AUTH: 'info',
  LOGOUT: 'info'
};
