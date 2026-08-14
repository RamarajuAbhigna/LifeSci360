// Core homepage layout wrapping appropriate dashboards depending on the user's role.
import { useAuth } from '../../context/AuthContext';
import { normalizeRole } from '../../utils/roles';
import InvestigatorOverviewPage from '../investigator/InvestigatorOverviewPage';
import AdminOverviewPage from '../admin/AdminOverviewPage';
import ClinicalTrialManagerOverviewPage from '../ctm/ClinicalTrialManagerOverviewPage';
import ResearchScientistOverviewPage from '../research-scientist/ResearchScientistOverviewPage';
import LabTechnicianOverviewPage from '../lab-technician/LabTechnicianOverviewPage';
import DataManagerOverviewPage from '../data-manager/DataManagerOverviewPage';
import RegulatoryOfficerOverviewPage from '../regulatory-officer/RegulatoryOfficerOverviewPage';

const ROLE_DASHBOARDS = {
  ADMIN: AdminOverviewPage,
  CLINICAL_TRIAL_MANAGER: ClinicalTrialManagerOverviewPage,
  RESEARCH_SCIENTIST: ResearchScientistOverviewPage,
  INVESTIGATOR: InvestigatorOverviewPage,
  LAB_TECHNICIAN: LabTechnicianOverviewPage,
  DATA_MANAGER: DataManagerOverviewPage,
  REGULATORY_OFFICER: RegulatoryOfficerOverviewPage,
};

export default function DashboardPage() {
  const { user } = useAuth();
  const RoleDashboard = ROLE_DASHBOARDS[normalizeRole(user?.roleName)];

  if (!RoleDashboard) {
    return (
      <div className="container py-5">
        <div className="glass-card">
          <h2 className="h4 mb-1">Welcome, {user?.firstName}</h2>
          <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>
            Role: <span className="text-mono">{normalizeRole(user?.roleName)}</span>
          </p>
        </div>
      </div>
    );
  }

  return <RoleDashboard />;
}
