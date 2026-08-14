// Backend role names always carry the "ROLE_" prefix (e.g. "ROLE_ADMIN").
// Accept callers passing either "ADMIN" or "ROLE_ADMIN" so route/component
// guards read naturally either way.
export const normalizeRole = (role = '') =>
  role.startsWith('ROLE_') ? role.slice(5) : role;

export const userHasRole = (userRoleName, allowedRoles = []) => {
  if (!allowedRoles.length) return true;
  const normalizedUserRole = normalizeRole(userRoleName);
  return allowedRoles.some((role) => normalizeRole(role) === normalizedUserRole);
};
