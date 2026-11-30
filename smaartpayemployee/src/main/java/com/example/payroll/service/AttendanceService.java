package com.example.payroll.service;

import com.example.payroll.dto.AttendanceDto;
import com.example.payroll.model.Attendance;
import com.example.payroll.model.Employee;
import com.example.payroll.repository.AttendanceRepository;
import com.example.payroll.repository.EmployeeRepository;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class AttendanceService {

    private final AttendanceRepository attendanceRepository;
    private final EmployeeRepository employeeRepository;

    public AttendanceService(AttendanceRepository attendanceRepository, EmployeeRepository employeeRepository) {
        this.attendanceRepository = attendanceRepository;
        this.employeeRepository = employeeRepository;
    }

    public AttendanceDto recordAttendance(AttendanceDto dto) {
        Employee emp = employeeRepository.findById(dto.getEmployeeId())
                .orElseThrow(() -> new IllegalArgumentException("Employee not found with ID: " + dto.getEmployeeId()));

        Optional<Attendance> existing = attendanceRepository.findByEmployeeIdAndMonthAndYear(emp.getId(), dto.getMonth(), dto.getYear());
        Attendance att = existing.orElseGet(Attendance::new);

        att.setEmployeeId(emp.getId());
        att.setEmployeeName(emp.getFullName());
        att.setMonth(dto.getMonth());
        att.setYear(dto.getYear());
        att.setTotalWorkingDays(dto.getTotalWorkingDays());
        att.setDaysPresent(dto.getDaysPresent());
        att.setUnpaidLeaves(dto.getUnpaidLeaves());
        att.setOvertimeHours(dto.getOvertimeHours());

        Attendance saved = attendanceRepository.save(att);
        return toDto(saved);
    }

    public Optional<AttendanceDto> getAttendance(Long employeeId, Integer month, Integer year) {
        return attendanceRepository.findByEmployeeIdAndMonthAndYear(employeeId, month, year)
                .map(this::toDto);
    }

    public List<AttendanceDto> getAllAttendance() {
        return attendanceRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private AttendanceDto toDto(Attendance a) {
        AttendanceDto dto = new AttendanceDto();
        dto.setId(a.getId());
        dto.setEmployeeId(a.getEmployeeId());
        dto.setEmployeeName(a.getEmployeeName());
        dto.setMonth(a.getMonth());
        dto.setYear(a.getYear());
        dto.setTotalWorkingDays(a.getTotalWorkingDays());
        dto.setDaysPresent(a.getDaysPresent());
        dto.setUnpaidLeaves(a.getUnpaidLeaves());
        dto.setOvertimeHours(a.getOvertimeHours());
        return dto;
    }
}
