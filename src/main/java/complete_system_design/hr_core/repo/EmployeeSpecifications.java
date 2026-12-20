package complete_system_design.hr_core.repo;

import org.springframework.data.jpa.domain.Specification;
import complete_system_design.hr_core.model.Employee;

public final class EmployeeSpecifications {
    private EmployeeSpecifications() {
    }

    public static Specification<Employee> nameContains(String value) {
        return (root, query, cb) -> {
            if (value == null || value.isBlank()) {
                return null;
            }

            return cb.like(
                    cb.lower(root.get("name")),
                    "%" + value.toLowerCase() + "%"
            );
        };
    }

    public static Specification<Employee> departmentIs(Long id) {
        return (root, query, cb) -> {
            if (id == null) {
                return null;
            }

            return cb.equal(root.get("department").get("id"), id);
        };
    }
}