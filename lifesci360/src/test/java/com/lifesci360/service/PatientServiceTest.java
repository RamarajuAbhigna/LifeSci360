package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.PatientDto;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository patientRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private ProtocolStepRepository protocolStepRepository;
    
    @Mock
    private UserRepository userRepository;
    @Mock
    private SiteRepository siteRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private PatientService patientService;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
    }

    private void mockAuthentication(String username, String role) {
        lenient().when(securityContext.getAuthentication()).thenReturn(authentication);
        lenient().when(authentication.getName()).thenReturn(username);
        List<GrantedAuthority> authorities = Collections.singletonList(new SimpleGrantedAuthority(role));
        lenient().doReturn(authorities).when(authentication).getAuthorities();
        SecurityContextHolder.setContext(securityContext);
    }

    // Tests PatientService.registerPatient()
    @Test
    void shouldRegisterPatientSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).allocations(Collections.singletonList(allocation)).build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        Patient patient = Patient.builder()
                .patientId("PAT-0001")
                .name("John Doe")
                .protocol(protocol)
                .enrollmentStatus(PatientStatus.SCREENING)
                .build();
        when(patientRepository.save(any(Patient.class))).thenReturn(patient);

        PatientDto dto = PatientDto.builder()
                .protocolId("PRT-0001")
                .name("John Doe")
                .enrollmentStatus(PatientStatus.SCREENING)
                .phoneNumber("9876543210")
                .build();

        PatientDto result = patientService.registerPatient(dto);
        assertNotNull(result);
        assertEquals("PAT-0001", result.getPatientId());
        verify(auditLogService).log(eq("PATIENT_REGISTER"), anyString());
    }

    // Tests PatientService.registerPatient()
    @Test
    void shouldThrowBadRequestWhenProtocolCompleted() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .status(ProtocolStatus.COMPLETED)
                .allocations(Collections.singletonList(allocation))
                .build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        PatientDto dto = PatientDto.builder()
                .protocolId("PRT-0001")
                .name("John Doe")
                .phoneNumber("9876543210")
                .build();

        assertThrows(BadRequestException.class, () -> patientService.registerPatient(dto));
    }

    // Tests PatientService.getPatientById()
    @Test
    void shouldGetPatientByIdSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        PatientDto result = patientService.getPatientById("PAT-0001");
        assertNotNull(result);
        assertEquals("PAT-0001", result.getPatientId());
    }

    // Tests PatientService.getAllPatients()
    @Test
    void shouldGetAllPatientsSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.searchAccessibleForInvestigator(null, null, null, "investigator1")).thenReturn(Collections.singletonList(patient));

        List<PatientDto> results = patientService.getAllPatients();
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests PatientService.searchPatients()
    @Test
    void shouldSearchPatientsSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.searchAccessibleForInvestigator("John", PatientStatus.ACTIVE, null, "investigator1")).thenReturn(Collections.singletonList(patient));

        List<PatientDto> results = patientService.searchPatients("John", PatientStatus.ACTIVE);
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests PatientService.getPatientsByProtocol()
    @Test
    void shouldGetPatientsByProtocolSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));

        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.searchAccessibleForInvestigator(null, null, "PRT-0001", "investigator1")).thenReturn(Collections.singletonList(patient));

        List<PatientDto> results = patientService.getPatientsByProtocol("PRT-0001");
        assertNotNull(results);
        assertEquals(1, results.size());
    }

    // Tests PatientService.updatePatient()
    @Test
    void shouldUpdatePatientSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrollmentStatus(PatientStatus.ENROLLED).enrolledBy("investigator1").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PatientDto dto = PatientDto.builder()
                .protocolId("PRT-0001")
                .name("John Updated")
                .enrollmentStatus(PatientStatus.ACTIVE)
                .phoneNumber("9876543210")
                .build();

        PatientDto result = patientService.updatePatient("PAT-0001", dto);
        assertNotNull(result);
        assertEquals(PatientStatus.ACTIVE, result.getEnrollmentStatus());
        verify(auditLogService).log(eq("PATIENT_UPDATE"), anyString());
    }

    // Tests PatientService.updateEnrollmentStatus()
    @Test
    void shouldUpdateEnrollmentStatusSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrollmentStatus(PatientStatus.ENROLLED).enrolledBy("investigator1").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PatientDto result = patientService.updateEnrollmentStatus("PAT-0001", PatientStatus.ACTIVE);
        assertNotNull(result);
        assertEquals(PatientStatus.ACTIVE, result.getEnrollmentStatus());
        verify(auditLogService).log(eq("PATIENT_STATUS_UPDATE"), anyString());
    }



    // Tests PatientService.getPatientsByInvestigator()
    @Test
    void shouldGetPatientsByInvestigatorSuccessfully() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().id("USR-0001").username("investigator1").build();
        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(investigator));

        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();

        when(patientRepository.findManagedByInvestigatorId("USR-0001")).thenReturn(Collections.singletonList(patient));

        List<PatientDto> list = patientService.getPatientsByInvestigator("USR-0001");
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    // Tests PatientService.getPatientById()
    @Test
    void shouldThrowAccessDeniedWhenInvestigatorAccessesPatientNotUnderCare() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.singletonList(allocation)).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("other_investigator").build();

        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        assertThrows(AccessDeniedException.class, () -> patientService.getPatientById("PAT-0001"));
    }

    private Protocol sharedProtocol(String site1, String site2) {
        User inv1 = User.builder().username("investigator1").build();
        User inv2 = User.builder().username("investigator2").build();
        SiteAllocation a1 = SiteAllocation.builder().site(Site.builder().siteId(site1).build()).investigator(inv1).build();
        SiteAllocation a2 = SiteAllocation.builder().site(Site.builder().siteId(site2).build()).investigator(inv2).build();
        return Protocol.builder().protocolId("PRT-0001").allocations(java.util.List.of(a1, a2)).build();
    }

    // Two investigators on the same protocol AND same site may access each other's patient.
    @Test
    void shouldAllowColleagueSameProtocolSameSiteToAccessPatient() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0001");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        PatientDto result = patientService.getPatientById("PAT-0001");
        assertNotNull(result);
        assertEquals("PAT-0001", result.getPatientId());
    }

    // Same protocol but a different site must be denied.
    @Test
    void shouldDenyColleagueSameProtocolDifferentSite() {
        mockAuthentication("investigator2", "ROLE_INVESTIGATOR");

        Protocol protocol = sharedProtocol("STE-0001", "STE-0002");
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("investigator1").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        assertThrows(AccessDeniedException.class, () -> patientService.getPatientById("PAT-0001"));
    }

    // Admin retains full RBAC access regardless of the investigator-patient relationship.
    @Test
    void shouldAllowAdminToAccessAnyPatient() {
        mockAuthentication("admin", "ROLE_ADMIN");

        Protocol protocol = Protocol.builder().protocolId("PRT-0001").allocations(Collections.emptyList()).build();
        Patient patient = Patient.builder().patientId("PAT-0001").protocol(protocol).enrolledBy("someone_else").build();
        when(patientRepository.findById("PAT-0001")).thenReturn(Optional.of(patient));

        PatientDto result = patientService.getPatientById("PAT-0001");
        assertNotNull(result);
        assertEquals("PAT-0001", result.getPatientId());
    }

    @Test
    void shouldRegisterPatientWithValidDob() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        User investigator = User.builder().username("investigator1").build();
        SiteAllocation allocation = SiteAllocation.builder().investigator(investigator).build();
        Protocol protocol = Protocol.builder().protocolId("PRT-0001").status(ProtocolStatus.ACTIVE).allocations(Collections.singletonList(allocation)).build();

        when(protocolRepository.findById("PRT-0001")).thenReturn(Optional.of(protocol));
        when(patientRepository.save(any(Patient.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PatientDto dto = PatientDto.builder()
                .protocolId("PRT-0001")
                .name("Valid Patient")
                .dateOfBirth(LocalDate.now().minusYears(20))
                .phoneNumber("9876543210")
                .gender("MALE")
                .build();

        PatientDto result = patientService.registerPatient(dto);
        assertNotNull(result);
        assertEquals("Valid Patient", result.getName());
    }

    @Test
    void shouldThrowBadRequestWhenRegisterPatientWithFutureDob() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        PatientDto dto = PatientDto.builder()
                .protocolId("PRT-0001")
                .name("Future Patient")
                .dateOfBirth(LocalDate.now().plusDays(1))
                .phoneNumber("9876543210")
                .gender("MALE")
                .build();
        assertThrows(BadRequestException.class, () -> patientService.registerPatient(dto));
    }

    @Test
    void shouldThrowBadRequestWhenRegisterPatientWithInvalidPhoneNumber() {
        mockAuthentication("investigator1", "ROLE_INVESTIGATOR");

        String[] invalidPhones = {
            "1234567890", // starts with 1
            "987654321",  // less than 10 digits
            "98765432101", // more than 10 digits
            "98A6543210", // contains alphabet
            "98765-43210", // contains special character
            "98765 43210", // contains space
            "",           // empty
            null          // null
        };

        for (String phone : invalidPhones) {
            PatientDto dto = PatientDto.builder()
                    .protocolId("PRT-0001")
                    .name("Invalid Phone Patient")
                    .dateOfBirth(LocalDate.now().minusYears(20))
                    .phoneNumber(phone)
                    .gender("MALE")
                    .build();
            assertThrows(BadRequestException.class, () -> patientService.registerPatient(dto));
        }
    }
}
