package com.lifesci360.service;

import com.lifesci360.constant.*;
import com.lifesci360.dto.SiteDto;
import com.lifesci360.dto.SiteAllocationDto;
import com.lifesci360.exception.ResourceNotFoundException;
import com.lifesci360.exception.BadRequestException;
import com.lifesci360.model.*;
import com.lifesci360.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SiteServiceTest {

    @Mock
    private SiteRepository siteRepository;
    @Mock
    private ProtocolRepository protocolRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private LifesciSequenceCounterRepository lifesciSequenceCounterRepository;
    @Mock
    private SiteAllocationRepository siteAllocationRepository;
    @Mock
    private SecurityContext securityContext;
    @Mock
    private Authentication authentication;

    @InjectMocks
    private SiteService siteService;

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

    // Tests SiteService.createSite()
    @Test
    void shouldCreateSiteSuccessfully() {
        Site site = Site.builder().siteId("STE-0001").name("Hospital A").location("Boston").status(SiteStatus.ACTIVE)
                .build();
        when(siteRepository.findByNameAndLocation("Hospital A", "Boston")).thenReturn(Optional.empty());
        when(siteRepository.save(any(Site.class))).thenReturn(site);

        SiteDto dto = SiteDto.builder().name("Hospital A").location("Boston").status(SiteStatus.ACTIVE).build();
        SiteDto result = siteService.createSite(dto);

        assertNotNull(result);
        assertEquals("STE-0001", result.getSiteId());
        verify(auditLogService).log(eq("SITE_CREATE"), anyString());
    }

    // Tests SiteService.updateSite()
    @Test
    void shouldUpdateSiteSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");
        Site site = Site.builder().siteId("STE-0001").name("Hospital A").location("Boston").status(SiteStatus.ACTIVE)
                .build();
        when(siteRepository.findById("STE-0001")).thenReturn(Optional.of(site));
        when(siteRepository.save(any(Site.class))).thenAnswer(invocation -> invocation.getArgument(0));

        SiteDto dto = SiteDto.builder().name("Hospital Updated").location("Boston").status(SiteStatus.ACTIVE).build();
        SiteDto result = siteService.updateSite("STE-0001", dto);

        assertNotNull(result);
        assertEquals("Hospital Updated", result.getName());
        verify(auditLogService).log(eq("SITE_UPDATE"), anyString());
    }

    // Tests SiteService.getAllSites()
    @Test
    void shouldGetAllSitesSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");

        Site site = Site.builder().siteId("STE-0001").name("Hospital A").build();
        when(siteRepository.findAll()).thenReturn(Collections.singletonList(site));
        when(siteAllocationRepository.findBySite(site)).thenReturn(Collections.emptyList());

        List<SiteDto> list = siteService.getAllSites();
        assertNotNull(list);
        assertEquals(1, list.size());
    }

    // Tests SiteService.deleteSite()
    @Test
    void shouldDeleteSiteSuccessfully() {
        mockAuthentication("admin", "ROLE_ADMIN");
        Site site = Site.builder().siteId("STE-0001").name("Hospital A").build();
        when(siteRepository.findById("STE-0001")).thenReturn(Optional.of(site));

        assertDoesNotThrow(() -> siteService.deleteSite("STE-0001"));
        verify(siteRepository).save(any(Site.class));
        verify(auditLogService).log(eq("SITE_DELETE"), anyString());
    }

    // Tests SiteService.getSiteAllocations()
    @Test
    void shouldGetSiteAllocationsFilteredByStatusAndInvestigatorSuccessfully() {
        User investigator = User.builder().id("USR-0001").firstName("John").lastName("Smith").build();
        Site site = Site.builder().siteId("STE-0001").name("Hospital A").build();
        SiteAllocation allocation1 = SiteAllocation.builder()
                .allocationId("ALC-0001")
                .site(site)
                .investigator(investigator)
                .status(SiteStatus.ACTIVE)
                .build();
        SiteAllocation allocation2 = SiteAllocation.builder()
                .allocationId("ALC-0002")
                .site(site)
                .investigator(investigator)
                .status(SiteStatus.INACTIVE)
                .build();

        when(userRepository.findById("USR-0001")).thenReturn(Optional.of(investigator));
        when(siteAllocationRepository.findByInvestigator(investigator)).thenReturn(java.util.Arrays.asList(allocation1, allocation2));

        // Test with ACTIVE status filter
        List<SiteAllocationDto> activeAllocations = siteService.getSiteAllocations("USR-0001", "ACTIVE");
        assertNotNull(activeAllocations);
        assertEquals(1, activeAllocations.size());
        assertEquals("ALC-0001", activeAllocations.get(0).getAllocationId());
        assertEquals(SiteStatus.ACTIVE, activeAllocations.get(0).getStatus());

        // Test with ALL status filter
        List<SiteAllocationDto> allAllocations = siteService.getSiteAllocations("USR-0001", "ALL");
        assertNotNull(allAllocations);
        assertEquals(2, allAllocations.size());

        // Test with invalid status filter
        assertThrows(BadRequestException.class, () -> siteService.getSiteAllocations("USR-0001", "INVALID_STATUS"));
    }

    @Test
    void shouldThrowBadRequestWhenCreatingSiteWithMissingMandatoryFields() {
        // Null name
        SiteDto dtoNullName = SiteDto.builder().location("Boston").status(SiteStatus.ACTIVE).build();
        assertThrows(BadRequestException.class, () -> siteService.createSite(dtoNullName));

        // Blank name
        SiteDto dtoBlankName = SiteDto.builder().name(" ").location("Boston").status(SiteStatus.ACTIVE).build();
        assertThrows(BadRequestException.class, () -> siteService.createSite(dtoBlankName));

        // Null location
        SiteDto dtoNullLoc = SiteDto.builder().name("Hospital A").status(SiteStatus.ACTIVE).build();
        assertThrows(BadRequestException.class, () -> siteService.createSite(dtoNullLoc));

        // Null status
        SiteDto dtoNullStatus = SiteDto.builder().name("Hospital A").location("Boston").build();
        assertThrows(BadRequestException.class, () -> siteService.createSite(dtoNullStatus));
    }

    @Test
    void shouldThrowBadRequestWhenUpdatingSiteWithMissingMandatoryFields() {
        // Null name
        SiteDto dtoNullName = SiteDto.builder().location("Boston").status(SiteStatus.ACTIVE).build();
        assertThrows(BadRequestException.class, () -> siteService.updateSite("STE-0001", dtoNullName));

        // Null location
        SiteDto dtoNullLoc = SiteDto.builder().name("Hospital A").status(SiteStatus.ACTIVE).build();
        assertThrows(BadRequestException.class, () -> siteService.updateSite("STE-0001", dtoNullLoc));

        // Null status
        SiteDto dtoNullStatus = SiteDto.builder().name("Hospital A").location("Boston").build();
        assertThrows(BadRequestException.class, () -> siteService.updateSite("STE-0001", dtoNullStatus));
    }

    @Test
    void shouldGetDeletedSitesSuccessfully() {
        Site deletedSite = Site.builder()
                .siteId("STE-9999")
                .name("Deleted Site")
                .location("New York")
                .status(SiteStatus.INACTIVE)
                .build();
        when(siteRepository.findAllDeleted()).thenReturn(Collections.singletonList(deletedSite));

        List<com.lifesci360.dto.SiteDto> results = siteService.getDeletedSites();
        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("STE-9999", results.get(0).getSiteId());
        assertEquals("Deleted Site", results.get(0).getName());
    }
}
