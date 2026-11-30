package week_3.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import week_3.dto.ApiDtos.AttendanceRequest;
import week_3.dto.ApiDtos.AttendanceResponse;
import week_3.model.Attendance;
import week_3.model.Employee;
import week_3.repo.AttendanceRepository;
import week_3.repo.EmployeeRepository;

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
        Employee e = employees.findById(r.employeeId()).orElseThrow(() -> new EntityNotFoundException("Employee not found"));
        Attendance a = repo.save(new Attendance(e, r.attendanceDate(), r.status()));
        return map(a);
    }

    @Transactional(readOnly = true)
    public List<AttendanceResponse> list(Long id) {
        if (!employees.existsById(id)) throw new EntityNotFoundException("Employee not found");
        return repo.findByEmployeeIdOrderByAttendanceDateDesc(id).stream().map(this::map).toList();
    }

    private AttendanceResponse map(Attendance a) {
        return new AttendanceResponse(a.getId(), a.getEmployee().getId(), a.getAttendanceDate(), a.getStatus());
    }
}