package com.lifesci360.security;

import com.lifesci360.model.Patient;
import com.lifesci360.model.Protocol;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class PatientAccessPolicy {

    private PatientAccessPolicy() {
    }

    /**
     * @return {@code true} if the investigator identified by {@code investigatorUsername} is allowed to
     *         access {@code patient} under the ownership / same-protocol-same-site rules.
     */
    public static boolean canInvestigatorAccessPatient(String investigatorUsername, Patient patient) {
        if (patient == null || investigatorUsername == null) {
            log.warn("Access evaluation failed: patient or investigator username is null.");
            return false;
        }
        Protocol protocol = patient.getProtocol();
        String enroller = patient.getEnrolledBy();
        if (protocol == null || enroller == null) {
            log.warn("Access evaluation failed: patient {} has null protocol or enroller.", patient.getPatientId());
            return false;
        }

        // 1. Check that requester investigator is currently allocated to this specific protocol with ACTIVE status
        boolean requesterAllocated = protocol.getAllocations().stream()
                .anyMatch(a -> a.getInvestigator() != null
                        && investigatorUsername.equalsIgnoreCase(a.getInvestigator().getUsername())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE);
        if (!requesterAllocated) {
            log.warn("Access denied: investigator {} is not allocated/active on protocol {}.", investigatorUsername, protocol.getProtocolId());
            return false;
        }

        // If requester is the enroller, access is allowed since they are allocated to the protocol
        if (investigatorUsername.equalsIgnoreCase(enroller)) {
            log.info("Access granted: investigator {} is the enroller of patient {}.", investigatorUsername, patient.getPatientId());
            return true;
        }

        // 2. Check that enroller investigator is currently allocated to this specific protocol with ACTIVE status
        boolean enrollerAllocated = protocol.getAllocations().stream()
                .anyMatch(a -> a.getInvestigator() != null
                        && enroller.equalsIgnoreCase(a.getInvestigator().getUsername())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE);
        if (!enrollerAllocated) {
            log.warn("Access denied: enroller {} is no longer active on protocol {}.", enroller, protocol.getProtocolId());
            return false;
        }

        // 3. Check that they belong to the SAME site.
        String requesterSiteId = protocol.getAllocations().stream()
                .filter(a -> a.getInvestigator() != null
                        && investigatorUsername.equalsIgnoreCase(a.getInvestigator().getUsername())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE)
                .map(a -> a.getInvestigator().getAssignedSite() != null ? a.getInvestigator().getAssignedSite().getSiteId() : (a.getSite() != null ? a.getSite().getSiteId() : null))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);

        String enrollerSiteId = protocol.getAllocations().stream()
                .filter(a -> a.getInvestigator() != null
                        && enroller.equalsIgnoreCase(a.getInvestigator().getUsername())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE)
                .map(a -> a.getInvestigator().getAssignedSite() != null ? a.getInvestigator().getAssignedSite().getSiteId() : (a.getSite() != null ? a.getSite().getSiteId() : null))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .orElse(null);

        boolean sameSite = requesterSiteId != null && requesterSiteId.equalsIgnoreCase(enrollerSiteId);
        if (sameSite) {
            log.info("Access granted: investigator {} shares site {} and protocol {} with enroller {}.", investigatorUsername, requesterSiteId, protocol.getProtocolId(), enroller);
        } else {
            log.warn("Access denied: investigator {} (site {}) and enroller {} (site {}) do not share the same site.", investigatorUsername, requesterSiteId, enroller, enrollerSiteId);
        }
        return sameSite;
    }

    /**
     * @return {@code true} if the investigator holds any active site allocation on the given protocol.
     *         Used to gate protocol-wide list endpoints before per-patient filtering is applied.
     */
    public static boolean isInvestigatorAllocatedToProtocol(String investigatorUsername, Protocol protocol) {
        if (protocol == null || investigatorUsername == null || protocol.getAllocations() == null) {
            log.warn("Protocol allocation check failed: protocol or username or allocations is null.");
            return false;
        }
        boolean allocated = protocol.getAllocations().stream()
                .anyMatch(a -> a.getInvestigator() != null
                        && investigatorUsername.equalsIgnoreCase(a.getInvestigator().getUsername())
                        && a.getStatus() == com.lifesci360.constant.SiteStatus.ACTIVE);
        log.info("Investigator {} allocated check on protocol {}: {}", investigatorUsername, protocol.getProtocolId(), allocated);
        return allocated;
    }
}
