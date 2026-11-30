package com.example.payroll.repository;

import com.example.payroll.model.Attendance;
import com.example.payroll.model.Employee;
import com.example.payroll.model.PayrollRecord;
import com.example.payroll.model.User;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryRepositories {

    public static class InMemoryUserRepository implements UserRepository {
        private final Map<Long, User> storage = new ConcurrentHashMap<>();
        private final AtomicLong idGen = new AtomicLong(1);

        @Override
        public User save(User user) {
            if (user.getId() == null) {
                user.setId(idGen.getAndIncrement());
            }
            storage.put(user.getId(), user);
            return user;
        }

        @Override
        public Optional<User> findByEmail(String email) {
            return storage.values().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase(email))
                    .findFirst();
        }

        @Override
        public Optional<User> findById(Long id) {
            return Optional.ofNullable(storage.get(id));
        }
    }

    public static class InMemoryEmployeeRepository implements EmployeeRepository {
        private final Map<Long, Employee> storage = new ConcurrentHashMap<>();
        private final AtomicLong idGen = new AtomicLong(1);

        @Override
        public Employee save(Employee employee) {
            if (employee.getId() == null) {
                employee.setId(idGen.getAndIncrement());
            }
            storage.put(employee.getId(), employee);
            return employee;
        }

        @Override
        public List<Employee> findAll() {
            return new ArrayList<>(storage.values());
        }

        @Override
        public Optional<Employee> findById(Long id) {
            return Optional.ofNullable(storage.get(id));
        }

        @Override
        public Optional<Employee> findByEmployeeId(String employeeId) {
            return storage.values().stream()
                    .filter(e -> e.getEmployeeId().equalsIgnoreCase(employeeId))
                    .findFirst();
        }

        @Override
        public Optional<Employee> findByEmail(String email) {
            return storage.values().stream()
                    .filter(e -> e.getEmail().equalsIgnoreCase(email))
                    .findFirst();
        }

        @Override
        public void deleteById(Long id) {
            storage.remove(id);
        }
    }

    public static class InMemoryAttendanceRepository implements AttendanceRepository {
        private final Map<Long, Attendance> storage = new ConcurrentHashMap<>();
        private final AtomicLong idGen = new AtomicLong(1);

        @Override
        public Attendance save(Attendance attendance) {
            if (attendance.getId() == null) {
                attendance.setId(idGen.getAndIncrement());
            }
            storage.put(attendance.getId(), attendance);
            return attendance;
        }

        @Override
        public List<Attendance> findAll() {
            return new ArrayList<>(storage.values());
        }

        @Override
        public Optional<Attendance> findById(Long id) {
            return Optional.ofNullable(storage.get(id));
        }

        @Override
        public Optional<Attendance> findByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year) {
            return storage.values().stream()
                    .filter(a -> Objects.equals(a.getEmployeeId(), employeeId)
                            && Objects.equals(a.getMonth(), month)
                            && Objects.equals(a.getYear(), year))
                    .findFirst();
        }

        @Override
        public List<Attendance> findByEmployeeId(Long employeeId) {
            return storage.values().stream()
                    .filter(a -> Objects.equals(a.getEmployeeId(), employeeId))
                    .toList();
        }
    }

    public static class InMemoryPayrollRecordRepository implements PayrollRecordRepository {
        private final Map<Long, PayrollRecord> storage = new ConcurrentHashMap<>();
        private final AtomicLong idGen = new AtomicLong(1);

        @Override
        public PayrollRecord save(PayrollRecord record) {
            if (record.getId() == null) {
                record.setId(idGen.getAndIncrement());
            }
            storage.put(record.getId(), record);
            return record;
        }

        @Override
        public List<PayrollRecord> findAll() {
            return new ArrayList<>(storage.values());
        }

        @Override
        public Optional<PayrollRecord> findById(Long id) {
            return Optional.ofNullable(storage.get(id));
        }

        @Override
        public Optional<PayrollRecord> findByEmployeeIdAndMonthAndYear(Long employeeId, Integer month, Integer year) {
            return storage.values().stream()
                    .filter(r -> Objects.equals(r.getEmployeeId(), employeeId)
                            && Objects.equals(r.getMonth(), month)
                            && Objects.equals(r.getYear(), year))
                    .findFirst();
        }

        @Override
        public List<PayrollRecord> findByEmployeeId(Long employeeId) {
            return storage.values().stream()
                    .filter(r -> Objects.equals(r.getEmployeeId(), employeeId))
                    .toList();
        }
    }
}
