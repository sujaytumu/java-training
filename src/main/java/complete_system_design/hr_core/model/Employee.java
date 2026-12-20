
//jpa(how java objs persisted i,e, stored) entity
package complete_system_design.hr_core.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
//entity(is class) represents DB managed obj
//@Entity says to hibernate/jpa, this cls should map Java obj to DB)
@Table(name = "employees")
public class Employee {
    @Id//pk
    //identity====id++ increment in sql
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 160)
    private String email;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal salary;//1to12.12

    //lazy(N+1 rpblm) loads only emp for now, dept loads later when needed not now
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    //join emp to dept(N:1)
    @JoinColumn(name = "department_id")// nullable = true default...false
    private Department department;

    @Version//optimistic lock(diff versions mismatched)
    private long version;
    //emp 101 ver=0 & 102=0, 101 updates to 1, now 102 should check 1 but sees 0

    //1st cons for JPA entities creation
    protected Employee() {}

    public Employee(String name, String email, BigDecimal salary, Department department) {
        this.name = name;
        this.email = email;
        this.salary = salary;
        this.department = department;
    }

    //update method, use replace not update funcn
    public void replace(String name, String email, BigDecimal salary, Department department) {
        this.name = name;
        this.email = email;
        this.salary = salary;
        this.department = department;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public BigDecimal getSalary() { return salary; }
    public Department getDepartment() { return department; }
    public long getVersion() { return version; }
}
