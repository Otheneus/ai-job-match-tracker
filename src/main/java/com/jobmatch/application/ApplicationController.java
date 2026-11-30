package com.jobmatch.application;

import com.jobmatch.application.ApplicationDtos.ApplicationRequest;
import com.jobmatch.application.ApplicationDtos.ApplicationView;
import com.jobmatch.application.ApplicationDtos.Stats;
import com.jobmatch.application.ApplicationDtos.StatusRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/applications")
@Tag(name = "Applications", description = "Track job applications and their status")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    @PostMapping
    @Operation(summary = "Create an application (status defaults to APPLIED)")
    public ResponseEntity<ApplicationView> create(@Valid @RequestBody ApplicationRequest req) {
        ApplicationView v = service.create(req);
        return ResponseEntity.created(URI.create("/api/applications/" + v.id())).body(v);
    }

    @GetMapping
    @Operation(summary = "List applications, optionally filtered by status")
    public List<ApplicationView> list(@RequestParam(required = false) ApplicationStatus status) {
        return service.list(status);
    }

    @GetMapping("/stats")
    @Operation(summary = "Count of applications per status")
    public Stats stats() {
        return service.stats();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one application with its status history")
    public ApplicationView get(@PathVariable long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update company, role, link, notes and linked analysis (status is changed via PATCH)")
    public ApplicationView update(@PathVariable long id, @Valid @RequestBody ApplicationRequest req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Move to a new status; the change is added to the history")
    public ApplicationView changeStatus(@PathVariable long id, @Valid @RequestBody StatusRequest req) {
        return service.changeStatus(id, req.status(), req.note());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
