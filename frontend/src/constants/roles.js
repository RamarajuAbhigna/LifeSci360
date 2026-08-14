// Constants, role descriptors, home-site requirements, and mapping labels for authorization roles.
export const ROLE_OPTIONS = [
  { value: 'ROLE_ADMIN', label: 'Admin' },
  { value: 'ROLE_CLINICAL_TRIAL_MANAGER', label: 'Clinical Trial Manager' },
  { value: 'ROLE_RESEARCH_SCIENTIST', label: 'Research Scientist' },
  { value: 'ROLE_INVESTIGATOR', label: 'Investigator' },
  { value: 'ROLE_LAB_TECHNICIAN', label: 'Lab Technician' },
  { value: 'ROLE_DATA_MANAGER', label: 'Data Manager' },
  { value: 'ROLE_REGULATORY_OFFICER', label: 'Regulatory Officer' },
];

export const ROLES_REQUIRING_HOME_SITE = ['ROLE_INVESTIGATOR', 'ROLE_LAB_TECHNICIAN'];

export const USER_STATUS_OPTIONS = [
  { value: 'ACTIVE', label: 'Active' },
  { value: 'PASSWORD_RESET_REQUIRED', label: 'Password Reset Required' },
  { value: 'LOCKED', label: 'Locked' },
];

export const roleLabel = (roleName) =>
  ROLE_OPTIONS.find((r) => r.value === roleName)?.label || roleName;
