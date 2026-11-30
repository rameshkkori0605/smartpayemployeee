package com.example.payroll.service;

import com.example.payroll.model.Attendance;
import com.example.payroll.model.Employee;
import com.example.payroll.model.User;
import com.example.payroll.repository.AttendanceRepository;
import com.example.payroll.repository.EmployeeRepository;
import com.example.payroll.repository.PayrollRecordRepository;
import com.example.payroll.repository.UserRepository;

import java.math.BigDecimal;
import java.time.LocalDate;

public class DataSeeder {

    public static void seed(UserRepository userRepository,
                            EmployeeRepository employeeRepository,
                            AttendanceRepository attendanceRepository,
                            PayrollRecordRepository payrollRecordRepository,
                            PayrollService payrollService) {

        // 1. Seed Admin User with PBKDF2 hashed password
        if (userRepository.findByEmail("admin@payroll.com").isEmpty()) {
            User admin = new User(1L, "admin@payroll.com", AuthService.hashPassword("admin123"), "ROLE_ADMIN");
            userRepository.save(admin);
            System.out.println("[DataSeeder] Seeded default Admin user: admin@payroll.com");
        }

        // 2. Seed Default Employees if empty
        if (employeeRepository.findAll().isEmpty()) {
            Employee emp1 = new Employee(1L, "EMP-1001", "Rajesh Sharma", "rajesh.sharma@payroll.com",
                    "+91 98765 43210", "Engineering", "Senior Software Architect",
                    LocalDate.of(2022, 3, 15), "109823478912", "HDFC0001234", "ABCDE1234F",
                    new BigDecimal("75000.00"), new BigDecimal("30000.00"), new BigDecimal("15000.00"), true);
            employeeRepository.save(emp1);

            Employee emp2 = new Employee(2L, "EMP-1002", "Priya Verma", "priya.verma@payroll.com",
                    "+91 98111 22334", "Human Resources", "HR Operations Lead",
                    LocalDate.of(2023, 1, 10), "982347102938", "ICIC0005678", "PQRSX5678Y",
                    new BigDecimal("50000.00"), new BigDecimal("20000.00"), new BigDecimal("10000.00"), true);
            employeeRepository.save(emp2);

            Employee emp3 = new Employee(3L, "EMP-1003", "Anand Kulkarni", "anand.k@payroll.com",
                    "+91 99223 88441", "Finance & Accounts", "Payroll & Tax Specialist",
                    LocalDate.of(2021, 7, 1), "451239871023", "SBIN0004321", "LMNOP9012Z",
                    new BigDecimal("60000.00"), new BigDecimal("24000.00"), new BigDecimal("12000.00"), true);
            employeeRepository.save(emp3);

            System.out.println("[DataSeeder] Seeded 3 core employee records.");

            // 3. Seed Attendance for Month 11, Year 2026
            attendanceRepository.save(new Attendance(1L, 1L, emp1.getFullName(), 11, 2026, 30, 29, 1, new BigDecimal("4.00")));
            attendanceRepository.save(new Attendance(2L, 2L, emp2.getFullName(), 11, 2026, 30, 30, 0, new BigDecimal("0.00")));
            attendanceRepository.save(new Attendance(3L, 3L, emp3.getFullName(), 11, 2026, 30, 28, 2, new BigDecimal("2.50")));

            System.out.println("[DataSeeder] Seeded attendance records for November 2026.");

            // 4. Generate initial payroll for Rajesh Sharma & Priya Verma
            try {
                payrollService.generatePayroll(1L, 11, 2026);
                payrollService.generatePayroll(2L, 11, 2026);
                System.out.println("[DataSeeder] Seeded verified initial payroll records.");
            } catch (Exception e) {
                System.err.println("[DataSeeder] Initial payroll warning: " + e.getMessage());
            }
        }
    }
}
