package complete_system_design.payroll_service;

import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionCallback;
import org.springframework.transaction.support.TransactionTemplate;
import complete_system_design.payroll_service.client.HrCoreClient;
import complete_system_design.payroll_service.client.PayrollInput;
import complete_system_design.payroll_service.dto.PayrollDtos.PayrollResponse;
import complete_system_design.payroll_service.exception.ConflictException;
import complete_system_design.payroll_service.model.PayrollRecord;
import complete_system_design.payroll_service.repo.PayrollRepository;
import complete_system_design.payroll_service.service.MessagingService;
import complete_system_design.payroll_service.service.PayrollService;
import complete_system_design.payroll_service.service.RedisLock;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// The worked example from the guide: salary 60000, 31 days in December, 3 unpaid days -> deduction 5806.45, net 54193.55.
class PayrollServiceTest {

    private final PayrollRepository payroll = mock(PayrollRepository.class);
    private final HrCoreClient hrCore = mock(HrCoreClient.class);
    private final RedisLock locks = mock(RedisLock.class);
    private final MessagingService messaging = mock(MessagingService.class);
    private final TransactionTemplate tx = mock(TransactionTemplate.class);
    private final PayrollService service = new PayrollService(payroll, hrCore, locks, messaging, tx);

    @SuppressWarnings("unchecked")
    private void runTransactionsInline() {
        // TransactionTemplate.execute(callback): just run the callback (there is no database in this test).
        when(tx.execute(any())).thenAnswer(inv -> ((TransactionCallback<Object>) inv.getArgument(0)).doInTransaction(null));
    }

    @Test
    void generate_computesDeductionAndNet_andReleasesLock() {
        when(locks.tryLock(anyString(), any())).thenReturn("token");
        when(hrCore.payrollInput(1L, YearMonth.of(2026, 12)))
                .thenReturn(new PayrollInput(1L, "Asha", new BigDecimal("60000.00"), 3));
        when(payroll.findByEmployeeIdAndSalaryMonth(1L, "2026-12")).thenReturn(Optional.empty());
        when(payroll.save(any(PayrollRecord.class))).thenAnswer(inv -> inv.getArgument(0));
        runTransactionsInline();

        PayrollResponse r = service.generate(1L, 2026, 12);

        assertEquals(new BigDecimal("5806.45"), r.deductions());
        assertEquals(new BigDecimal("54193.55"), r.netSalary());
        assertEquals(3, r.unpaidLeaveDays());
        verify(locks).release(anyString(), any());
    }

    @Test
    void secondRunAtTheSameTime_isRefused() {
        when(locks.tryLock(anyString(), any())).thenReturn(null);

        assertThrows(ConflictException.class, () -> service.generate(1L, 2026, 12));

        verify(hrCore, never()).payrollInput(any(), any());
    }
}
