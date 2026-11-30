package com.example.payroll.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PayrollDto {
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
    private LocalDateTime generatedAt;

    public PayrollDto() {}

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
