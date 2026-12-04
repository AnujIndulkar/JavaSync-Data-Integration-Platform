package com.javasync.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="stored_records", uniqueConstraints=@UniqueConstraint(name="uk_source_external", columnNames={"source_id","external_id"}))
public class StoredRecord {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    @Column(name="source_id", nullable=false) private Long sourceId;
    @Column(name="external_id", nullable=false) private String externalId;
    @Lob @Column(columnDefinition="LONGTEXT") private String payload;
    private LocalDateTime syncedAt = LocalDateTime.now();

    public Long getId(){return id;} public void setId(Long v){id=v;}
    public Long getSourceId(){return sourceId;} public void setSourceId(Long v){sourceId=v;}
    public String getExternalId(){return externalId;} public void setExternalId(String v){externalId=v;}
    public String getPayload(){return payload;} public void setPayload(String v){payload=v;}
    public LocalDateTime getSyncedAt(){return syncedAt;} public void setSyncedAt(LocalDateTime v){syncedAt=v;}
}
