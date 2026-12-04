package com.javasync.controller;

import com.javasync.model.StoredRecord;
import com.javasync.repository.StoredRecordRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/records")
@CrossOrigin
public class RecordController {
    private final StoredRecordRepository repository;
    public RecordController(StoredRecordRepository repository){this.repository=repository;}
    @GetMapping
    public List<StoredRecord> all(@RequestParam(defaultValue="0") int page,
                                  @RequestParam(defaultValue="50") int size){
        return repository.findAll(PageRequest.of(Math.max(0,page),Math.min(Math.max(1,size),200))).getContent();
    }
    @GetMapping("/count/{sourceId}") public long count(@PathVariable Long sourceId){return repository.countBySourceId(sourceId);}
}
