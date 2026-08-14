import fs from 'fs';
import path from 'path';

const srcDir = path.resolve('src');

function walk(dir, callback) {
  const files = fs.readdirSync(dir);
  for (const file of files) {
    const fullPath = path.join(dir, file);
    const stat = fs.statSync(fullPath);
    if (stat.isDirectory()) {
      walk(fullPath, callback);
    } else {
      callback(fullPath);
    }
  }
}

const fileSummaries = {
  // api
  'api/authService.js': 'API service client for user authentication, token refresh, and password recovery.',
  'api/axios.js': 'Axios HTTP client configuration with request/response interceptors for JWT auth and errors.',
  'api/notificationService.js': 'API service client for fetching, marking, and deleting system and user notifications.',
  'api/patientService.js': 'API service client for registering, searching, and managing clinical trial patient records.',
  'api/protocolService.js': 'API service client for managing clinical trial protocols, workflow steps, documents, and site allocations.',
  'api/sampleService.js': 'API service client for biospecimen sample registration, retrieval, and status updates.',
  'api/siteService.js': 'API service client for clinical site creation, overview updates, and investigator allocations.',
  'api/userService.js': 'API service client for user accounts registration, listing, editing, and status management.',
  'api/visitService.js': 'API service client for scheduling, updating, and tracking clinical patient visits.',

  // components
  'components/layout/Navbar.jsx': 'Navbar layout component displaying user profile details and page header navigation.',
  'components/layout/NotificationBell.jsx': 'Notification bell header component displaying real-time system alerts dropdown.',
  'components/layout/Sidebar.jsx': 'Sidebar layout component displaying primary navigation sidebar links based on user role authorization.',
  'components/security/HasRole.jsx': 'Role-based authorization container component that conditionally renders children if authorized.',
  'components/ui/Modal.jsx': 'Generic reusable backdrop-based modal wrapper component for forms and alert dialogs.',
  'components/ui/Pagination.jsx': 'Generic reusable pagination controls component for paginated table navigation.',
  'components/ui/PasswordField.jsx': 'Input field component providing toggleable password visibility (show/hide text).',
  'components/ui/StatusBadge.jsx': 'Badge component providing custom status-dependent visual highlight and status translation labels.',

  // constants
  'constants/labResult.js': 'Constants, options, and tones for laboratory result test types and severity categories.',
  'constants/patient.js': 'Constants, options, and status tones for patient registries and demographics.',
  'constants/protocol.js': 'Constants, phases, options, and status tones for clinical trial protocols.',
  'constants/roles.js': 'Constants, role descriptors, home-site requirements, and mapping labels for authorization roles.',
  'constants/sample.js': 'Constants, sample status options, and visual tones for biospecimen samples.',
  'constants/visit.js': 'Constants, schedule status options, and tone settings for clinical visits.',

  // context
  'context/AuthContext.jsx': 'React Context Provider managing active user authentication states, logins, and logouts.',

  // utils
  'utils/errors.js': 'Utility helper to parse and format backend error messages for user-friendly UI display.',
  'utils/roles.js': 'Utility helper methods to check, label, and map user authorization roles.',

  // pages
  'pages/NotFoundPage.jsx': 'Page view to display a 404 Route Not Found warning to the user.',
  'pages/audit-logs/AuditLogsPage.jsx': 'Page dashboard displaying system audit log trails for oversight users.',
  'pages/auth/AuthLayout.jsx': 'Shared visual layout card wrapper for authentication pages.',
  'pages/auth/ChangePasswordPage.jsx': 'Page form allowing logged-in users to update their profile passwords.',
  'pages/auth/ForgotPasswordPage.jsx': 'Multi-step password recovery flow page (email request, OTP verify, password reset).',
  'pages/auth/LoginPage.jsx': 'Primary login page form to authenticate users into the application.',
  'pages/compliance/ComplianceDashboard.jsx': 'Oversight dashboard displaying protocol regulatory metrics and compliance files count.',
  'pages/ctm/ClinicalTrialManagerOverviewPage.jsx': 'Clinical Trial Manager dashboard offering CTM-specific metrics and shortcuts.',
  'pages/dashboard/DashboardPage.jsx': 'Core homepage layout wrapping appropriate dashboards depending on the user\'s role.',
  'pages/data-manager/DataManagerOverviewPage.jsx': 'Data Manager dashboard offering data oversight metrics and shortcuts.',
  'pages/investigator/InvestigatorOverviewPage.jsx': 'Investigator dashboard showing patient care stats and access scopes.',
  'pages/lab-results/LabResultsDashboard.jsx': 'Dashboard list to search, filter, approve, and record laboratory test results.',
  'pages/lab-results/components/RecordLabResultModal.jsx': 'Modal dialog form for recording a lab result linked to a sample.',
  'pages/lab-results/components/ReviewLabResultModal.jsx': 'Modal dialog form for CTM or Research Scientist to review and approve lab results.',
  'pages/lab-technician/LabTechnicianOverviewPage.jsx': 'Lab Technician dashboard showing assigned site stats and actions.',
  'pages/landing/LandingPage.jsx': 'Public marketing landing page providing portal entry paths.',
  'pages/notifications/NotificationsCenter.jsx': 'Page center to search, filter, mark, and delete system and user notifications.',
  'pages/patients/PatientsDirectory.jsx': 'Directory page to display, register, search, and delete clinical trial patient records.',
  'pages/patients/PatientDetailPage.jsx': 'Detail view of patient profile including visits history, biospecimen samples, and demographics.',
  'pages/patients/components/ChangeStatusModal.jsx': 'Modal dialog form to update patient status.',
  'pages/patients/components/DeletePatientConfirmModal.jsx': 'Modal dialog to confirm removal of a patient.',
  'pages/patients/components/EditPatientModal.jsx': 'Modal dialog form to update patient demographic records.',
  'pages/patients/components/RegisterPatientModal.jsx': 'Modal dialog form to enroll a new patient in a clinical trial.',
  'pages/protocols/ProtocolsDashboard.jsx': 'Dashboard to display, register, search, and delete clinical trial protocols.',
  'pages/protocols/ProtocolDetailPage.jsx': 'Detail tabbed view of protocol including steps, sites allocations, and documents.',
  'pages/protocols/components/AssignSiteModal.jsx': 'Modal form to allocate a clinical site and investigator to a protocol.',
  'pages/protocols/components/CreateProtocolModal.jsx': 'Modal form to create a new clinical protocol draft.',
  'pages/protocols/components/DocumentsTab.jsx': 'Tab component inside protocol details displaying uploaded documents.',
  'pages/protocols/components/EditProtocolModal.jsx': 'Modal form to edit protocol header parameters.',
  'pages/protocols/components/OverviewTab.jsx': 'Tab component inside protocol details showing protocol metadata summaries.',
  'pages/protocols/components/SitesTab.jsx': 'Tab component displaying assigned sites for the protocol.',
  'pages/protocols/components/StepFields.jsx': 'Reusable fields component for editing a protocol step.',
  'pages/protocols/components/StepFormModal.jsx': 'Modal form to create or edit a protocol step parameter.',
  'pages/protocols/components/StepsTab.jsx': 'Tab component displaying list of protocol workflow steps.',
  'pages/protocols/components/UploadDocumentModal.jsx': 'Modal form to upload and version control protocol document attachments.',
  'pages/regulatory-officer/RegulatoryOfficerOverviewPage.jsx': 'Regulatory Officer dashboard displaying overview compliance metrics.',
  'pages/research-scientist/ResearchScientistOverviewPage.jsx': 'Research Scientist dashboard displaying oversight metrics and quick links.',
  'pages/samples/SamplesDashboard.jsx': 'Dashboard to search, filter, and track biospecimen samples.',
  'pages/samples/components/RegisterSampleModal.jsx': 'Modal form for registering a clinical trial biospecimen sample with auto-population of protocols.',
  'pages/samples/components/SampleDetailsModal.jsx': 'Modal dialog showing biospecimen details, collections, and linked results.',
  'pages/samples/components/UpdateSampleStatusModal.jsx': 'Modal dialog form for updating a sample status.',
  'pages/sites/SitesDashboard.jsx': 'Dashboard displaying registered clinical trial sites.',
  'pages/sites/components/DeleteSiteConfirmModal.jsx': 'Modal dialog to confirm site removal.',
  'pages/sites/components/SiteFormModal.jsx': 'Modal dialog form to create or update clinical site records.',
  'pages/users/UserDashboard.jsx': 'Admin user management dashboard to search, register, reset, and delete user profiles.',
  'pages/users/components/DeleteUserConfirmModal.jsx': 'Modal dialog to confirm user deletion.',
  'pages/users/components/EditUserModal.jsx': 'Modal dialog form to update user account details.',
  'pages/users/components/RegisterUserModal.jsx': 'Modal dialog form to register new user accounts.',
  'pages/visits/VisitsDashboard.jsx': 'Dashboard list to search, schedule, update, and delete patient visits.',
  'pages/visits/components/ScheduleVisitModal.jsx': 'Modal dialog form to schedule a clinical trial patient visit.',
  'pages/visits/components/UpdateVisitStatusModal.jsx': 'Modal dialog form to update visit scheduled date or record termination.',
  'pages/visits/components/VisitDetailsModal.jsx': 'Modal dialog showing scheduled visit details.',
};

