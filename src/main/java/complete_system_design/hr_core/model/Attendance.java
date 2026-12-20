package complete_system_design.hr_core.model;

import jakarta.persistence.*;

import java.time.LocalDate;

@Entity
@Table(name = "attendance", uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "attendance_date"}))
public class Attendance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    //lazy(N+1 rpblm) loads only emp for now, dept loads later when needed not now
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    //many atten for 1 emp(N:1)
    @JoinColumn(name = "employee_id", nullable = false)//cant be null
    private Employee employee;
    @Column(name = "attendance_date", nullable = false)
    private LocalDate attendanceDate;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Status status;

    protected Attendance() {
    }

    public Attendance(Employee e, LocalDate d, Status s) {
        employee = e;
        attendanceDate = d;
        status = s;
    }

    //this method
    public void update(Employee e, LocalDate d, Status s) {
        employee = e;
        attendanceDate = d;
        status = s;
    }

    public Long getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public LocalDate getAttendanceDate() {
        return attendanceDate;
    }

    public Status getStatus() {
        return status;
    }

    public enum Status {PRESENT, ABSENT, LEAVE}
}