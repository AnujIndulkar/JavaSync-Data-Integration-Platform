
package com.javasync.repository;

import com.javasync.model.SourceConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SourceConfigRepository
        extends JpaRepository<SourceConfig, Long> {

    // Existing method used by the scheduler.
    List<SourceConfig> findByEnabledTrue();

    // Fetch only sources owned by a specific user.
    List<SourceConfig> findAllByOwner_Id(Long ownerId);

    // Fetch a source only when it belongs to the specified user.
    Optional<SourceConfig> findByIdAndOwner_Id(
            Long id,
            Long ownerId
    );

    // Fetch enabled sources belonging to a specific user.
    List<SourceConfig> findByEnabledTrueAndOwner_Id(Long ownerId);
}
