package com.javasync.repository;
import com.javasync.model.SourceConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
public interface SourceConfigRepository extends JpaRepository<SourceConfig,Long> {
    List<SourceConfig> findByEnabledTrue();
}
