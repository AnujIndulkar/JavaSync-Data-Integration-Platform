package com.javasync.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="sync_executions")
public class SyncExecution {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;
    private Long sourceId;
    private String sourceName;
    @Enumerated(EnumType.STRING) private SyncStatus status;
    private Integer recordsRead = 0;
    private Integer recordsWritten = 0;
    @Column(length=3000) private String message;
    private LocalDateTime startedAt;
    private LocalDateTime finishedAt;

    public Long getId(){return id;} public void setId(Long v){id=v;}
    public Long getSourceId(){return sourceId;} public void setSourceId(Long v){sourceId=v;}
    public String getSourceName(){return sourceName;} public void setSourceName(String v){sourceName=v;}
    public SyncStatus getStatus(){return status;} public void setStatus(SyncStatus v){status=v;}
    public Integer getRecordsRead(){return recordsRead;} public void setRecordsRead(Integer v){recordsRead=v;}
    public Integer getRecordsWritten(){return recordsWritten;} public void setRecordsWritten(Integer v){recordsWritten=v;}
    public String getMessage(){return message;} public void setMessage(String v){message=v;}
    public LocalDateTime getStartedAt(){return startedAt;} public void setStartedAt(LocalDateTime v){startedAt=v;}
    public LocalDateTime getFinishedAt(){return finishedAt;} public void setFinishedAt(LocalDateTime v){finishedAt=v;}
}
