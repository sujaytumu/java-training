
package week_3.controller;

import week_3.dto.ApiDtos.*;
import week_3.service.DepartmentService;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;

import org.springframework.http.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/departments")
public class DepartmentController {

 private final DepartmentService service;

 public DepartmentController(DepartmentService s) {
  service = s;
 }

 // CREATE
 @PostMapping
 @PreAuthorize("hasRole('ADMIN')")
 public ResponseEntity<DepartmentResponse> create(
         @Valid @RequestBody DepartmentRequest r) {

  DepartmentResponse d = service.create(r);

  return ResponseEntity
          .created(URI.create("/api/v1/departments/" + d.id()))
          .body(d);
 }

 // READ
 @GetMapping
 public List<DepartmentResponse> list() {
  return service.list();
 }

 // UPDATE
 @PutMapping("/{id}")
 @PreAuthorize("hasRole('ADMIN')")
 public DepartmentResponse update(
         @PathVariable Long id,
         @Valid @RequestBody DepartmentRequest r) {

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
