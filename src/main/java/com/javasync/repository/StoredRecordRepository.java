
package com.javasync.repository;

import com.javasync.model.StoredRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface StoredRecordRepository
        extends JpaRepository<StoredRecord, Long> {

    Optional<StoredRecord> findBySourceIdAndExternalId(
            Long sourceId,
            String externalId
    );

    long countBySourceId(Long sourceId);

    @Query(
            value = """
            SELECT sr.*
            FROM stored_records sr
            INNER JOIN source_configs sc
                ON sc.id = sr.source_id
            WHERE sc.owner_id = :ownerId
            ORDER BY sr.id DESC
            """,
            countQuery = """
            SELECT COUNT(*)
            FROM stored_records sr
            INNER JOIN source_configs sc
                ON sc.id = sr.source_id
            WHERE sc.owner_id = :ownerId
            """,
            nativeQuery = true
    )
    Page<StoredRecord> findAllByOwnerId(
            @Param("ownerId") Long ownerId,
            Pageable pageable
    );

    @Query(
            value = """
            SELECT COUNT(*)
            FROM stored_records sr
            INNER JOIN source_configs sc
                ON sc.id = sr.source_id
            WHERE sr.source_id = :sourceId
              AND sc.owner_id = :ownerId
            """,
            nativeQuery = true
    )
    long countBySourceIdAndOwnerId(
            @Param("sourceId") Long sourceId,
            @Param("ownerId") Long ownerId
    );
}
