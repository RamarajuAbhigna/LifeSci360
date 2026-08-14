package com.lifesci360.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Protocol document metadata — returned after uploading a document via multipart form upload")
public class ProtocolDocumentDto {

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Auto-generated document business ID", example = "DOC-0001")
    private String documentId;

    @Schema(description = "Document version label", example = "v1.0")
    private String version;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Original file name of the uploaded document", example = "protocol_v1.pdf")
    private String fileName;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Content type of the uploaded document", example = "application/pdf")
    private String contentType;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "File size in bytes", example = "1048576")
    private Long fileSize;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Business ID of the associated protocol", example = "PROT-0001")
    private String protocolId;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Username of the user who uploaded the document", example = "sci_0001")
    private String uploadedBy;

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Schema(accessMode = Schema.AccessMode.READ_ONLY, description = "Timestamp when the document was uploaded", example = "2025-06-10T14:30:00")
    private LocalDateTime uploadedAt;
}
