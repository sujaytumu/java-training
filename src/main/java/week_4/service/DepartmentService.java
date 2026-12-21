
package week_4.service;

import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import week_4.dto.ApiDtos.DepartmentRequest;
import week_4.dto.ApiDtos.DepartmentResponse;
import week_4.model.Department;
import week_4.repo.DepartmentRepository;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository repo;

    public DepartmentService(DepartmentRepository r) {
        repo = r;
    }

    // a)Post
    @Transactional
    @CacheEvict(cacheNames = "departments", allEntries = true)
    //cacheevcit deletes all old dept cache & keep free
    public DepartmentResponse create(DepartmentRequest r) {

        Department d = repo.save(
                new Department(r.name().trim())
        );

        return new DepartmentResponse(d.getId(), d.getName());
    }

    // b) get
    @Transactional(readOnly = true)
    //dept caching all emp List (not particular id and dept)...
    // so put/delete depts needs complete array cache deletion...So handled separate jackson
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

    // c)put/UPDATE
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

    // d)DELETE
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
