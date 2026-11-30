package com.example.payroll.service;

import com.example.payroll.dto.EmployeeDto;
import com.example.payroll.model.Employee;
import com.example.payroll.repository.EmployeeRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class EmployeeService {

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public EmployeeDto createEmployee(EmployeeDto dto) {
        if (employeeRepository.findByEmployeeId(dto.getEmployeeId()).isPresent()) {
            throw new IllegalArgumentException("Employee ID '" + dto.getEmployeeId() + "' already exists.");
        }
        if (employeeRepository.findByEmail(dto.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email '" + dto.getEmail() + "' is already registered.");
        }

        Employee emp = new Employee();
        emp.setEmployeeId(dto.getEmployeeId());
        emp.setFullName(dto.getFullName());
        emp.setEmail(dto.getEmail());
        emp.setPhone(dto.getPhone());
        emp.setDepartment(dto.getDepartment());
        emp.setDesignation(dto.getDesignation());
        emp.setJoiningDate(dto.getJoiningDate());
        emp.setBankAccount(dto.getBankAccount());
        emp.setIfscCode(dto.getIfscCode());
        emp.setPan(dto.getPan());
        emp.setBasicSalary(dto.getBasicSalary());
        emp.setHra(dto.getHra());
        emp.setSpecialAllowances(dto.getSpecialAllowances());
        emp.setActive(dto.getActive() != null ? dto.getActive() : true);
        emp.setCreatedAt(LocalDateTime.now());
        emp.setUpdatedAt(LocalDateTime.now());

        Employee saved = employeeRepository.save(emp);
        return toDto(saved);
    }

    public List<EmployeeDto> getAllEmployees() {
        return employeeRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public Optional<EmployeeDto> getEmployeeById(Long id) {
        return employeeRepository.findById(id).map(this::toDto);
    }

    public Optional<EmployeeDto> updateEmployee(Long id, EmployeeDto dto) {
        return employeeRepository.findById(id).map(existing -> {
            existing.setFullName(dto.getFullName());
            existing.setEmail(dto.getEmail());
            existing.setPhone(dto.getPhone());
            existing.setDepartment(dto.getDepartment());
            existing.setDesignation(dto.getDesignation());
            existing.setJoiningDate(dto.getJoiningDate());
            existing.setBankAccount(dto.getBankAccount());
            existing.setIfscCode(dto.getIfscCode());
            existing.setPan(dto.getPan());
            existing.setBasicSalary(dto.getBasicSalary());
            existing.setHra(dto.getHra());
            existing.setSpecialAllowances(dto.getSpecialAllowances());
            if (dto.getActive() != null) {
                existing.setActive(dto.getActive());
            }
            existing.setUpdatedAt(LocalDateTime.now());
            return toDto(employeeRepository.save(existing));
        });
    }

    public boolean toggleActive(Long id) {
        return employeeRepository.findById(id).map(emp -> {
            emp.setActive(!Boolean.TRUE.equals(emp.getActive()));
            emp.setUpdatedAt(LocalDateTime.now());
            employeeRepository.save(emp);
            return emp.getActive();
        }).orElse(false);
    }

    public EmployeeDto toDto(Employee e) {
        EmployeeDto dto = new EmployeeDto();
        dto.setId(e.getId());
        dto.setEmployeeId(e.getEmployeeId());
        dto.setFullName(e.getFullName());
        dto.setEmail(e.getEmail());
        dto.setPhone(e.getPhone());
        dto.setDepartment(e.getDepartment());
        dto.setDesignation(e.getDesignation());
        dto.setJoiningDate(e.getJoiningDate());
        dto.setBankAccount(e.getBankAccount());
        dto.setIfscCode(e.getIfscCode());
        dto.setPan(e.getPan());
        dto.setBasicSalary(e.getBasicSalary());
        dto.setHra(e.getHra());
        dto.setSpecialAllowances(e.getSpecialAllowances());
        dto.setActive(e.getActive());
        return dto;
    }
}
