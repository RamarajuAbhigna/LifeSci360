// Source file App.
import { Routes, Route, Navigate } from 'react-router-dom';
import ProtectedRoute from './components/security/ProtectedRoute';
import AppShell from './components/layout/AppShell';
import LandingPage from './pages/landing/LandingPage';
import LoginPage from './pages/auth/LoginPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';
import ChangePasswordPage from './pages/auth/ChangePasswordPage';
import DashboardPage from './pages/dashboard/DashboardPage';
import UserDashboard from './pages/users/UserDashboard';
import SitesDashboard from './pages/sites/SitesDashboard';
import ProtocolsDashboard from './pages/protocols/ProtocolsDashboard';
import ProtocolDetailPage from './pages/protocols/ProtocolDetailPage';
import ProtocolSamplesPage from './pages/protocols/ProtocolSamplesPage';
import ProtocolLabResultsPage from './pages/protocols/ProtocolLabResultsPage';
import PatientsDirectory from './pages/patients/PatientsDirectory';
import PatientDetailPage from './pages/patients/PatientDetailPage';
import PatientSamplesPage from './pages/patients/PatientSamplesPage';
import PatientLabResultsPage from './pages/patients/PatientLabResultsPage';
import VisitsDashboard from './pages/visits/VisitsDashboard';
import SamplesDashboard from './pages/samples/SamplesDashboard';
import LabResultsDashboard from './pages/lab-results/LabResultsDashboard';
import NotificationsCenter from './pages/notifications/NotificationsCenter';
import ComplianceDashboard from './pages/compliance/ComplianceDashboard';
import AuditLogsPage from './pages/audit-logs/AuditLogsPage';
import AnalyticsDashboard from './pages/analytics/AnalyticsDashboard';
import DeletedRecordsPage from './pages/admin/DeletedRecordsPage';
import NotFoundPage from './pages/NotFoundPage';
import { SITES_VIEW_ROLES } from './constants/protocol';
import { PATIENT_DIRECTORY_ROLES, PATIENT_DETAIL_ROLES } from './constants/patient';
import { VISIT_VIEW_ROLES } from './constants/visit';
import { SAMPLE_VIEW_ROLES } from './constants/sample';
import { LAB_RESULT_VIEW_ROLES } from './constants/labResult';
import { COMPLIANCE_VIEW_ROLES, AUDIT_LOG_VIEW_ROLES } from './constants/compliance';
import { ANALYTICS_VIEW_ROLES } from './constants/analytics';

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<LandingPage />} />
      <Route path="/signin" element={<LoginPage />} />
      <Route path="/login" element={<Navigate to="/signin" replace />} />
      <Route path="/forgot-password" element={<ForgotPasswordPage />} />

      <Route element={<ProtectedRoute />}>
        <Route path="/change-password" element={<ChangePasswordPage />} />

        <Route element={<AppShell />}>
          <Route path="/dashboard" element={<DashboardPage />} />
           <Route path="/protocols" element={<ProtocolsDashboard />} />
           <Route path="/protocols/:id" element={<ProtocolDetailPage />} />
           <Route path="/protocols/:id/samples" element={<ProtocolSamplesPage />} />
           <Route path="/protocols/:id/lab-results" element={<ProtocolLabResultsPage />} />

          <Route element={<ProtectedRoute allowedRoles={SITES_VIEW_ROLES} />}>
            <Route path="/sites" element={<SitesDashboard />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={PATIENT_DIRECTORY_ROLES} />}>
            <Route path="/patients" element={<PatientsDirectory />} />
          </Route>

            <Route element={<ProtectedRoute allowedRoles={PATIENT_DETAIL_ROLES} />}>
              <Route path="/patients/:id" element={<PatientDetailPage />} />
              <Route path="/patients/:id/samples" element={<PatientSamplesPage />} />
              <Route path="/patients/:id/lab-results" element={<PatientLabResultsPage />} />
            </Route>

          <Route element={<ProtectedRoute allowedRoles={VISIT_VIEW_ROLES} />}>
            <Route path="/visits" element={<VisitsDashboard />} />
          </Route>

           <Route element={<ProtectedRoute allowedRoles={SAMPLE_VIEW_ROLES} />}>
             <Route path="/samples" element={<SamplesDashboard />} />
           </Route>

           <Route element={<ProtectedRoute allowedRoles={LAB_RESULT_VIEW_ROLES} />}>
             <Route path="/lab-results" element={<LabResultsDashboard />} />
           </Route>

          <Route element={<ProtectedRoute allowedRoles={COMPLIANCE_VIEW_ROLES} />}>
            <Route path="/compliance" element={<ComplianceDashboard />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={AUDIT_LOG_VIEW_ROLES} />}>
            <Route path="/audit-logs" element={<AuditLogsPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={ANALYTICS_VIEW_ROLES} />}>
            <Route path="/analytics" element={<AnalyticsDashboard />} />
          </Route>

          <Route path="/notifications" element={<NotificationsCenter />} />

          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route path="/admin/users" element={<UserDashboard />} />
            <Route path="/admin/deleted-records" element={<DeletedRecordsPage />} />
          </Route>
        </Route>
      </Route>
      <Route path="*" element={<NotFoundPage />} />
    </Routes>
  );
}
