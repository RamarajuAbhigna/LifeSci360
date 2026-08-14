package com.lifesci360.security;

import com.lifesci360.model.Patient;
import com.lifesci360.model.Protocol;
import com.lifesci360.model.Site;
import com.lifesci360.model.SiteAllocation;
import com.lifesci360.model.User;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for the investigator patient-level access matrix:
 * ownership, same-protocol-same-site sharing, and the denial cases.
 */
class PatientAccessPolicyTest {
    private User investigator(String username) {
        return User.builder().username(username).build();
    }

    private SiteAllocation allocation(String siteId, User investigator) {
        return SiteAllocation.builder()
                .site(Site.builder().siteId(siteId).build())
                .investigator(investigator)
                .status(com.lifesci360.constant.SiteStatus.ACTIVE)
                .build();
    }

    // Rule 1 — the enrolling investigator always has access.
    @Test
    void ownerCanAccessTheirOwnPatient() {
        User inv1 = investigator("inv1");
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(List.of(allocation("STE-0001", inv1)))
                .build();
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("inv1").build();

        assertTrue(PatientAccessPolicy.canInvestigatorAccessPatient("inv1", patient));
    }

    // Rule 2 — same protocol AND same site allocation grants cross access.
    @Test
    void colleagueSameProtocolSameSiteCanAccess() {
        User inv1 = investigator("inv1");
        User inv2 = investigator("inv2");
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(List.of(allocation("STE-0001", inv1), allocation("STE-0001", inv2)))
                .build();
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("inv1").build();

        assertTrue(PatientAccessPolicy.canInvestigatorAccessPatient("inv2", patient));
        assertTrue(PatientAccessPolicy.canInvestigatorAccessPatient("inv1", patient));
    }

    // Same protocol but a DIFFERENT site must be denied.
    @Test
    void colleagueSameProtocolDifferentSiteIsDenied() {
        User inv1 = investigator("inv1");
        User inv2 = investigator("inv2");
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(List.of(allocation("STE-0001", inv1), allocation("STE-0002", inv2)))
                .build();
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("inv1").build();

        assertFalse(PatientAccessPolicy.canInvestigatorAccessPatient("inv2", patient));
    }

    // A DIFFERENT protocol (requester not allocated to the patient's protocol) must be denied.
    @Test
    void investigatorOnDifferentProtocolIsDenied() {
        User inv1 = investigator("inv1");
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(List.of(allocation("STE-0001", inv1)))
                .build();
        Patient patient = Patient.builder().patientId("SUBJ-0001").protocol(protocol).enrolledBy("inv1").build();

        // inv2 holds no allocation on PRT-0001 at all.
        assertFalse(PatientAccessPolicy.canInvestigatorAccessPatient("inv2", patient));
    }

    @Test
    void nullPatientOrUsernameIsDenied() {
        assertFalse(PatientAccessPolicy.canInvestigatorAccessPatient("inv1", null));
        Patient patient = Patient.builder().patientId("SUBJ-0001").enrolledBy("inv1").build();
        assertFalse(PatientAccessPolicy.canInvestigatorAccessPatient(null, patient));
    }

    @Test
    void allocationLookupReflectsProtocolMembership() {
        User inv1 = investigator("inv1");
        Protocol protocol = Protocol.builder()
                .protocolId("PRT-0001")
                .allocations(List.of(allocation("STE-0001", inv1)))
                .build();

        assertTrue(PatientAccessPolicy.isInvestigatorAllocatedToProtocol("inv1", protocol));
        assertFalse(PatientAccessPolicy.isInvestigatorAllocatedToProtocol("inv2", protocol));
    }
}
