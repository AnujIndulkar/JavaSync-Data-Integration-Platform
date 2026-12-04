package com.javasync.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class SyncScheduler {
    private final SyncService syncService;
    @Value("${javasync.scheduler.enabled:false}") private boolean enabled;
    public SyncScheduler(SyncService syncService){this.syncService=syncService;}
    @Scheduled(fixedDelayString="${javasync.scheduler.fixed-delay-ms:60000}")
    public void schedule(){
        if(enabled) syncService.runAllEnabled();
    }
}
