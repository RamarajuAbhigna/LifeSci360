package com.lifesci360.config;

import com.lifesci360.constant.LabResultStatus;
import com.lifesci360.constant.NotificationCategory;
import com.lifesci360.constant.NotificationPriority;
import com.lifesci360.constant.NotificationStatus;
import com.lifesci360.constant.PatientStatus;
import com.lifesci360.constant.ProtocolStatus;
import com.lifesci360.constant.RoleName;
import com.lifesci360.constant.SampleStatus;
import com.lifesci360.constant.Severity;
import com.lifesci360.constant.SiteStatus;
import com.lifesci360.constant.UserStatus;
import com.lifesci360.constant.VisitStatus;
import com.lifesci360.model.LabResult;
import com.lifesci360.model.Notification;
import com.lifesci360.model.NotificationRecipient;
import com.lifesci360.model.Patient;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.ProtocolStep;
import com.lifesci360.model.Role;
import com.lifesci360.model.Sample;
import com.lifesci360.model.Site;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.model.User;
import com.lifesci360.model.Visit;
import com.lifesci360.repository.LabResultRepository;
import com.lifesci360.repository.NotificationRecipientRepository;
import com.lifesci360.repository.NotificationRepository;
import com.lifesci360.repository.PatientRepository;
import com.lifesci360.repository.ProtocolRepository;
import com.lifesci360.repository.RoleRepository;
import com.lifesci360.repository.SampleRepository;
import com.lifesci360.repository.SiteAllocationRepository;
import com.lifesci360.repository.SiteRepository;
import com.lifesci360.repository.UserRepository;
import com.lifesci360.repository.VisitRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * DataInitializer - Rich clinical research seed data.
 *
 * Seeds:
 *   - 10 users across all platform roles
 *   - 4 clinical sites across India
 *   - 3 active clinical protocols (Phase I, II, III)
 *   - 14 patients across protocols and statuses
 *   - 12 biospecimen samples spanning the collection pipeline
 *   - 9 lab results (NORMAL, HIGH, CRITICAL; PENDING / APPROVED / REJECTED)
 *   - 20 patient visits (SCHEDULED, COMPLETED, MISSED)
 *   - 6 platform notifications (LABORATORY, PROTOCOL, SAMPLE, COMPLIANCE)
 *
 * All records are idempotent - re-running will NOT create duplicates.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository               userRepository;
    private final RoleRepository               roleRepository;
    private final ProtocolRepository           protocolRepository;
    private final SiteRepository               siteRepository;
    private final SiteAllocationRepository     siteAllocationRepository;
    private final PatientRepository            patientRepository;
    private final SampleRepository             sampleRepository;
    private final LabResultRepository          labResultRepository;
    private final VisitRepository              visitRepository;
    private final NotificationRepository       notificationRepository;
    private final NotificationRecipientRepository notificationRecipientRepository;
    private final PasswordEncoder              passwordEncoder;
    private final org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    public DataInitializer(UserRepository userRepository, RoleRepository roleRepository,
                           ProtocolRepository protocolRepository, SiteRepository siteRepository,
                           SiteAllocationRepository siteAllocationRepository,
                           PatientRepository patientRepository, SampleRepository sampleRepository,
                           LabResultRepository labResultRepository, VisitRepository visitRepository,
                           NotificationRepository notificationRepository,
                           NotificationRecipientRepository notificationRecipientRepository,
                           PasswordEncoder passwordEncoder,
                           org.springframework.jdbc.core.JdbcTemplate jdbcTemplate) {
        this.userRepository                  = userRepository;
        this.roleRepository                  = roleRepository;
        this.protocolRepository              = protocolRepository;
        this.siteRepository                  = siteRepository;
        this.siteAllocationRepository        = siteAllocationRepository;
        this.patientRepository               = patientRepository;
        this.sampleRepository                = sampleRepository;
        this.labResultRepository             = labResultRepository;
        this.visitRepository                 = visitRepository;
        this.notificationRepository          = notificationRepository;
        this.notificationRecipientRepository = notificationRecipientRepository;
        this.passwordEncoder                 = passwordEncoder;
        this.jdbcTemplate                    = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        normalizeCollations();
        log.info("=== LifeSci360 DataInitializer: seeding rich clinical workspace ===");

        try {
            jdbcTemplate.execute("UPDATE protocol p JOIN user u ON p.created_by = u.userid SET p.created_by = u.username");
            log.info("Successfully normalized protocol created_by fields from User ID to Username.");
        } catch (Exception e) {
            log.warn("Could not normalize protocol created_by fields: {}", e.getMessage());
        }

        // ── 1. Users ──────────────────────────────────────────────────────────
        String pwd = passwordEncoder.encode("lifesci@123");
        User admin  = seedUser("admin",         "admin@lifesci360.com",         pwd, "Admin",  "System",   "9000000001", RoleName.ROLE_ADMIN,                  null);
        User diya   = seedUser("diya.patel",    "diya.patel@lifesci360.com",    pwd, "Diya",   "Patel",    "9000000002", RoleName.ROLE_CLINICAL_TRIAL_MANAGER, null);
        User vivaan = seedUser("vivaan.iyer",   "vivaan.iyer@lifesci360.com",   pwd, "Vivaan", "Iyer",     "9000000003", RoleName.ROLE_RESEARCH_SCIENTIST,     null);
        User arjun  = seedUser("arjun.nair",    "arjun.nair@lifesci360.com",    pwd, "Arjun",  "Nair",     "9000000004", RoleName.ROLE_LAB_TECHNICIAN,         null);
        User isha   = seedUser("isha.kulkarni", "isha.kulkarni@lifesci360.com", pwd, "Isha",   "Kulkarni", "9000000005", RoleName.ROLE_DATA_MANAGER,           null);
        User sai    = seedUser("sai.verma",     "sai.verma@lifesci360.com",     pwd, "Sai",    "Verma",    "9000000006", RoleName.ROLE_REGULATORY_OFFICER,     null);

        // ── 2. Clinical Sites ─────────────────────────────────────────────────
        Site apolloHyd = seedSite("Apollo Hospitals",    "Hyderabad");
        Site aiimsDel  = seedSite("AIIMS New Delhi",     "New Delhi");
        Site tataKol   = seedSite("Tata Medical Center", "Kolkata");
        Site fortisChd = seedSite("Fortis Healthcare",   "Chandigarh");

        // ── 3. Investigators (site-bound) ──────────────────────────────────────
        User ananya = seedUser("ananya.joshi",  "ananya.joshi@lifesci360.com",  pwd, "Ananya", "Joshi",    "9000000007", RoleName.ROLE_INVESTIGATOR, apolloHyd);
        User abhi   = seedUser("abhi.ramaraju", "abhi.ramaraju@lifesci360.com", pwd, "Abhi",   "Ramaraju", "9000000008", RoleName.ROLE_INVESTIGATOR, apolloHyd);
        User meera  = seedUser("meera.sharma",  "meera.sharma@lifesci360.com",  pwd, "Meera",  "Sharma",   "9000000009", RoleName.ROLE_INVESTIGATOR, aiimsDel);
        User rajan  = seedUser("rajan.pillai",  "rajan.pillai@lifesci360.com",  pwd, "Rajan",  "Pillai",   "9000000010", RoleName.ROLE_INVESTIGATOR, tataKol);

        // ── 4. Site Allocations ───────────────────────────────────────────────
        SiteAllocation saAnanya = seedAllocation(apolloHyd, ananya);
        SiteAllocation saAbhi   = seedAllocation(apolloHyd, abhi);
        SiteAllocation saMeera  = seedAllocation(aiimsDel,  meera);
        SiteAllocation saRajan  = seedAllocation(tataKol,   rajan);

        // ── 5. Protocols ──────────────────────────────────────────────────────
        String sciId = vivaan.getUsername();

        Protocol p1 = seedProtocol(
            "ONCO-HCC-PhaseI: Safety Study of LS-102 in Hepatocellular Carcinoma",
            "PHASE_I", "LS102-HCC-P1-2024", sciId,
            LocalDate.now().minusMonths(9), LocalDate.now().plusMonths(15),
            "To evaluate the safety, tolerability, and pharmacokinetics of escalating doses of LS-102 in patients with advanced hepatocellular carcinoma (HCC) who have failed prior sorafenib therapy.",
            "Adults 18-75 years; confirmed HCC by histology or imaging; Child-Pugh A or B7; ECOG performance status 0-2; adequate hepatic, renal, and hematologic function.",
            "Prior LS-102 exposure; active autoimmune disease requiring systemic treatment; uncontrolled hepatic encephalopathy; Child-Pugh C; HBV/HCV with viral load greater than 500 IU/mL.",
            List.of(
                step(1, "Screening Visit",     -14, "Complete eligibility assessment, informed consent, baseline labs.", true, "COMPLETE_BLOOD_COUNT", "Blood"),
                step(2, "Day 1 Dosing",          1, "First drug administration, PK sampling at 0, 1, 2, 4, 8, 12 h.", true, "LIVER_FUNCTION_TEST", "Blood"),
                step(3, "Day 8 Safety Review",   8, "Adverse event assessment, dose-limiting toxicity evaluation.", false, null, null),
                step(4, "Day 15 Lab Panel",     15, "Full haematology, biochemistry, tumour markers (AFP) measurement.", true, "COMPREHENSIVE_METABOLIC_PANEL", "Blood"),
                step(5, "Day 29 Efficacy CT",   29, "CT scan for tumour response per mRECIST criteria.", false, null, null)
            ));

        Protocol p2 = seedProtocol(
            "CARDIO-HF-PhaseII: Efficacy of LS-245 in Chronic Heart Failure",
            "PHASE_II", "LS245-CHF-P2-2024", sciId,
            LocalDate.now().minusMonths(5), LocalDate.now().plusMonths(19),
            "Randomised, double-blind, placebo-controlled study assessing efficacy of LS-245 in reducing hospitalisation rates and improving NYHA functional class in patients with HFrEF (LVEF below 40%).",
            "Age 18-80 years; NYHA Class II-III; LVEF below 40% by echocardiography within 6 months; on stable guideline-directed medical therapy for at least 3 months.",
            "Severe renal impairment (eGFR below 30); systolic BP below 90 mmHg; history of angioedema; pregnancy or lactation; hyperkalaemia above 5.5 mmol/L.",
            List.of(
                step(1, "Baseline Screening",  -7,  "Physical examination, 12-lead ECG, 6MWT, NT-proBNP assay.", true, "COMPLETE_BLOOD_COUNT", "Blood"),
                step(2, "Randomisation Day",    1,  "Study drug dispensing, baseline echocardiography, quality-of-life form.", true, "LIPID_PANEL", "Blood"),
                step(3, "Week 4 Review",       28,  "BP monitoring, adverse event check, renal function panel.", true, "COMPREHENSIVE_METABOLIC_PANEL", "Blood"),
                step(4, "Week 12 Primary",     84,  "Primary endpoint assessment - LVEF, 6MWT, NT-proBNP.", true, "LIVER_FUNCTION_TEST", "Blood"),
                step(5, "Week 24 Close-out",  168,  "Final efficacy and safety assessment, study drug cessation.", false, null, null)
            ));

        Protocol p3 = seedProtocol(
            "DIAB-T2-PhaseIII: LS-360 vs Metformin in Newly Diagnosed T2DM",
            "PHASE_III", "LS360-T2DM-P3-2025", sciId,
            LocalDate.now().minusMonths(2), LocalDate.now().plusMonths(22),
            "Multicentre, open-label, active-controlled trial comparing glycaemic control (HbA1c reduction at 26 weeks) of LS-360 versus standard metformin therapy in adults newly diagnosed with type 2 diabetes mellitus.",
            "Adults 30-70 years; newly diagnosed T2DM (HbA1c 7.0-10.0%); BMI 22-40; no prior antidiabetic pharmacotherapy; eGFR at least 60 mL/min/1.73m2.",
            "Type 1 DM or LADA; severe renal or hepatic impairment; ongoing insulin therapy; history of pancreatitis; current or planned pregnancy; active malignancy.",
            List.of(
                step(1, "Enrolment Screening", -14, "HbA1c, fasting glucose, lipid panel, renal function baseline.", true, "HEMOGLOBIN_A1C", "Blood"),
                step(2, "Week 0 Randomisation",  1, "Drug assignment, patient education, blood pressure and weight.", true, "COMPLETE_BLOOD_COUNT", "Blood"),
                step(3, "Week 4 Check-in",      28, "FPG diary review, tolerability assessment.", true, "COMPREHENSIVE_METABOLIC_PANEL", "Blood"),
                step(4, "Week 13 Midpoint",     91, "HbA1c, lipids, body weight, 3-day dietary recall.", true, "HEMOGLOBIN_A1C", "Blood"),
                step(5, "Week 26 Primary",     182, "Primary endpoint: HbA1c; SMPG log review; patient satisfaction survey.", true, "HEMOGLOBIN_A1C", "Blood")
            ));

        // ── 6. Assign Allocations to Protocols ────────────────────────────────
        assignAllocation(p1, saAnanya); assignAllocation(p1, saMeera);
        assignAllocation(p2, saAbhi);   assignAllocation(p2, saRajan);
        assignAllocation(p3, saAnanya); assignAllocation(p3, saMeera); assignAllocation(p3, saRajan);

        // ── 7. Patients ────────────────────────────────────────────────────────
        Patient priya   = seedPatient("Priya Rajan",       LocalDate.of(1971,  4, 12), "FEMALE", "priya.rajan@email.com",       "9811000001", PatientStatus.ACTIVE,    p1, "ananya.joshi");
        Patient suresh  = seedPatient("Suresh Nambiar",    LocalDate.of(1965,  9, 23), "MALE",   "suresh.nambiar@email.com",    "9811000002", PatientStatus.ACTIVE,    p1, "ananya.joshi");
        Patient lakshmi = seedPatient("Lakshmi Pillai",    LocalDate.of(1968,  2,  7), "FEMALE", "lakshmi.pillai@email.com",    "9811000003", PatientStatus.COMPLETED, p1, "meera.sharma");
        Patient farooq  = seedPatient("Farooq Ahmed",      LocalDate.of(1959, 11, 15), "MALE",   "farooq.ahmed@email.com",      "9811000004", PatientStatus.WITHDRAWN, p1, "meera.sharma");
        Patient ravi    = seedPatient("Ravi Shankar",      LocalDate.of(1958,  6, 30), "MALE",   "ravi.shankar@email.com",      "9822000001", PatientStatus.ACTIVE,    p2, "abhi.ramaraju");
        Patient sunita  = seedPatient("Sunita Desai",      LocalDate.of(1962,  3, 18), "FEMALE", "sunita.desai@email.com",      "9822000002", PatientStatus.ACTIVE,    p2, "abhi.ramaraju");
        Patient prakash = seedPatient("Prakash Bose",      LocalDate.of(1955,  8,  5), "MALE",   "prakash.bose@email.com",      "9822000003", PatientStatus.ACTIVE,    p2, "rajan.pillai");
        Patient kavitha = seedPatient("Kavitha Menon",     LocalDate.of(1970, 12, 22), "FEMALE", "kavitha.menon@email.com",     "9822000004", PatientStatus.SCREENING, p2, "rajan.pillai");
        Patient aryan   = seedPatient("Aryan Mehta",       LocalDate.of(1984,  7, 14), "MALE",   "aryan.mehta@email.com",       "9833000001", PatientStatus.ACTIVE,    p3, "ananya.joshi");
        Patient deepika = seedPatient("Deepika Chaudhary", LocalDate.of(1979,  1,  9), "FEMALE", "deepika.chaudhary@email.com", "9833000002", PatientStatus.ACTIVE,    p3, "ananya.joshi");
        Patient vikram  = seedPatient("Vikram Singh",      LocalDate.of(1988,  5, 25), "MALE",   "vikram.singh@email.com",      "9833000003", PatientStatus.ACTIVE,    p3, "meera.sharma");
        Patient nalini  = seedPatient("Nalini Iyer",       LocalDate.of(1976, 10,  3), "FEMALE", "nalini.iyer@email.com",       "9833000004", PatientStatus.ACTIVE,    p3, "meera.sharma");
        Patient bharat  = seedPatient("Bharat Kumar",      LocalDate.of(1991,  3, 17), "MALE",   "bharat.kumar@email.com",      "9833000005", PatientStatus.ENROLLED,  p3, "rajan.pillai");
        Patient swetha  = seedPatient("Swetha Reddy",      LocalDate.of(1983,  8, 28), "FEMALE", "swetha.reddy@email.com",      "9833000006", PatientStatus.SCREENING, p3, "rajan.pillai");

        // ── 8. Samples ─────────────────────────────────────────────────────────
        Sample s1  = seedSample(p1, priya,   apolloHyd, "Blood",  "COMPLETE_BLOOD_COUNT",         SampleStatus.ANALYZED,   "ananya.joshi",  LocalDate.now().minusDays(18));
        Sample s2  = seedSample(p1, suresh,  apolloHyd, "Blood",  "LIVER_FUNCTION_TEST",           SampleStatus.ANALYZED,   "ananya.joshi",  LocalDate.now().minusDays(14));
        Sample s3  = seedSample(p1, lakshmi, aiimsDel,  "Blood",  "COMPREHENSIVE_METABOLIC_PANEL", SampleStatus.COLLECTED,  "meera.sharma",  LocalDate.now().minusDays(5));
        Sample s4  = seedSample(p1, suresh,  apolloHyd, "Tissue", "LIVER_FUNCTION_TEST",           SampleStatus.PROCESSING, "ananya.joshi",  LocalDate.now().minusDays(3));
        Sample s5  = seedSample(p2, ravi,    apolloHyd, "Blood",  "LIPID_PANEL",                   SampleStatus.ANALYZED,   "abhi.ramaraju", LocalDate.now().minusDays(22));
        Sample s6  = seedSample(p2, sunita,  apolloHyd, "Blood",  "COMPLETE_BLOOD_COUNT",           SampleStatus.ANALYZED,   "abhi.ramaraju", LocalDate.now().minusDays(20));
        Sample s7  = seedSample(p2, prakash, tataKol,   "Blood",  "COMPREHENSIVE_METABOLIC_PANEL",  SampleStatus.COLLECTED,  "rajan.pillai",  LocalDate.now().minusDays(4));
        Sample s8  = seedSample(p2, kavitha, tataKol,   "Blood",  "COMPLETE_BLOOD_COUNT",            SampleStatus.REQUESTED,  "rajan.pillai",  null);
        Sample s9  = seedSample(p3, aryan,   apolloHyd, "Blood",  "HEMOGLOBIN_A1C",                 SampleStatus.ANALYZED,   "ananya.joshi",  LocalDate.now().minusDays(10));
        Sample s10 = seedSample(p3, deepika, apolloHyd, "Blood",  "COMPLETE_BLOOD_COUNT",            SampleStatus.ANALYZED,   "ananya.joshi",  LocalDate.now().minusDays(10));
        Sample s11 = seedSample(p3, vikram,  aiimsDel,  "Blood",  "HEMOGLOBIN_A1C",                 SampleStatus.PROCESSING, "meera.sharma",  LocalDate.now().minusDays(2));
        Sample s12 = seedSample(p3, nalini,  aiimsDel,  "Blood",  "HEMOGLOBIN_A1C",                 SampleStatus.REQUESTED,  "meera.sharma",  null);

        // ── 9. Lab Results ─────────────────────────────────────────────────────
        seedLabResult(s1,  "COMPLETE_BLOOD_COUNT", "6.2 g/dL",                           Severity.CRITICAL, LabResultStatus.APPROVED, "Severe anaemia. Hb 6.2 g/dL (ref 12-16). Immediate transfusion consult initiated. Dose hold of LS-102 recommended pending haematology review.");
        seedLabResult(s2,  "LIVER_FUNCTION_TEST",  "ALT 168 U/L",                        Severity.ABNORMAL, LabResultStatus.APPROVED, "Moderate hepatotoxicity. ALT 168 U/L (ref below 56). Potential DILI Grade 2. Liver panel repeat in 7 days; dose de-escalation considered.");
        seedLabResult(s5,  "LIPID_PANEL",          "LDL 142 mg/dL; TG 210 mg/dL",        Severity.ABNORMAL, LabResultStatus.APPROVED, "Dyslipidaemia noted. LDL borderline high; triglycerides elevated. Dietary counselling provided. Statin initiation discussed with PI.");
        seedLabResult(s6,  "COMPLETE_BLOOD_COUNT", "Hb 11.1 g/dL; Plt 98K",              Severity.ABNORMAL, LabResultStatus.APPROVED, "Mild anaemia and mild thrombocytopaenia. Likely disease-related. Watchful monitoring every 4 weeks. No transfusion required at this time.");
        seedLabResult(s9,  "HEMOGLOBIN_A1C",       "HbA1c 9.4%",                          Severity.ABNORMAL, LabResultStatus.APPROVED, "Poor glycaemic control at baseline (HbA1c 9.4%). Patient to commence LS-360 Arm A per randomisation. Target HbA1c below 7% at Week 26.");
        seedLabResult(s10, "COMPLETE_BLOOD_COUNT", "Hb 13.8 g/dL; WBC 7.2K; Plt 245K",  Severity.NORMAL,   LabResultStatus.APPROVED, "CBC within normal limits. No haematological contraindication to study participation.");
        seedLabResult(s5,  "LIPID_PANEL",          "LDL 168 mg/dL; TG 255 mg/dL",        Severity.CRITICAL, LabResultStatus.PENDING,  "Marked hyperlipidaemia on Week 12 assessment. LDL critically elevated. Urgent PI review requested.");
        seedLabResult(s6,  "COMPLETE_BLOOD_COUNT", "HAEMOLYSED SAMPLE",                   Severity.NORMAL,   LabResultStatus.REJECTED, "Sample haemolysed on transit. Result invalid. Repeat sample collection scheduled within 48 hours.");
        seedLabResult(s1,  "LIVER_FUNCTION_TEST",  "ALT 94 U/L; AST 78 U/L",             Severity.ABNORMAL, LabResultStatus.PENDING,  "Persistent hepatic enzyme elevation at Day 29 follow-up. Awaiting research scientist review for dose decision.");

        // ── 10. Visits ─────────────────────────────────────────────────────────
        seedVisit(priya,   p1, "Screening Visit",       LocalDate.now().minusDays(65), VisitStatus.COMPLETED, "All inclusion criteria met. Baseline CBC collected. Informed consent signed.");
        seedVisit(priya,   p1, "Day 1 Dosing",          LocalDate.now().minusDays(50), VisitStatus.COMPLETED, "LS-102 100mg administered. PK samples taken at 0, 1, 2, 4, 8h. No immediate AEs.");
        seedVisit(priya,   p1, "Day 8 Safety Review",   LocalDate.now().minusDays(43), VisitStatus.COMPLETED, "Grade 1 nausea reported. No dose-limiting toxicity. Continue at current dose.");
        seedVisit(priya,   p1, "Day 15 Lab Panel",      LocalDate.now().minusDays(35), VisitStatus.COMPLETED, "CBC critical - Hb 6.2 g/dL. Haematology consulted. Dose hold initiated per protocol.");
        seedVisit(suresh,  p1, "Screening Visit",       LocalDate.now().minusDays(60), VisitStatus.COMPLETED, "Eligible. LFT mildly elevated at baseline. Noted in medical history.");
        seedVisit(suresh,  p1, "Day 1 Dosing",          LocalDate.now().minusDays(45), VisitStatus.COMPLETED, "LS-102 administered. Tolerated well. PK sampling complete.");
        seedVisit(farooq,  p1, "Screening Visit",       LocalDate.now().minusDays(72), VisitStatus.COMPLETED, "Completed eligibility workup.");
        seedVisit(farooq,  p1, "Day 1 Dosing",          LocalDate.now().minusDays(60), VisitStatus.MISSED,    "Patient did not attend. Withdrawal process initiated per ICF.");
        seedVisit(ravi,    p2, "Baseline Screening",    LocalDate.now().minusDays(55), VisitStatus.COMPLETED, "LVEF 33%, NYHA Class III, NT-proBNP 2340 pg/mL. Eligible. Randomised to LS-245 arm.");
        seedVisit(ravi,    p2, "Week 4 Review",         LocalDate.now().minusDays(27), VisitStatus.COMPLETED, "BP 118/74. No fluid retention. Mild dizziness reported, resolved spontaneously.");
        seedVisit(sunita,  p2, "Baseline Screening",    LocalDate.now().minusDays(50), VisitStatus.COMPLETED, "LVEF 38%, NYHA Class II. Randomised to placebo arm.");
        seedVisit(prakash, p2, "Baseline Screening",    LocalDate.now().minusDays(40), VisitStatus.COMPLETED, "Eligible with LVEF 35%. NT-proBNP 1870 pg/mL.");
        seedVisit(prakash, p2, "Week 4 Review",         LocalDate.now().minusDays(12), VisitStatus.SCHEDULED, null);
        seedVisit(aryan,   p3, "Enrolment Screening",   LocalDate.now().minusDays(38), VisitStatus.COMPLETED, "HbA1c 9.4%, FPG 188 mg/dL. Meets inclusion criteria. Consent obtained.");
        seedVisit(aryan,   p3, "Week 0 Randomisation",  LocalDate.now().minusDays(30), VisitStatus.COMPLETED, "Randomised to LS-360 Arm A. Drug dispensed. Dietary counselling session conducted.");
        seedVisit(deepika, p3, "Enrolment Screening",   LocalDate.now().minusDays(35), VisitStatus.COMPLETED, "HbA1c 8.1%, FPG 164 mg/dL. Eligible for study.");
        seedVisit(vikram,  p3, "Enrolment Screening",   LocalDate.now().minusDays(20), VisitStatus.COMPLETED, "HbA1c 7.8%. Randomised to metformin comparator arm.");
        seedVisit(bharat,  p3, "Enrolment Screening",   LocalDate.now().plusDays(5),   VisitStatus.SCHEDULED, null);
        seedVisit(swetha,  p3, "Enrolment Screening",   LocalDate.now().plusDays(10),  VisitStatus.SCHEDULED, null);

        // ── 11. Notifications ─────────────────────────────────────────────────
        seedNotification(
            "CRITICAL: Severe Anaemia in Patient Priya Rajan - Protocol LS102-HCC-P1",
            "Patient Priya Rajan (Apollo Hospitals, Protocol LS102-HCC-P1-2024) has a CRITICAL lab result: Hb 6.2 g/dL (ref 12-16 g/dL). Immediate transfusion consult required. LS-102 dose hold initiated. PI action required within 24 hours.",
            NotificationPriority.CRITICAL, NotificationCategory.LABORATORY,
            admin, List.of(diya, vivaan, ananya, arjun));

        seedNotification(
            "HIGH ALERT: Hepatotoxicity Signal in LS102-HCC-P1 - Suresh Nambiar",
            "ALT 168 U/L detected for patient Suresh Nambiar on Day 15 assessment (Protocol LS102-HCC-P1-2024). Meets Grade 2 DILI criteria per CTCAE v5.0. DSMB notification dispatched. Dose de-escalation under review.",
            NotificationPriority.HIGH, NotificationCategory.LABORATORY,
            admin, List.of(diya, vivaan, arjun, sai));

        seedNotification(
            "Protocol Milestone: CARDIO-HF-PhaseII - Week 4 Assessments Due",
            "Patients in the CARDIO-HF Phase II study (LS245-CHF-P2-2024) are due for Week 4 safety review. Investigators at Apollo Hospitals and Tata Medical Center are requested to schedule visits and update LifeSci360 by end of week.",
            NotificationPriority.MEDIUM, NotificationCategory.PROTOCOL,
            diya, List.of(abhi, rajan));

        seedNotification(
            "Sample Collection Reminder: 3 Samples in REQUESTED Status",
            "Three biospecimen samples remain in REQUESTED status for over 48 hours: S-Kavitha (CHF/Blood), S-Nalini (T2DM/Blood), S-Swetha (T2DM/Blood). Lab coordinators: please collect and log samples to prevent protocol deviation.",
            NotificationPriority.MEDIUM, NotificationCategory.SAMPLE,
            admin, List.of(arjun, rajan, meera));

        seedNotification(
            "Compliance Advisory: Missed Visit Flagged - Farooq Ahmed",
            "Patient Farooq Ahmed failed to attend the Day 1 Dosing visit on Protocol LS102-HCC-P1-2024. This is a protocol deviation. Patient has subsequently withdrawn consent. A deviation report must be filed within 5 business days.",
            NotificationPriority.HIGH, NotificationCategory.COMPLIANCE,
            admin, List.of(diya, sai, ananya, meera));

        seedNotification(
            "New Protocol Activated: LS360-T2DM-PhaseIII - All Sites Briefed",
            "Protocol LS-360 vs Metformin in T2DM (LS360-T2DM-P3-2025) is now ACTIVE. Target enrolment: 120 patients across 3 sites (Apollo, AIIMS, Tata). Site initiation visits complete. Investigators may begin screening today.",
            NotificationPriority.MEDIUM, NotificationCategory.PROTOCOL,
            vivaan, List.of(diya, ananya, meera, rajan, isha, sai));

        log.info("=== DataInitializer complete: 4 sites, 10 users, 3 protocols, 14 patients, 12 samples, 9 lab results, 20 visits, 6 notifications ===");
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    private void normalizeCollations() {
        log.info("Normalizing database collations...");
        try {
            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
            String dbName = jdbcTemplate.queryForObject("SELECT DATABASE()", String.class);
            if (dbName != null) {
                jdbcTemplate.execute("ALTER DATABASE `" + dbName + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                List<String> tables = jdbcTemplate.queryForList(
                    "SELECT table_name FROM information_schema.tables WHERE table_schema = DATABASE() AND table_type = 'BASE TABLE'",
                    String.class);
                for (String table : tables) {
                    try {
                        jdbcTemplate.execute("ALTER TABLE `" + table + "` CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
                    } catch (Exception ex) { log.warn("Could not convert table {}: {}", table, ex.getMessage()); }
                }
            }
        } catch (Exception e) { log.error("Collation normalisation failed: {}", e.getMessage()); }
        finally { try { jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1"); } catch (Exception ignore) {} }
    }

    private User seedUser(String username, String email, String password,
                          String firstName, String lastName, String phone,
                          RoleName roleName, Site assignedSite) {
        if (userRepository.existsByUsername(username)) return userRepository.findByUsername(username).orElseThrow();
        Role role = roleRepository.findByName(roleName).orElseGet(() -> {
            Role r = new Role(); r.setName(roleName); return roleRepository.save(r);
        });
        return userRepository.save(User.builder()
                .username(username).email(email).password(password)
                .firstName(firstName).lastName(lastName)
                .role(role).enabled(true).phoneNumber(phone)
                .status(UserStatus.ACTIVE).assignedSite(assignedSite).build());
    }

    private Site seedSite(String name, String location) {
        return siteRepository.findByNameAndLocation(name, location).orElseGet(() ->
            siteRepository.save(Site.builder().name(name).location(location).status(SiteStatus.ACTIVE).build()));
    }

    private SiteAllocation seedAllocation(Site site, User investigator) {
        List<SiteAllocation> existing = siteAllocationRepository.findBySite(site);
        return existing.stream().filter(a -> a.getInvestigator().getId().equals(investigator.getId()))
                .findFirst().orElseGet(() -> siteAllocationRepository.save(SiteAllocation.builder()
                        .site(site).investigator(investigator).status(SiteStatus.ACTIVE).build()));
    }

    private ProtocolStep step(int num, String visitName, int dayNum, String desc,
                              boolean testRequired, String testName, String sampleType) {
        return ProtocolStep.builder().stepNumber(num).visitName(visitName).dayNumber(dayNum)
                .description(desc).testRequired(testRequired)
                .testName(testName).sampleType(sampleType).isDeleted(false).build();
    }

    private Protocol seedProtocol(String title, String phase, String studyCode, String createdBy,
                                  LocalDate startDate, LocalDate endDate,
                                  String objective, String inclusion, String exclusion,
                                  List<ProtocolStep> steps) {
        return protocolRepository.findByTitle(title).orElseGet(() -> {
            Protocol p = Protocol.builder().title(title).phase(phase).studyCode(studyCode)
                    .status(ProtocolStatus.ACTIVE).startDate(startDate).endDate(endDate)
                    .objective(objective).inclusionCriteria(inclusion).exclusionCriteria(exclusion)
                    .createdBy(createdBy).createdAt(LocalDateTime.now()).steps(new ArrayList<>()).build();
            steps.forEach(s -> { s.setProtocol(p); p.getSteps().add(s); });
            return protocolRepository.save(p);
        });
    }

    private void assignAllocation(Protocol protocol, SiteAllocation allocation) {
        Protocol fresh = protocolRepository.findById(protocol.getProtocolId()).orElse(protocol);
        if (fresh.getAllocations().stream().noneMatch(a -> a.getAllocationId().equals(allocation.getAllocationId()))) {
            fresh.getAllocations().add(allocation);
            protocolRepository.save(fresh);
        }
    }

    private Patient seedPatient(String name, LocalDate dob, String gender, String email,
                                String phone, PatientStatus status, Protocol protocol, String enrolledBy) {
        List<Patient> existing = patientRepository.findByNameAndDateOfBirth(name, dob);
        if (!existing.isEmpty()) return existing.get(0);
        return patientRepository.save(Patient.builder().name(name).dateOfBirth(dob).gender(gender)
                .contactInfo(email).phoneNumber(phone).enrollmentStatus(status).protocol(protocol)
                .enrolledBy(enrolledBy).enrolledDate(LocalDate.now().minusDays(30)).createdAt(LocalDateTime.now()).build());
    }

    private Sample seedSample(Protocol protocol, Patient patient, Site site, String sampleType,
                              String requestedTests, SampleStatus status, String collectedBy, LocalDate collectedDate) {
        List<Sample> existing = sampleRepository.findByPatientPatientId(patient.getPatientId());
        boolean alreadyExists = existing.stream()
                .anyMatch(s -> s.getRequestedTests() != null && s.getRequestedTests().equalsIgnoreCase(requestedTests));
        if (alreadyExists) return existing.stream()
                .filter(s -> requestedTests.equalsIgnoreCase(s.getRequestedTests())).findFirst().orElse(existing.get(0));
        return sampleRepository.save(Sample.builder().protocol(protocol).patient(patient).site(site)
                .sampleType(sampleType).requestedTests(requestedTests).status(status)
                .collectedBy(collectedBy).collectedDate(collectedDate).createdAt(LocalDateTime.now()).build());
    }

    private void seedLabResult(Sample sample, String testType, String value,
                               Severity severity, LabResultStatus status, String remarks) {
        List<LabResult> existing = labResultRepository.findBySampleSampleId(sample.getSampleId());
        if (existing.stream().anyMatch(r -> r.getTestType().equalsIgnoreCase(testType))) return;
        labResultRepository.save(LabResult.builder().sample(sample).testType(testType).resultValue(value)
                .severity(severity).status(status).resultDate(LocalDateTime.now().minusDays(2)).remarks(remarks).build());
    }

    private void seedVisit(Patient patient, Protocol protocol, String visitName,
                           LocalDate visitDate, VisitStatus status, String notes) {
        if (visitRepository.existsByPatientPatientIdAndProtocolProtocolIdAndVisitNameIgnoreCaseAndVisitDate(
                patient.getPatientId(), protocol.getProtocolId(), visitName, visitDate)) return;
        visitRepository.save(Visit.builder().patient(patient).protocol(protocol).visitName(visitName)
                .visitDate(visitDate).status(status).notes(notes).isDeleted(false).build());
    }

    private void seedNotification(String title, String message, NotificationPriority priority,
                                  NotificationCategory category, User sender, List<User> recipients) {
        if (notificationRepository.findAll().stream().anyMatch(n -> n.getTitle().equalsIgnoreCase(title))) return;
        Notification notif = notificationRepository.save(Notification.builder()
                .title(title).message(message).priority(priority).category(category)
                .sender(sender).createdDate(LocalDateTime.now().minusHours(12)).status("SENT").build());
        for (User recipient : recipients) {
            notificationRecipientRepository.save(NotificationRecipient.builder()
                    .notification(notif).user(recipient).status(NotificationStatus.UNREAD).build());
        }
    }
}
