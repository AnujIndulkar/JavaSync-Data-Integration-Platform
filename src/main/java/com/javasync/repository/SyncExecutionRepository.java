
package com.javasync.repository;

import com.javasync.model.SyncExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SyncExecutionRepository
        extends JpaRepository<SyncExecution, Long> {

    // Used by internal scheduler operations.
    List<SyncExecution> findTop50ByOrderByStartedAtDesc();

    // Return only sync history belonging to the specified user.
    @Query(value = """
            SELECT se.*
            FROM sync_executions se
            INNER JOIN source_configs sc
                ON sc.id = se.source_id
            WHERE sc.owner_id = :ownerId
            ORDER BY se.started_at DESC
            LIMIT 50
            """, nativeQuery = true)
    List<SyncExecution> findLatestHistoryByOwnerId(
            @Param("ownerId") Long ownerId
    );
}
