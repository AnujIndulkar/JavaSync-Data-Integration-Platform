package com.javasync.repository;
import com.javasync.model.SyncExecution;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SyncExecutionRepository extends JpaRepository<SyncExecution,Long> {
    List<SyncExecution> findTop50ByOrderByStartedAtDesc();
}
