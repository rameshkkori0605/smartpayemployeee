package com.example.payroll.model;

import java.math.BigDecimal;

public class Attendance {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private Integer month;
    private Integer year;
    private Integer totalWorkingDays;
    private Integer daysPresent;
    private Integer unpaidLeaves;
    private BigDecimal overtimeHours = BigDecimal.ZERO;

    public Attendance() {}

    public Attendance(Long id, Long employeeId, String employeeName, Integer month, Integer year,
                      Integer totalWorkingDays, Integer daysPresent, Integer unpaidLeaves, BigDecimal overtimeHours) {
        this.id = id;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.month = month;
        this.year = year;
        this.totalWorkingDays = totalWorkingDays;
        this.daysPresent = daysPresent;
        this.unpaidLeaves = unpaidLeaves;
        this.overtimeHours = overtimeHours != null ? overtimeHours : BigDecimal.ZERO;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getEmployeeId() { return employeeId; }
    public void setEmployeeId(Long employeeId) { this.employeeId = employeeId; }

    public String getEmployeeName() { return employeeName; }
    public void setEmployeeName(String employeeName) { this.employeeName = employeeName; }

    public Integer getMonth() { return month; }
    public void setMonth(Integer month) { this.month = month; }

    public Integer getYear() { return year; }
    public void setYear(Integer year) { this.year = year; }

    public Integer getTotalWorkingDays() { return totalWorkingDays; }
    public void setTotalWorkingDays(Integer totalWorkingDays) { this.totalWorkingDays = totalWorkingDays; }

    public Integer getDaysPresent() { return daysPresent; }
    public void setDaysPresent(Integer daysPresent) { this.daysPresent = daysPresent; }

    public Integer getUnpaidLeaves() { return unpaidLeaves; }
    public void setUnpaidLeaves(Integer unpaidLeaves) { this.unpaidLeaves = unpaidLeaves; }

    public BigDecimal getOvertimeHours() { return overtimeHours; }
    public void setOvertimeHours(BigDecimal overtimeHours) { this.overtimeHours = overtimeHours; }
}
