package com.javasync.repository;
import com.javasync.model.StoredRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface StoredRecordRepository extends JpaRepository<StoredRecord,Long> {
    Optional<StoredRecord> findBySourceIdAndExternalId(Long sourceId, String externalId);
    long countBySourceId(Long sourceId);
}
