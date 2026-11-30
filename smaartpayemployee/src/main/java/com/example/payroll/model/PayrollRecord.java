package com.example.payroll.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayrollRecord {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String employeeCustomId;
    private Integer month;
    private Integer year;
    private BigDecimal grossSalary;
    private BigDecimal lopDeduction;
    private BigDecimal pf;
    private BigDecimal pt;
    private BigDecimal tds;
    private BigDecimal totalDeductions;
    private BigDecimal netSalary;
    private String netSalaryWords;
    private LocalDateTime generatedAt = LocalDateTime.now();

    public PayrollRecord() {}

    public PayrollRecord(Long id, Long employeeId, String employeeName, String employeeCustomId,
                         Integer month, Integer year, BigDecimal grossSalary, BigDecimal lopDeduction,
                         BigDecimal pf, BigDecimal pt, BigDecimal tds, BigDecimal totalDeductions,
                         BigDecimal netSalary, String netSalaryWords) {
        this.id = id;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.employeeCustomId = employeeCustomId;
        this.month = month;
        this.year = year;
        this.grossSalary = grossSalary;
        this.lopDeduction = lopDeduction;
        this.pf = pf;
        this.pt = pt;
        this.tds = tds;
        this.totalDeductions = totalDeductions;
        this.netSalary = netSalary;
        this.netSalaryWords = netSalaryWords;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public String getEmployeeCustomId() { return employeeCustomId; }
    public void setEmployeeCustomId(String employeeCustomId) { this.employeeCustomId = employeeCustomId; }

    public Integer getMonth() { return month; }
    public void setMonth(Integer month) { this.month = month; }

    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }

    public BigDecimal getGrossSalary() { return grossSalary; }
    public void setGrossSalary(BigDecimal grossSalary) { this.grossSalary = grossSalary; }

    public BigDecimal getLopDeduction() { return lopDeduction; }
    public void setLopDeduction(BigDecimal lopDeduction) { this.lopDeduction = lopDeduction; }

    public BigDecimal getPf() { return pf; }
    public void setPf(BigDecimal pf) { this.pf = pf; }

    public BigDecimal getPt() { return pt; }
    public void setPt(BigDecimal pt) { this.pt = pt; }

    public BigDecimal getTds() { return tds; }
    public void setTds(BigDecimal tds) { this.tds = tds; }

    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal totalDeductions) { this.totalDeductions = totalDeductions; }

    public BigDecimal getNetSalary() { return netSalary; }
    public void setNetSalary(BigDecimal netSalary) { this.netSalary = netSalary; }

    public String getNetSalaryWords() { return netSalaryWords; }
    public void setNetSalaryWords(String netSalaryWords) { this.netSalaryWords = netSalaryWords; }

    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
}
