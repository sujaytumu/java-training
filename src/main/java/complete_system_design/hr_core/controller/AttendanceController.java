//package week_3.controller;
//
//import jakarta.validation.Valid;
//import org.springframework.security.access.prepost.PreAuthorize;
//import org.springframework.web.bind.annotation.*;
//import week_3.dto.ApiDtos.AttendanceRequest;
//import week_3.dto.ApiDtos.AttendanceResponse;
//import week_3.service.AttendanceService;
//
//import java.util.List;
//
//@RestController
//@RequestMapping("/api/v1/attendance")//map http req to controller
//public class AttendanceController {
//    private final AttendanceService service;
//
//    public AttendanceController(AttendanceService s) {
//        service = s;
//    }
//
//    @PostMapping
//    @PreAuthorize("hasRole('ADMIN')")
//    public AttendanceResponse record(@Valid @RequestBody AttendanceRequest r) {
//        return service.record(r);
//    }
//
//    @GetMapping("/employee/{id}")
//    public List<AttendanceResponse> list(@PathVariable Long id) {
//        return service.list(id);
//    }
//}




package complete_system_design.hr_core.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import complete_system_design.hr_core.dto.ApiDtos.AttendanceRequest;
import complete_system_design.hr_core.dto.ApiDtos.AttendanceResponse;
import complete_system_design.hr_core.service.AttendanceService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/attendance")
public class AttendanceController {

    private final AttendanceService service;

    public AttendanceController(AttendanceService s) {
        service = s;
    }

    // CREATE
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public AttendanceResponse record(@Valid @RequestBody AttendanceRequest r) {
        return service.record(r);
    }

    // READ
    @GetMapping("/employee/{id}")
    public List<AttendanceResponse> list(@PathVariable Long id) {
        return service.list(id);
    }

    // UPDATE
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public AttendanceResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AttendanceRequest r) {
        return service.update(id, r);
    }

    // DELETE
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
