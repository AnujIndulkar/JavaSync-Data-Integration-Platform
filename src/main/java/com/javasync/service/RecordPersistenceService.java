package com.javasync.service;

import com.javasync.model.StoredRecord;
import com.javasync.repository.StoredRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecordPersistenceService {

    private final StoredRecordRepository records;

    public RecordPersistenceService(StoredRecordRepository records) {
        this.records = records;
    }

    @Transactional
    public int persistRecords(List<StoredRecord> incomingRecords) {

        int written = 0;

        for (StoredRecord incoming : incomingRecords) {

            StoredRecord existing = records
                    .findBySourceIdAndExternalId(
                            incoming.getSourceId(),
                            incoming.getExternalId()
                    )
                    .orElseGet(StoredRecord::new);

            existing.setSourceId(incoming.getSourceId());
            existing.setExternalId(incoming.getExternalId());
            existing.setPayload(incoming.getPayload());
            existing.setSyncedAt(incoming.getSyncedAt());

            records.save(existing);
            written++;
        }

        return written;
    }
}