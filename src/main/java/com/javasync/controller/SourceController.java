
package com.javasync.controller;

import com.javasync.dto.SourceConfigRequest;
import com.javasync.dto.SourceResponseDTO;
import com.javasync.model.SourceConfig;
import com.javasync.service.SourceConfigService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/sources")
@CrossOrigin
public class SourceController {

    private final SourceConfigService service;

    public SourceController(SourceConfigService service) {
        this.service = service;
    }

    // Get all sources
    @GetMapping
    public List<SourceResponseDTO> all() {
        return service.findAll()
                .stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    // Get source by ID
    @GetMapping("/{id}")
    public SourceResponseDTO one(@PathVariable Long id) {
        SourceConfig source = service.findById(id);
        return toResponseDTO(source);
    }

    // Create a new source
    @PostMapping
    public SourceResponseDTO create(
            @Valid @RequestBody SourceConfigRequest request) {

        SourceConfig source = service.create(request);
        return toResponseDTO(source);
    }

    // Update an existing source
    @PutMapping("/{id}")
    public SourceResponseDTO update(
            @PathVariable Long id,
            @Valid @RequestBody SourceConfigRequest request) {

        SourceConfig source = service.update(id, request);
        return toResponseDTO(source);
    }

    // Delete a source
    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    // Convert entity into safe response DTO
    private SourceResponseDTO toResponseDTO(SourceConfig source) {
        return new SourceResponseDTO(
                source.getId(),
                source.getName(),
                source.getBaseUrl(),
                source.getEndpoint(),
                source.getDataPath(),
                source.getIdPath(),
                source.getAuthType(),
                source.getPaginationType(),
                source.getPageParam(),
                source.getSizeParam(),
                source.getPageSize(),
                source.getMaxPages(),
                source.getEnabled(),
                source.getCreatedAt()
        );
    }
}
