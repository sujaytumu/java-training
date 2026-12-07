package week_4.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import week_4.dto.LeaveDtos.LeaveApplicationRequest;
import week_4.dto.LeaveDtos.LeaveResponse;
import week_4.service.LeaveService;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/v1/leaves")
public class LeaveController {
    private final LeaveService service;

    public LeaveController(LeaveService service) {
        this.service = service;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public ResponseEntity<LeaveResponse> apply(@Valid @RequestBody LeaveApplicationRequest request) {
        return ResponseEntity.ok(service.apply(request));
    }

    @GetMapping("/employee/{employeeId}")
    @PreAuthorize("hasAnyRole('USER', 'ADMIN')")
    public List<LeaveResponse> listForEmployee(@PathVariable Long employeeId) {
        return service.listForEmployee(employeeId);
    }

    @GetMapping("/pending")
    @PreAuthorize("hasRole('ADMIN')")
    public List<LeaveResponse> pending() {
        return service.pending();
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasRole('ADMIN')")
    public LeaveResponse approve(@PathVariable Long id, Principal principal) {
        return service.decide(id, true, principal.getName());
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasRole('ADMIN')")
    public LeaveResponse reject(@PathVariable Long id, Principal principal) {
        return service.decide(id, false, principal.getName());
    }
}
