
package com.javasync.controller;

import com.javasync.model.StoredRecord;
import com.javasync.service.SyncService;
import com.javasync.repository.StoredRecordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/records")
@CrossOrigin
public class RecordController {

    private final StoredRecordRepository repository;
    private final SyncService syncService;

    public RecordController(
            StoredRecordRepository repository,
            SyncService syncService
    ) {
        this.repository = repository;
        this.syncService = syncService;
    }

    @GetMapping
    public List<StoredRecord> all(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size
    ) {
        Long ownerId = syncService.currentUserId();

        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 200);

        return repository.findAllByOwnerId(
                ownerId,
                PageRequest.of(safePage, safeSize)
        ).getContent();
    }

    @GetMapping("/count/{sourceId}")
    public long count(@PathVariable Long sourceId) {

        Long ownerId = syncService.currentUserId();

        syncService.validateOwnership(sourceId, ownerId);

        return repository.countBySourceIdAndOwnerId(
                sourceId,
                ownerId
        );
    }
}
