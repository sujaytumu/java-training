package complete_system_design.payroll_service.model;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

// Compare with hr-core's PayrollRecord: there it had @ManyToOne Employee (a foreign key to another table).
// Here the employee lives in ANOTHER service, so we keep only its id and a name snapshot.
@Entity
@Table(
        name = "payroll_records",
        uniqueConstraints = @UniqueConstraint(columnNames = {"employee_id", "salary_month"})
)
public class PayrollRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(name = "employee_name", nullable = false, length = 100)
    private String employeeName;

    @Column(name = "salary_month", nullable = false, length = 7)
    private String salaryMonth;

    @Column(name = "gross_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal grossSalary;

    @Column(name = "unpaid_leave_days", nullable = false)
    private int unpaidLeaveDays;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal deductions;

    @Column(name = "net_salary", nullable = false, precision = 12, scale = 2)
    private BigDecimal netSalary;

    @Column(name = "generated_at", nullable = false)
    private Instant generatedAt;

    protected PayrollRecord() {
    }

    public PayrollRecord(Long employeeId, String employeeName, String salaryMonth,
                         BigDecimal grossSalary, int unpaidLeaveDays,
                         BigDecimal deductions, BigDecimal netSalary) {
        this.employeeId = employeeId;
        recalculate(employeeName, salaryMonth, grossSalary, unpaidLeaveDays, deductions, netSalary);
    }

    public void recalculate(String employeeName, String salaryMonth, BigDecimal grossSalary,
                            int unpaidLeaveDays, BigDecimal deductions, BigDecimal netSalary) {
        this.employeeName = employeeName;
        this.salaryMonth = salaryMonth;
        this.grossSalary = grossSalary;
        this.unpaidLeaveDays = unpaidLeaveDays;
        this.deductions = deductions;
        this.netSalary = netSalary;
        this.generatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getEmployeeId() { return employeeId; }
    public String getEmployeeName() { return employeeName; }
    public String getSalaryMonth() { return salaryMonth; }
    public BigDecimal getGrossSalary() { return grossSalary; }
    public int getUnpaidLeaveDays() { return unpaidLeaveDays; }
    public BigDecimal getDeductions() { return deductions; }
    public BigDecimal getNetSalary() { return netSalary; }
    public Instant getGeneratedAt() { return generatedAt; }
}
