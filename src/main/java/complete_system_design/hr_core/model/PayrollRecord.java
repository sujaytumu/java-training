
package complete_system_design.hr_core.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "payroll_records",
        uniqueConstraints = @UniqueConstraint(
                columnNames = {"employee_id", "salary_month"}
        )
)
public class PayrollRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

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

    public PayrollRecord(Employee employee, String salaryMonth,
                         BigDecimal grossSalary, int unpaidLeaveDays,
                         BigDecimal deductions, BigDecimal netSalary) {
        this.employee = employee;
        recalculate(salaryMonth, grossSalary, unpaidLeaveDays,
                deductions, netSalary);
    }

    public void recalculate(String salaryMonth, BigDecimal grossSalary,
                            int unpaidLeaveDays, BigDecimal deductions,
                            BigDecimal netSalary) {
        this.salaryMonth = salaryMonth;
        this.grossSalary = grossSalary;
        this.unpaidLeaveDays = unpaidLeaveDays;
        this.deductions = deductions;
        this.netSalary = netSalary;
        this.generatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Employee getEmployee() { return employee; }
    public String getSalaryMonth() { return salaryMonth; }
    public BigDecimal getGrossSalary() { return grossSalary; }
    public int getUnpaidLeaveDays() { return unpaidLeaveDays; }
    public BigDecimal getDeductions() { return deductions; }
    public BigDecimal getNetSalary() { return netSalary; }
    public Instant getGeneratedAt() { return generatedAt; }
}
