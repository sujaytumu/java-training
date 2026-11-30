
package week_3.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import week_3.dto.ApiDtos.DepartmentRequest;
import week_3.dto.ApiDtos.DepartmentResponse;
import week_3.model.Department;
import week_3.repo.DepartmentRepository;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository repo;

    public DepartmentService(DepartmentRepository r) {
        repo = r;
    }

    // CREATE
    @Transactional
    public DepartmentResponse create(DepartmentRequest r) {

        Department d = repo.save(
                new Department(r.name().trim())
        );

        return new DepartmentResponse(d.getId(), d.getName());
    }

    // READ
    @Transactional(readOnly = true)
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
    public void delete(Long id) {

        Department d = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Department not found: " + id
                ));

        repo.delete(d);
    }
}
