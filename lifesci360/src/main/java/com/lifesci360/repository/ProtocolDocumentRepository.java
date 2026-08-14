package com.lifesci360.repository;

import com.lifesci360.model.ProtocolDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.lifesci360.dto.ProtocolDocumentDto;

import java.util.List;

@Repository
public interface ProtocolDocumentRepository extends JpaRepository<ProtocolDocument, String> {
    List<ProtocolDocument> findByProtocolProtocolIdOrderByUploadedAtDesc(String protocolId);

    @Query("SELECT new com.lifesci360.dto.ProtocolDocumentDto(d.documentId, d.version, d.fileName, d.contentType, d.fileSize, d.protocol.protocolId, d.uploadedBy, d.uploadedAt) " +
           "FROM ProtocolDocument d WHERE d.protocol.protocolId = :protocolId ORDER BY d.uploadedAt DESC")
    List<ProtocolDocumentDto> findMetadataByProtocolId(@Param("protocolId") String protocolId);
}
