
package complete_system_design.hr_core.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import complete_system_design.hr_core.dto.ApiDtos.DepartmentRequest;
import complete_system_design.hr_core.dto.ApiDtos.DepartmentResponse;
import complete_system_design.hr_core.model.Department;
import complete_system_design.hr_core.repo.DepartmentRepository;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository repo;

    public DepartmentService(DepartmentRepository r) {
        repo = r;
    }

    // CREATE
    @Transactional
    @CacheEvict(cacheNames = "departments", allEntries = true)
    public DepartmentResponse create(DepartmentRequest r) {

        Department d = repo.save(
                new Department(r.name().trim())
        );

        return new DepartmentResponse(d.getId(), d.getName());
    }

    // READ
    @Transactional(readOnly = true)
    //dept caching all emp(not particular id and dept)...so put/delete needs complete array cache deletion
    @Cacheable(cacheNames = "departments")
    public List<DepartmentResponse> list() {

        return repo.findAll()
                .stream()
                .map(d -> new DepartmentResponse(
                        d.getId(),
                        d.getName()
                ))
                .toList();
    }

    // UPDATE
    @Transactional
    @CacheEvict(cacheNames = "departments", allEntries = true)
    public DepartmentResponse update(Long id, DepartmentRequest r) {

        Department d = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found: " + id
                ));

        d.rename(r.name().trim());

        return new DepartmentResponse(d.getId(), d.getName());
    }

    // DELETE
    @Transactional
    @CacheEvict(cacheNames = "departments", allEntries = true)
    public void delete(Long id) {

        Department d = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found: " + id
                ));

        repo.delete(d);
    }
}
