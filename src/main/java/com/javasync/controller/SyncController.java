package com.javasync.controller;

import com.javasync.model.SyncExecution;
import com.javasync.service.SyncService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
@CrossOrigin
public class SyncController {
    private final SyncService service;
    public SyncController(SyncService service){this.service=service;}
    @PostMapping("/{sourceId}")
    public ResponseEntity<Map<String,String>> trigger(@PathVariable Long sourceId){
        service.triggerAsync(sourceId);
        return ResponseEntity.accepted().body(Map.of("message","Sync queued","sourceId",sourceId.toString()));
    }
    @PostMapping("/all")
    public ResponseEntity<Map<String,String>> all(){
        service.runAllEnabled();
        return ResponseEntity.accepted().body(Map.of("message","Enabled source syncs queued"));
    }
    @GetMapping("/history") public List<SyncExecution> history(){return service.history();}
}
