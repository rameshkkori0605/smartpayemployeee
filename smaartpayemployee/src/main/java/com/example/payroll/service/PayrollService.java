package com.example.payroll.service;

import com.example.payroll.dto.PayrollDto;
import com.example.payroll.model.Attendance;
import com.example.payroll.model.Employee;
import com.example.payroll.model.PayrollRecord;
import com.example.payroll.repository.AttendanceRepository;
import com.example.payroll.repository.EmployeeRepository;
import com.example.payroll.repository.PayrollRecordRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class PayrollService {

    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final PayrollRecordRepository payrollRecordRepository;

    public PayrollService(EmployeeRepository employeeRepository,
                          AttendanceRepository attendanceRepository,
                          PayrollRecordRepository payrollRecordRepository) {
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.payrollRecordRepository = payrollRecordRepository;
    }

    public synchronized PayrollDto generatePayroll(Long employeeId, Integer month, Integer year) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("Employee not found with ID: " + employeeId));

        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new IllegalStateException("Cannot process payroll for inactive employee.");
        }

        // Duplicate prevention check
        Optional<PayrollRecord> existing = payrollRecordRepository.findByEmployeeIdAndMonthAndYear(employeeId, month, year);
        if (existing.isPresent()) {
            throw new IllegalStateException("Payroll record already exists for " + employee.getFullName() + " for month " + month + "/" + year);
        }

        // Retrieve attendance or fallback to standard 30 working days / 0 leaves
        Attendance attendance = attendanceRepository.findByEmployeeIdAndMonthAndYear(employeeId, month, year)
                .orElseGet(() -> new Attendance(null, employeeId, employee.getFullName(), month, year, 30, 30, 0, BigDecimal.ZERO));

        int workingDays = attendance.getTotalWorkingDays() != null && attendance.getTotalWorkingDays() > 0 ? attendance.getTotalWorkingDays() : 30;
        int unpaidLeaves = attendance.getUnpaidLeaves() != null ? attendance.getUnpaidLeaves() : 0;
        BigDecimal otHours = attendance.getOvertimeHours() != null ? attendance.getOvertimeHours() : BigDecimal.ZERO;

        BigDecimal basic = employee.getBasicSalary();
        BigDecimal hra = employee.getHra();
        BigDecimal allowances = employee.getSpecialAllowances();

        // Overtime rate = (Basic / Total Working Days) * 1.5
        BigDecimal perDayBasic = basic.divide(BigDecimal.valueOf(workingDays), 4, RoundingMode.HALF_UP);
        BigDecimal hourlyRate = perDayBasic.divide(BigDecimal.valueOf(8), 4, RoundingMode.HALF_UP);
        BigDecimal overtimePay = hourlyRate.multiply(otHours).multiply(BigDecimal.valueOf(1.5)).setScale(2, RoundingMode.HALF_UP);

        // 1. Gross Salary = Basic + HRA + Special Allowances + Overtime Pay
        BigDecimal grossSalary = basic.add(hra).add(allowances).add(overtimePay).setScale(2, RoundingMode.HALF_UP);

        // 2. LOP Deduction = (Gross Salary / Total Working Days) * Unpaid Leaves
        BigDecimal perDayGross = grossSalary.divide(BigDecimal.valueOf(workingDays), 4, RoundingMode.HALF_UP);
        BigDecimal lopDeduction = perDayGross.multiply(BigDecimal.valueOf(unpaidLeaves)).setScale(2, RoundingMode.HALF_UP);

        // 3. Provident Fund (PF) = 12% of Basic Salary
        BigDecimal pf = basic.multiply(new BigDecimal("0.12")).setScale(2, RoundingMode.HALF_UP);

        // 4. Professional Tax (PT) = Fixed statutory slab (e.g. 200.00)
        BigDecimal pt = new BigDecimal("200.00");

        // 5. Income Tax (TDS) = Progressive tax calculation based on annual gross
        BigDecimal annualGross = grossSalary.multiply(BigDecimal.valueOf(12));
        BigDecimal annualTax = calculateProgressiveTax(annualGross);
        BigDecimal tds = annualTax.divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        // 6. Total Deductions = LOP + PF + PT + TDS
        BigDecimal totalDeductions = lopDeduction.add(pf).add(pt).add(tds).setScale(2, RoundingMode.HALF_UP);

        // 7. Net In-Hand Salary = Gross Salary - Total Deductions
        BigDecimal netSalary = grossSalary.subtract(totalDeductions).setScale(2, RoundingMode.HALF_UP);

        String netSalaryWords = convertToWords(netSalary);

        PayrollRecord record = new PayrollRecord();
        record.setEmployeeId(employee.getId());
        record.setEmployeeName(employee.getFullName());
        record.setEmployeeCustomId(employee.getEmployeeId());
        record.setMonth(month);
        record.setYear(year);
        record.setGrossSalary(grossSalary);
        record.setLopDeduction(lopDeduction);
        record.setPf(pf);
        record.setPt(pt);
        record.setTds(tds);
        record.setTotalDeductions(totalDeductions);
        record.setNetSalary(netSalary);
        record.setNetSalaryWords(netSalaryWords);

        PayrollRecord saved = payrollRecordRepository.save(record);
        return toDto(saved);
    }

    private BigDecimal calculateProgressiveTax(BigDecimal annualIncome) {
        BigDecimal tax = BigDecimal.ZERO;
        BigDecimal slab1 = new BigDecimal("250000");
        BigDecimal slab2 = new BigDecimal("500000");
        BigDecimal slab3 = new BigDecimal("1000000");

        if (annualIncome.compareTo(slab3) > 0) {
            tax = tax.add(annualIncome.subtract(slab3).multiply(new BigDecimal("0.30")));
            tax = tax.add(new BigDecimal("100000")); // 20% of (1000000 - 500000)
            tax = tax.add(new BigDecimal("12500"));  // 5% of (500000 - 250000)
        } else if (annualIncome.compareTo(slab2) > 0) {
            tax = tax.add(annualIncome.subtract(slab2).multiply(new BigDecimal("0.20")));
            tax = tax.add(new BigDecimal("12500"));
        } else if (annualIncome.compareTo(slab1) > 0) {
            tax = tax.add(annualIncome.subtract(slab1).multiply(new BigDecimal("0.05")));
        }
        return tax.setScale(2, RoundingMode.HALF_UP);
    }

    public Optional<PayrollDto> getPayroll(Long employeeId, Integer month, Integer year) {
        return payrollRecordRepository.findByEmployeeIdAndMonthAndYear(employeeId, month, year)
                .map(this::toDto);
    }

    public List<PayrollDto> getAllPayrolls() {
        return payrollRecordRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private PayrollDto toDto(PayrollRecord r) {
        PayrollDto dto = new PayrollDto();
        dto.setId(r.getId());
        dto.setEmployeeId(r.getEmployeeId());
        dto.setEmployeeName(r.getEmployeeName());
        dto.setEmployeeCustomId(r.getEmployeeCustomId());
        dto.setMonth(r.getMonth());
        dto.setYear(r.getYear());
        dto.setGrossSalary(r.getGrossSalary());
        dto.setLopDeduction(r.getLopDeduction());
        dto.setPf(r.getPf());
        dto.setPt(r.getPt());
        dto.setTds(r.getTds());
        dto.setTotalDeductions(r.getTotalDeductions());
        dto.setNetSalary(r.getNetSalary());
        dto.setNetSalaryWords(r.getNetSalaryWords());
        dto.setGeneratedAt(r.getGeneratedAt());
        return dto;
    }

    public static String convertToWords(BigDecimal amount) {
        long value = amount.setScale(0, RoundingMode.HALF_UP).longValue();
        if (value == 0) return "Zero Rupees Only";

        final String[] units = { "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
                "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen" };
        final String[] tens = { "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety" };

        java.util.function.LongFunction<String> helper = new java.util.function.LongFunction<>() {
            @Override
            public String apply(long n) {
                if (n == 0) return "";
                if (n < 20) return units[(int) n] + " ";
                if (n < 100) return tens[(int) (n / 10)] + " " + units[(int) (n % 10)] + " ";
                return units[(int) (n / 100)] + " Hundred " + apply(n % 100);
            }
        };

        StringBuilder sb = new StringBuilder();
        if (value >= 10000000) {
            sb.append(helper.apply(value / 10000000)).append("Crore ");
            value %= 10000000;
        }
        if (value >= 100000) {
            sb.append(helper.apply(value / 100000)).append("Lakh ");
            value %= 100000;
        }
        if (value >= 1000) {
            sb.append(helper.apply(value / 1000)).append("Thousand ");
            value %= 1000;
        }
        if (value > 0) {
            sb.append(helper.apply(value));
        }
        return sb.toString().trim().replaceAll("\\s+", " ") + " Rupees Only";
    }
}
