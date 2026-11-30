package com.example.payroll;

import com.example.payroll.model.User;
import com.example.payroll.repository.InMemoryRepositories;
import com.example.payroll.service.AttendanceService;
import com.example.payroll.service.AuthService;
import com.example.payroll.service.DataSeeder;
import com.example.payroll.service.EmployeeService;
import com.example.payroll.service.PayrollService;

import java.util.Optional;

/**
 * Self-contained unit test suite for authentication, password hashing, and session lifecycle.
 */
public class PayrollAuthTest {

    private static int passed = 0;

    private static void assertTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError("FAILED: " + message);
        }
        passed++;
    }

    public static void main(String[] args) {
        // 1. Password hashing & verification
        String hash = AuthService.hashPassword("admin123");
        assertTrue(hash.startsWith("pbkdf2$"), "Password hash must use PBKDF2 prefix");
        assertTrue(!hash.contains("admin123"), "Password hash must not contain plaintext password");
        assertTrue(AuthService.verifyPassword("admin123", hash), "Correct password must verify");
        assertTrue(!AuthService.verifyPassword("wrongpass", hash), "Wrong password must fail verification");

        // 2. Seeded user uses hashed password
        var userRepo = new InMemoryRepositories.InMemoryUserRepository();
        var empRepo = new InMemoryRepositories.InMemoryEmployeeRepository();
        var attRepo = new InMemoryRepositories.InMemoryAttendanceRepository();
        var payRepo = new InMemoryRepositories.InMemoryPayrollRecordRepository();
        var payrollService = new PayrollService(empRepo, attRepo, payRepo);
        DataSeeder.seed(userRepo, empRepo, attRepo, payRepo, payrollService);

        Optional<User> adminOpt = userRepo.findByEmail("admin@payroll.com");
        assertTrue(adminOpt.isPresent(), "Admin user must be seeded");
        assertTrue(adminOpt.get().getPassword().startsWith("pbkdf2$"), "Seeded admin password must be hashed");

        // 3. Login & session lifecycle
        AuthService authService = new AuthService(userRepo);
        assertTrue(authService.login("admin@payroll.com", "wrong").isEmpty(), "Wrong password must fail login");
        assertTrue(authService.login("nobody@payroll.com", "admin123").isEmpty(), "Unknown user must fail login");
        assertTrue(authService.login("", "").isEmpty(), "Blank credentials must fail login");

        Optional<AuthService.Session> sessionOpt = authService.login("admin@payroll.com", "admin123");
        assertTrue(sessionOpt.isPresent(), "Valid credentials must create a session");
        String token = sessionOpt.get().token();
        assertTrue(token != null && token.length() >= 32, "Session token must be cryptographically random");

        // 4. Session validation
        assertTrue(authService.validateSession(token).isPresent(), "Valid token must validate");
        assertTrue(authService.validateSession("invalid-token").isEmpty(), "Invalid token must be rejected");

        // 5. Cookie / Bearer extraction
        assertTrue(token.equals(AuthService.extractToken("foo=bar; PAYROLL_SESSION=" + token + "; x=1", null)),
                "Must extract PAYROLL_SESSION from Cookie header");
        assertTrue(token.equals(AuthService.extractToken(null, "Bearer " + token)),
                "Must extract token from Authorization Bearer header");

        // 6. Logout invalidation
        authService.logout(token);
        assertTrue(authService.validateSession(token).isEmpty(), "Logged out token must be invalidated");

        System.out.println("ALL " + passed + " AUTH & SECURITY UNIT TESTS PASSED!");
    }
}

