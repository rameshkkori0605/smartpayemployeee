package com.example.payroll.repository;

import com.example.payroll.model.PayrollRecord;
import java.util.List;
import java.util.Optional;

public interface PayrollRecordRepository {
    PayrollRecord save(PayrollRecord record);
    List<PayrollRecord> findAll();
    Optional<PayrollRecord> findById(Long id);
    Optional<PayrollRecord> findByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year);
    List<PayrollRecord> findByEmployeeId(Long employeeId);
}
