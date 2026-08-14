// Shared password complexity rule, mirroring the backend's PasswordPolicy (validation/PasswordPolicy.java).
export const PASSWORD_POLICY_REGEX = /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&#^()_+\-=]).{8,100}$/;

export const PASSWORD_POLICY_MESSAGE =
  'Password must be 8-100 characters long and include at least one uppercase letter, one lowercase letter, one digit, and one special character (@$!%*?&#^()_+-=).';

export const isPasswordCompliant = (password) => PASSWORD_POLICY_REGEX.test(password || '');
