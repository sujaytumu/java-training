package complete_system_design.hr_core.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import complete_system_design.hr_core.dto.ApiDtos.AttendanceRequest;
import complete_system_design.hr_core.dto.ApiDtos.AttendanceResponse;
import complete_system_design.hr_core.model.Attendance;
import complete_system_design.hr_core.model.Employee;
import complete_system_design.hr_core.repo.AttendanceRepository;
import complete_system_design.hr_core.repo.EmployeeRepository;

import java.util.List;

@Service
public class AttendanceService {
    private final AttendanceRepository repo;
    private final EmployeeRepository employees;

    public AttendanceService(AttendanceRepository r, EmployeeRepository e) {
        repo = r;
        employees = e;
    }

    @Transactional
    public AttendanceResponse record(AttendanceRequest r) {
        //to mark attendance, it checks emp initially, hten link
        Employee e = employees.findById(r.employeeId()).orElseThrow(() -> new EntityNotFoundException("Employee not found"));
        Attendance a = repo.save(new Attendance(e, r.attendanceDate(), r.status()));
        return map(a);
    }



    @Transactional(readOnly = true)
    public List<AttendanceResponse> list(Long id) {
        if (!employees.existsById(id)) throw new EntityNotFoundException("Employee not found");
        return repo.findByEmployeeIdOrderByAttendanceDateDesc(id).stream().map(this::map).toList();
    }

    //1) added
    @Transactional
    public AttendanceResponse update(Long id, AttendanceRequest r) {

        Attendance a = repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Attendance not found: " + id));

        Employee e = employees.findById(r.employeeId())
                .orElseThrow(() -> new EntityNotFoundException("Employee not found"));

        a.update(e, r.attendanceDate(), r.status());

        return map(a);
    }
    //2) added
    @Transactional
    public void delete(Long id) {

        Attendance a = repo.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Attendance not found: " + id));

        repo.delete(a);
    }

    private AttendanceResponse map(Attendance a) {
        return new AttendanceResponse(a.getId(), a.getEmployee().getId(), a.getAttendanceDate(), a.getStatus());
    }
}