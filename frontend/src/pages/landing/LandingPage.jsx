// Public marketing landing page providing portal entry paths.
import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  FaFlask,
  FaNotesMedical,
  FaShieldAlt,
  FaTasks,
  FaMicroscope,
  FaStethoscope,
  FaVial,
  FaDatabase,
  FaBalanceScale,
} from 'react-icons/fa';
import { FiCheckCircle } from 'react-icons/fi';
import { useAuth } from '../../context/AuthContext';
import PublicNavbar from '../../components/layout/PublicNavbar';
import './LandingPage.css';

const FEATURES = [
  {
    icon: <FaNotesMedical />,
    title: 'Clinical Trials',
    description:
      'Track protocols, patient enrollment, and visit schedules across every active study site from a single, unified view.',
  },
  {
    icon: <FaFlask />,
    title: 'Lab Management',
    description:
      'Manage sample chain-of-custody and lab results with full traceability, from collection through final analysis.',
  },
  {
    icon: <FaShieldAlt />,
    title: 'Compliance',
    description:
      'Stay audit-ready with automated compliance reporting, issue tracking, and a complete regulatory audit trail.',
  },
];

const CAPABILITIES = [
  'Role-Based Access Control',
  'Audit-Ready Trail',
  'Real-Time Lab Tracking',
  'Multi-Site Support',
];

const ROLES = [
  { icon: <FaTasks />, title: 'Clinical Trial Manager', description: 'Oversee protocols and study progress end to end.' },
  { icon: <FaMicroscope />, title: 'Research Scientist', description: 'Analyze trial data and track key outcomes.' },
  { icon: <FaStethoscope />, title: 'Investigator', description: 'Manage patients and visits at your site.' },
  { icon: <FaVial />, title: 'Lab Technician', description: 'Log samples and results with full traceability.' },
  { icon: <FaDatabase />, title: 'Data Manager', description: 'Own data quality across every active study.' },
  { icon: <FaBalanceScale />, title: 'Regulatory Officer', description: 'Track compliance and resolve audit issues.' },
];

export default function LandingPage() {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();

  useEffect(() => {
    if (isAuthenticated) {
      navigate('/dashboard', { replace: true });
    }
  }, [isAuthenticated, navigate]);

  const handlePrimaryCta = () => navigate(isAuthenticated ? '/dashboard' : '/signin');
  const scrollToFeatures = () =>
    document.getElementById('features')?.scrollIntoView({ behavior: 'smooth' });

  return (
    <div>
      <PublicNavbar />

      <header className="landing-hero">
        <div className="container text-center">
          <p className="hero-eyebrow mb-3 fade-in-up">Next-Gen Clinical Research</p>
          <h1 className="hero-title mx-auto mb-4 fade-in-up fade-in-up-delay-1">Welcome to LifeSci360</h1>
          <p className="hero-subtitle mx-auto mb-4 fade-in-up fade-in-up-delay-2">
            The unified platform for running clinical trials — patient enrollment, lab
            operations, and regulatory compliance, brought together in one secure workspace.
          </p>

          <div className="d-flex justify-content-center gap-3 flex-wrap mb-5 fade-in-up fade-in-up-delay-3">
            <button type="button" className="btn btn-primary btn-lg rounded-2 px-4" onClick={handlePrimaryCta}>
              {isAuthenticated ? 'Go to Dashboard' : 'Get Started'}
            </button>
            <button
              type="button"
              className="btn btn-lg rounded-2 px-4"
              style={{ border: '1px solid var(--lc-border)', color: 'var(--lc-text)' }}
              onClick={scrollToFeatures}
            >
              Explore Platform
            </button>
          </div>

          <div className="d-flex justify-content-center flex-wrap gap-2 fade-in-up fade-in-up-delay-3">
            {CAPABILITIES.map((label) => (
              <span key={label} className="capability-pill">
                <FiCheckCircle className="me-1" />
                {label}
              </span>
            ))}
          </div>
        </div>
      </header>

      <section id="features" className="container pb-6 mb-5">
        <div className="row g-4">
          {FEATURES.map((feature) => (
            <div className="col-12 col-md-4" key={feature.title}>
              <div className="glass-card feature-card">
                <div className="feature-icon mb-3">{feature.icon}</div>
                <h3 className="h5 mb-2">{feature.title}</h3>
                <p className="mb-0" style={{ color: 'var(--lc-text-muted)' }}>
                  {feature.description}
                </p>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="container pb-6 mb-5">
        <div className="text-center mb-4">
          <p className="hero-eyebrow mb-2">Built For Your Team</p>
          <h2 className="h3 mb-2">One platform, every role covered</h2>
          <p className="mx-auto" style={{ color: 'var(--lc-text-muted)', maxWidth: 560 }}>
            LifeSci360's role-based access keeps every team member focused on exactly what they
            need — nothing more, nothing less.
          </p>
        </div>
        <div className="row g-3">
          {ROLES.map((role) => (
            <div className="col-6 col-lg-4" key={role.title}>
              <div className="glass-surface role-card h-100 p-3 d-flex align-items-start gap-3">
                <div className="role-icon flex-shrink-0">{role.icon}</div>
                <div>
                  <h3 className="h6 mb-1">{role.title}</h3>
                  <p className="mb-0 small" style={{ color: 'var(--lc-text-muted)' }}>
                    {role.description}
                  </p>
                </div>
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className="container pb-6 mb-5">
        <div className="glass-card cta-banner text-center">
          <h2 className="h3 mb-2">Ready to accelerate your research?</h2>
          <p className="mb-4" style={{ color: 'var(--lc-text-muted)' }}>
            Sign in to your workspace and pick up right where your team left off.
          </p>
          <button type="button" className="btn btn-primary btn-lg rounded-2 px-4" onClick={handlePrimaryCta}>
            {isAuthenticated ? 'Go to Dashboard' : 'Sign In to LifeSci360'}
          </button>
        </div>
      </section>

      <footer className="landing-footer py-4">
        <div className="container d-flex justify-content-between flex-wrap gap-2">
          <span>&copy; {new Date().getFullYear()} LifeSci360. All rights reserved.</span>
          <span>Built for research teams that move fast, safely.</span>
        </div>
      </footer>
    </div>
  );
}
