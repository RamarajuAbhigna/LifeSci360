// Role-based authorization container component that conditionally renders children if authorized.
import { useAuth } from '../../context/AuthContext';
import { userHasRole } from '../../utils/roles';

// Component-level guard for hiding UI (e.g. an Admin nav link) rather than
// blocking navigation. Usage: <HasRole roles={['ADMIN']}><Link .../></HasRole>
export default function HasRole({ roles = [], children }) {
  const { user } = useAuth();
  if (!userHasRole(user?.roleName, roles)) return null;
  return children;
}
