package complete_system_design.hr_core.controller;

//req validn
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
//preauth restricts access
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import complete_system_design.hr_core.dto.ApiDtos.EmployeeRequest;
import complete_system_design.hr_core.dto.ApiDtos.EmployeeResponse;
import complete_system_design.hr_core.service.EmployeeService;

import java.net.URI;

@RestController
//mapping receives HTTP
@RequestMapping("/api/v1/employees")
public class EmployeeController {
    //DI: spring creates EmpSer class
    private final EmployeeService service;
    public EmployeeController(EmployeeService service) {
        this.service = service;
    }
    // CRUD-->4
    //@postmap says which HTTP req should use.

    //a)
    @PostMapping
    //@pre means, before post only make sure only admin can post.
    @PreAuthorize("hasRole('ADMIN')")
    //@ReqBody---JSON to java
    //@valid...i/ps validn before going to controlller
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        //contr gives req to service
        //201 created & locn: a[pi/v1/
        EmployeeResponse employee = service.create(request);
        return ResponseEntity.created(URI.create("/api/v1/employees/" + employee.id())).body(employee);
    }
    //b)
    @GetMapping
    public Page<EmployeeResponse> list(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        //reqpar brings all str,int,obj frm url link(?id=10)
        return service.list(name, departmentId, page, size, sortBy, direction);
    }

    @GetMapping("/{id}")
    //{/id} makes sure number in url is id
    public EmployeeResponse get(@PathVariable Long id) {
        return service.get(id);
    }
    //c)
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    //@pathvar brings var int from url(number)
    public EmployeeResponse replace(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return service.replace(id, request);
    }

    //d)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        //void 204 no content
        return ResponseEntity.noContent().build();
    }
}
