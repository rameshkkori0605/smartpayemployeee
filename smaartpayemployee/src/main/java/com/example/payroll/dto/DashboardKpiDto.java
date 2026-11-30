package com.example.payroll.dto;

import java.math.BigDecimal;

public class DashboardKpiDto {
    private long activeEmployees;
    private BigDecimal totalGrossPayroll = BigDecimal.ZERO;
    private BigDecimal totalDeductions = BigDecimal.ZERO;
    private BigDecimal totalNetSalary = BigDecimal.ZERO;

    public DashboardKpiDto() {}

    public DashboardKpiDto(long activeEmployees, BigDecimal totalGrossPayroll, BigDecimal totalDeductions, BigDecimal totalNetSalary) {
        this.activeEmployees = activeEmployees;
        this.totalGrossPayroll = totalGrossPayroll;
        this.totalDeductions = totalDeductions;
        this.totalNetSalary = totalNetSalary;
    }

    public long getActiveEmployees() { return activeEmployees; }
    public void setActiveEmployees(long activeEmployees) { this.activeEmployees = activeEmployees; }

    public BigDecimal getTotalGrossPayroll() { return totalGrossPayroll; }
    public void setTotalGrossPayroll(BigDecimal totalGrossPayroll) { this.totalGrossPayroll = totalGrossPayroll; }

    public BigDecimal getTotalDeductions() { return totalDeductions; }
    public void setTotalDeductions(BigDecimal totalDeductions) { this.totalDeductions = totalDeductions; }

    public BigDecimal getTotalNetSalary() { return totalNetSalary; }
    public void setTotalNetSalary(BigDecimal totalNetSalary) { this.totalNetSalary = totalNetSalary; }
}