walk(srcDir, (filePath) => {
  const ext = path.extname(filePath);
  if (ext !== '.js' && ext !== '.jsx') return;

  const relativePath = path.relative(srcDir, filePath).replace(/\\/g, '/');
  let summary = '';
  
  if (fileSummaries[relativePath]) {
    summary = fileSummaries[relativePath];
  } else {
    const base = path.basename(filePath, ext);
    if (base.endsWith('Modal')) {
      summary = `Modal dialog component for ${base.replace(/Modal$/, '')}.`;
    } else if (base.endsWith('Page') || base.endsWith('Dashboard')) {
      summary = `Page view component for ${base}.`;
    } else if (relativePath.startsWith('api/')) {
      summary = `API client service client wrapper for ${base}.`;
    } else if (relativePath.startsWith('components/')) {
      summary = `Shared UI component ${base}.`;
    } else {
      summary = `Source file ${base}.`;
    }
  }

  const content = fs.readFileSync(filePath, 'utf8');
  if (content.startsWith('//') || content.startsWith('/*')) {
    return;
  }
  
  const updatedContent = `// ${summary}\n${content}`;
  fs.writeFileSync(filePath, updatedContent, 'utf8');
  console.log(`Added comment to ${relativePath}`);
});

console.log('Successfully completed adding summary comments to all source files.');
