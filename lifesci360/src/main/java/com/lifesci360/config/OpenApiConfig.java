package com.lifesci360.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeIn;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title = "LifeSci360 API",
        version = "1.0",
        description = "Clinical Research & Laboratory Management Platform Backend API."
    ),
    security = @SecurityRequirement(name = "bearerAuth")
)
@SecurityScheme(
    name = "bearerAuth",
    type = SecuritySchemeType.HTTP,
    bearerFormat = "JWT",
    scheme = "bearer",
    in = SecuritySchemeIn.HEADER
)
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .tags(Arrays.asList(
                new Tag().name("Authentication").description("Authentication & Access Management APIs — Login, logout, password management, and OTP-based password recovery"),
                new Tag().name("Users").description("User Management APIs — Admin-only user administration, password reset, and profile updates"),
                new Tag().name("Protocols").description("Clinical Trial Protocol Management APIs — Protocol lifecycle, workflow steps, and document management"),
                new Tag().name("Sites").description("Clinical Trial Site Configuration APIs — Site setup, protocol assignment, and investigator assignment"),
                new Tag().name("Investigators").description("Investigator Overview Management APIs"),
                new Tag().name("Patients").description("Clinical Trial Patient Management APIs — Patient registration, enrollment status, and protocol assignment"),
                new Tag().name("Visits").description("Visit Scheduling & Attendance Tracking APIs — Schedule, update, and record patient visit attendance"),
                new Tag().name("Samples").description("Sample & Biospecimen Management APIs — Registration, tracking, and status management of biological samples"),
                new Tag().name("Lab Results").description("Laboratory Result Recording & Workflow APIs — Record, review, approve, and track lab results"),
                new Tag().name("Notifications & Alerts").description("Centralized notification and alert management APIs"),
                new Tag().name("Compliance & Audit Management").description("Compliance dashboard, Audit Log filtering, and Regulatory reporting APIs"),
                new Tag().name("Audit Logs").description("System Audit Logging APIs — Read-only access to the system's complete activity and compliance audit trail"),
                new Tag().name("Analytics & Reporting").description("Operational dashboards, KPI tracking, and trend analysis APIs")
            ));
    }

    @Bean
    public OpenApiCustomizer sortTagsWorkflowOrder() {
        return openApi -> {
            List<String> order = Arrays.asList(
                "Authentication",
                "Users",
                "Protocols",
                "Sites",
                "Investigators",
                "Patients",
                "Visits",
                "Samples",
                "Lab Results",
                "Notifications & Alerts",
                "Compliance & Audit Management",
                "Audit Logs",
                "Analytics & Reporting"
            );
            if (openApi.getTags() != null) {
                openApi.getTags().sort(Comparator.comparingInt(tag -> {
                    int idx = order.indexOf(tag.getName());
                    return idx != -1 ? idx : 999;
                }));
            }
        };
    }
}

