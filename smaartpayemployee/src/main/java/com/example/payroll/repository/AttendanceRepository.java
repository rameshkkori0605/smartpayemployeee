package com.example.payroll.repository;

import com.example.payroll.model.Attendance;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository {
    Attendance save(Attendance attendance);
    List<Attendance> findAll();
    Optional<Attendance> findById(Long id);
    Optional<Attendance> findByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year);
    List<Attendance> findByEmployeeId(Long employeeId);
}
