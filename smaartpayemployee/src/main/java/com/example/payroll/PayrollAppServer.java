package com.example.payroll;

import com.example.payroll.dto.*;
import com.example.payroll.model.Attendance;
import com.example.payroll.model.Employee;
import com.example.payroll.model.PayrollRecord;
import com.example.payroll.model.User;
import com.example.payroll.repository.InMemoryRepositories;
import com.example.payroll.service.AttendanceService;
import com.example.payroll.service.AuthService;
import com.example.payroll.service.DataSeeder;
import com.example.payroll.service.EmployeeService;
import com.example.payroll.service.PayrollService;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.*;
import java.math.BigDecimal;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.Executors;

public class PayrollAppServer {

    private static final int PORT = 8080;
    private static InMemoryRepositories.InMemoryUserRepository userRepository;
    private static InMemoryRepositories.InMemoryEmployeeRepository employeeRepository;
    private static InMemoryRepositories.InMemoryAttendanceRepository attendanceRepository;
    private static InMemoryRepositories.InMemoryPayrollRecordRepository payrollRecordRepository;

    private static EmployeeService employeeService;
    private static AttendanceService attendanceService;
    private static PayrollService payrollService;
    private static AuthService authService;

    private static String staticBaseDir = "src/main/resources/static";

    public static void main(String[] args) throws IOException {
        // Resolve static folder
        Path staticPath = Paths.get(staticBaseDir).toAbsolutePath();
        if (!Files.exists(staticPath)) {
            // Check relative
            staticBaseDir = "src/main/resources/static";
        }

        // Initialize Data Repositories and Services
        userRepository = new InMemoryRepositories.InMemoryUserRepository();
        employeeRepository = new InMemoryRepositories.InMemoryEmployeeRepository();
        attendanceRepository = new InMemoryRepositories.InMemoryAttendanceRepository();
        payrollRecordRepository = new InMemoryRepositories.InMemoryPayrollRecordRepository();

        employeeService = new EmployeeService(employeeRepository);
        attendanceService = new AttendanceService(attendanceRepository, employeeRepository);
        payrollService = new PayrollService(employeeRepository, attendanceRepository, payrollRecordRepository);
        authService = new AuthService(userRepository);

        // Seed default records
        DataSeeder.seed(userRepository, employeeRepository, attendanceRepository, payrollRecordRepository, payrollService);

        // Start HTTP Server
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
        server.setExecutor(Executors.newFixedThreadPool(16));

        // Routes
        server.createContext("/", new StaticFileHandler());
        server.createContext("/api/login", new AuthHandler());
        server.createContext("/api/me", new MeHandler());
        server.createContext("/api/logout", new LogoutHandler());
        server.createContext("/logout", new LogoutHandler());
        server.createContext("/api/dashboard/stats", new DashboardStatsHandler());
        server.createContext("/api/employees", new EmployeeApiHandler());
        server.createContext("/api/attendance", new AttendanceApiHandler());
        server.createContext("/api/payroll", new PayrollApiHandler());

        server.start();

        System.out.println("==================================================================");
        System.out.println("  PAYMASTER EMPLOYEE PAYROLL MANAGEMENT SYSTEM IS ONLINE!         ");
        System.out.println("  Localhost Access URL: http://localhost:" + PORT + "/login.html  ");
        System.out.println("  Admin Login: admin@payroll.com / admin123                       ");
        System.out.println("==================================================================");
    }

    // --- Helpers ---
    private static void setSecurityHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("X-Frame-Options", "SAMEORIGIN");
        exchange.getResponseHeaders().set("Referrer-Policy", "strict-origin-when-cross-origin");
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        setSecurityHeaders(exchange);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-store");
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static Optional<AuthService.Session> authenticate(HttpExchange exchange) {
        String cookieHeader = exchange.getRequestHeaders().getFirst("Cookie");
        String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
        String token = AuthService.extractToken(cookieHeader, authHeader);
        return authService.validateSession(token);
    }

    private static AuthService.Session requireAuth(HttpExchange exchange) throws IOException {
        Optional<AuthService.Session> session = authenticate(exchange);
        if (session.isEmpty()) {
            sendJsonResponse(exchange, 401, "{\"success\":false,\"error\":\"Authentication required\"}");
            return null;
        }
        return session.get();
    }

    private static void setSessionCookie(HttpExchange exchange, String token, long maxAgeSeconds) {
        String cookie = String.format(
                "%s=%s; Path=/; HttpOnly; SameSite=Lax; Max-Age=%d",
                AuthService.SESSION_COOKIE_NAME, token, maxAgeSeconds
        );
        exchange.getResponseHeaders().add("Set-Cookie", cookie);
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             ByteArrayOutputStream bos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[1024];
            int len;
            while ((len = is.read(buf)) != -1) {
                bos.write(buf, 0, len);
            }
            return bos.toString(StandardCharsets.UTF_8);
        }
    }

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null || query.isBlank()) return map;
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            int idx = pair.indexOf("=");
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            }
        }
        return map;
    }

    private static String extractJsonField(String json, String field) {
        String pattern = "\"" + field + "\"\\s*:\\s*";
        int start = json.indexOf("\"" + field + "\"");
        if (start == -1) return null;
        int colon = json.indexOf(":", start);
        if (colon == -1) return null;
        int valStart = colon + 1;
        while (valStart < json.length() && Character.isWhitespace(json.charAt(valStart))) valStart++;
        if (valStart >= json.length()) return null;

        if (json.charAt(valStart) == '"') {
            int end = json.indexOf('"', valStart + 1);
            return end != -1 ? json.substring(valStart + 1, end) : null;
        } else {
            int end = valStart;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}' && json.charAt(end) != ']') end++;
            return json.substring(valStart, end).trim();
        }
    }

    // --- Static File Handler ---
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/") || path.equals("/login")) {
                if ("POST".equalsIgnoreCase(exchange.getRequestMethod()) && path.equals("/login")) {
                    new AuthHandler().handle(exchange);
                    return;
                }
                exchange.getResponseHeaders().set("Location", "/login.html");
                exchange.sendResponseHeaders(302, -1);
                return;
            }

            if (path.startsWith("/")) path = path.substring(1);
            Path basePath = Paths.get(staticBaseDir).toAbsolutePath().normalize();
            Path filePath = basePath.resolve(path).normalize();

            if (!filePath.startsWith(basePath) || !Files.exists(filePath) || Files.isDirectory(filePath)) {
                String notFound = "<h1>404 Not Found</h1><p>File not found.</p>";
                setSecurityHeaders(exchange);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(404, notFound.length());
                try (OutputStream os = exchange.getResponseBody()) { os.write(notFound.getBytes(StandardCharsets.UTF_8)); }
                return;
            }

            String contentType = "text/html; charset=UTF-8";
            if (path.endsWith(".css")) contentType = "text/css; charset=UTF-8";
            else if (path.endsWith(".js")) contentType = "application/javascript; charset=UTF-8";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (path.endsWith(".svg")) contentType = "image/svg+xml";

            byte[] bytes = Files.readAllBytes(filePath);
            setSecurityHeaders(exchange);
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
    }

    // --- Auth Handler ---
    static class AuthHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = readRequestBody(exchange);
                String email = extractJsonField(body, "email");
                String password = extractJsonField(body, "password");

                if (email == null) {
                    Map<String, String> form = parseQueryParams(body);
                    email = form.get("username");
                    password = form.get("password");
                }

                Optional<AuthService.Session> sessionOpt = authService.login(email, password);
                if (sessionOpt.isPresent()) {
                    AuthService.Session session = sessionOpt.get();
                    setSessionCookie(exchange, session.token(), AuthService.getSessionTtlSeconds());
                    String json = String.format(
                            "{\"success\":true,\"message\":\"Login successful\",\"data\":{\"email\":\"%s\",\"role\":\"%s\"}}",
                            escape(session.email()), escape(session.role())
                    );
                    sendJsonResponse(exchange, 200, json);
                } else {
                    String json = "{\"success\":false,\"message\":\"Invalid email or password.\"}";
                    sendJsonResponse(exchange, 401, json);
                }
            } else {
                sendJsonResponse(exchange, 405, "{\"error\":\"Method not allowed\"}");
            }
        }
    }

    static class MeHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            AuthService.Session session = requireAuth(exchange);
            if (session == null) return;
            String json = String.format(
                    "{\"authenticated\":true,\"email\":\"%s\",\"role\":\"%s\"}",
                    escape(session.email()), escape(session.role())
            );
            sendJsonResponse(exchange, 200, json);
        }
    }

    static class LogoutHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String token = AuthService.extractToken(
                    exchange.getRequestHeaders().getFirst("Cookie"),
                    exchange.getRequestHeaders().getFirst("Authorization")
            );
            authService.logout(token);
            setSessionCookie(exchange, "", 0);

            String path = exchange.getRequestURI().getPath();
            if (path.startsWith("/api/")) {
                sendJsonResponse(exchange, 200, "{\"success\":true,\"message\":\"Logged out successfully\"}");
            } else {
                setSecurityHeaders(exchange);
                exchange.getResponseHeaders().set("Location", "/login.html?loggedOut=true");
                exchange.sendResponseHeaders(302, -1);
            }
        }
    }

    // --- Dashboard Stats Handler ---
    static class DashboardStatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            if (requireAuth(exchange) == null) return;
            List<Employee> employees = employeeRepository.findAll();
            long activeCount = employees.stream().filter(e -> Boolean.TRUE.equals(e.getActive())).count();

            List<PayrollRecord> payrolls = payrollRecordRepository.findAll();
            BigDecimal gross = payrolls.stream().map(PayrollRecord::getGrossSalary).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal deductions = payrolls.stream().map(PayrollRecord::getTotalDeductions).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal net = payrolls.stream().map(PayrollRecord::getNetSalary).reduce(BigDecimal.ZERO, BigDecimal::add);

            String json = String.format(Locale.US,
                    "{\"activeEmployees\":%d,\"totalGrossPayroll\":%.2f,\"totalDeductions\":%.2f,\"totalNetSalary\":%.2f}",
                    activeCount, gross, deductions, net);
            sendJsonResponse(exchange, 200, json);
        }
    }

    // --- Employees API Handler ---
    static class EmployeeApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            if (requireAuth(exchange) == null) return;

            if ("GET".equalsIgnoreCase(method)) {
                if (path.matches("/api/employees/\\d+")) {
                    Long id = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
                    Optional<Employee> emp = employeeRepository.findById(id);
                    if (emp.isPresent()) {
                        sendJsonResponse(exchange, 200, employeeToJson(emp.get()));
                    } else {
                        sendJsonResponse(exchange, 404, "{\"error\":\"Employee not found\"}");
                    }
                } else {
                    List<Employee> list = employeeRepository.findAll();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < list.size(); i++) {
                        sb.append(employeeToJson(list.get(i)));
                        if (i < list.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                String body = readRequestBody(exchange);
                Employee emp = parseEmployeeJson(body);
                Employee saved = employeeRepository.save(emp);
                sendJsonResponse(exchange, 201, employeeToJson(saved));
            } else if ("PUT".equalsIgnoreCase(method)) {
                Long id = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
                String body = readRequestBody(exchange);
                Employee emp = parseEmployeeJson(body);
                emp.setId(id);
                Employee saved = employeeRepository.save(emp);
                sendJsonResponse(exchange, 200, employeeToJson(saved));
            } else if ("DELETE".equalsIgnoreCase(method)) {
                Long id = Long.parseLong(path.substring(path.lastIndexOf('/') + 1));
                employeeService.toggleActive(id);
                sendJsonResponse(exchange, 200, "{\"success\":true}");
            }
        }

        private static String employeeToJson(Employee e) {
            return String.format(Locale.US,
                    "{\"id\":%d,\"employeeId\":\"%s\",\"fullName\":\"%s\",\"email\":\"%s\",\"phone\":\"%s\",\"department\":\"%s\",\"designation\":\"%s\",\"joiningDate\":\"%s\",\"bankAccount\":\"%s\",\"ifscCode\":\"%s\",\"pan\":\"%s\",\"basicSalary\":%.2f,\"hra\":%.2f,\"specialAllowances\":%.2f,\"active\":%b}",
                    e.getId(), e.getEmployeeId(), escape(e.getFullName()), escape(e.getEmail()),
                    escape(e.getPhone()), escape(e.getDepartment()), escape(e.getDesignation()),
                    e.getJoiningDate(), escape(e.getBankAccount()), escape(e.getIfscCode()), escape(e.getPan()),
                    e.getBasicSalary(), e.getHra(), e.getSpecialAllowances(), e.getActive());
        }

        private static Employee parseEmployeeJson(String json) {
            Employee e = new Employee();
            String idStr = extractJsonField(json, "id");
            if (idStr != null && !idStr.equals("null")) e.setId(Long.parseLong(idStr));
            e.setEmployeeId(extractJsonField(json, "employeeId"));
            e.setFullName(extractJsonField(json, "fullName"));
            e.setEmail(extractJsonField(json, "email"));
            e.setPhone(extractJsonField(json, "phone"));
            e.setDepartment(extractJsonField(json, "department"));
            e.setDesignation(extractJsonField(json, "designation"));
            String joinStr = extractJsonField(json, "joiningDate");
            e.setJoiningDate(joinStr != null && !joinStr.isBlank() ? LocalDate.parse(joinStr) : LocalDate.now());
            e.setBankAccount(extractJsonField(json, "bankAccount"));
            e.setIfscCode(extractJsonField(json, "ifscCode"));
            e.setPan(extractJsonField(json, "pan"));
            e.setBasicSalary(new BigDecimal(extractJsonField(json, "basicSalary")));
            e.setHra(new BigDecimal(extractJsonField(json, "hra")));
            e.setSpecialAllowances(new BigDecimal(extractJsonField(json, "specialAllowances")));
            String actStr = extractJsonField(json, "active");
            e.setActive(actStr == null || Boolean.parseBoolean(actStr));
            return e;
        }
    }

    // --- Attendance API Handler ---
    static class AttendanceApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            if (requireAuth(exchange) == null) return;

            if ("GET".equalsIgnoreCase(method)) {
                if (path.contains("/employee/")) {
                    String[] parts = path.split("/");
                    // /api/attendance/employee/{empId}/month/{m}/year/{y}
                    Long empId = Long.parseLong(parts[4]);
                    Integer month = Integer.parseInt(parts[6]);
                    Integer year = Integer.parseInt(parts[8]);

                    Optional<Attendance> att = attendanceRepository.findByEmployeeIdAndMonthAndYear(empId, month, year);
                    if (att.isPresent()) {
                        sendJsonResponse(exchange, 200, attendanceToJson(att.get()));
                    } else {
                        sendJsonResponse(exchange, 404, "{\"error\":\"Attendance not found\"}");
                    }
                } else {
                    List<Attendance> list = attendanceRepository.findAll();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < list.size(); i++) {
                        sb.append(attendanceToJson(list.get(i)));
                        if (i < list.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                }
            } else if ("POST".equalsIgnoreCase(method)) {
                String body = readRequestBody(exchange);
                Attendance a = new Attendance();
                a.setEmployeeId(Long.parseLong(extractJsonField(body, "employeeId")));
                a.setMonth(Integer.parseInt(extractJsonField(body, "month")));
                a.setYear(Integer.parseInt(extractJsonField(body, "year")));
                a.setTotalWorkingDays(Integer.parseInt(extractJsonField(body, "totalWorkingDays")));
                a.setDaysPresent(Integer.parseInt(extractJsonField(body, "daysPresent")));
                a.setUnpaidLeaves(Integer.parseInt(extractJsonField(body, "unpaidLeaves")));
                a.setOvertimeHours(new BigDecimal(extractJsonField(body, "overtimeHours")));

                employeeRepository.findById(a.getEmployeeId()).ifPresent(emp -> a.setEmployeeName(emp.getFullName()));
                Attendance saved = attendanceRepository.save(a);
                sendJsonResponse(exchange, 200, attendanceToJson(saved));
            }
        }

        private static String attendanceToJson(Attendance a) {
            return String.format(Locale.US,
                    "{\"id\":%d,\"employeeId\":%d,\"employeeName\":\"%s\",\"month\":%d,\"year\":%d,\"totalWorkingDays\":%d,\"daysPresent\":%d,\"unpaidLeaves\":%d,\"overtimeHours\":%.2f}",
                    a.getId() != null ? a.getId() : 0, a.getEmployeeId(), escape(a.getEmployeeName()),
                    a.getMonth(), a.getYear(), a.getTotalWorkingDays(), a.getDaysPresent(), a.getUnpaidLeaves(), a.getOvertimeHours());
        }
    }

    // --- Payroll API Handler ---
    static class PayrollApiHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            if ("OPTIONS".equalsIgnoreCase(method)) {
                sendJsonResponse(exchange, 200, "{}");
                return;
            }
            if (requireAuth(exchange) == null) return;

            if ("GET".equalsIgnoreCase(method)) {
                if (path.contains("/employee/")) {
                    String[] parts = path.split("/");
                    Long empId = Long.parseLong(parts[4]);
                    Integer month = Integer.parseInt(parts[6]);
                    Integer year = Integer.parseInt(parts[8]);

                    Optional<PayrollRecord> rec = payrollRecordRepository.findByEmployeeIdAndMonthAndYear(empId, month, year);
                    if (rec.isPresent()) {
                        sendJsonResponse(exchange, 200, payrollToJson(rec.get()));
                    } else {
                        sendJsonResponse(exchange, 404, "{\"error\":\"Payroll record not found\"}");
                    }
                } else {
                    List<PayrollRecord> list = payrollRecordRepository.findAll();
                    StringBuilder sb = new StringBuilder("[");
                    for (int i = 0; i < list.size(); i++) {
                        sb.append(payrollToJson(list.get(i)));
                        if (i < list.size() - 1) sb.append(",");
                    }
                    sb.append("]");
                    sendJsonResponse(exchange, 200, sb.toString());
                }
            } else if ("POST".equalsIgnoreCase(method) && path.endsWith("/generate")) {
                Map<String, String> params = parseQueryParams(exchange.getRequestURI().getQuery());
                if (params.isEmpty()) {
                    String body = readRequestBody(exchange);
                    params = parseQueryParams(body);
                }

                try {
                    Long empId = Long.parseLong(params.get("employeeId"));
                    Integer month = Integer.parseInt(params.get("month"));
                    Integer year = Integer.parseInt(params.get("year"));

                    PayrollDto dto = payrollService.generatePayroll(empId, month, year);
                    Optional<PayrollRecord> rec = payrollRecordRepository.findByEmployeeIdAndMonthAndYear(empId, month, year);
                    sendJsonResponse(exchange, 200, payrollToJson(rec.orElseThrow()));
                } catch (IllegalStateException e) {
                    sendJsonResponse(exchange, 409, "{\"message\":\"" + escape(e.getMessage()) + "\"}");
                } catch (Exception e) {
                    sendJsonResponse(exchange, 400, "{\"message\":\"" + escape(e.getMessage()) + "\"}");
                }
            }
        }

        private static String payrollToJson(PayrollRecord r) {
            return String.format(Locale.US,
                    "{\"id\":%d,\"employeeId\":%d,\"employeeName\":\"%s\",\"employeeCustomId\":\"%s\",\"month\":%d,\"year\":%d,\"grossSalary\":%.2f,\"lopDeduction\":%.2f,\"pf\":%.2f,\"pt\":%.2f,\"tds\":%.2f,\"totalDeductions\":%.2f,\"netSalary\":%.2f,\"netSalaryWords\":\"%s\"}",
                    r.getId(), r.getEmployeeId(), escape(r.getEmployeeName()), escape(r.getEmployeeCustomId()),
                    r.getMonth(), r.getYear(), r.getGrossSalary(), r.getLopDeduction(), r.getPf(), r.getPt(),
                    r.getTds(), r.getTotalDeductions(), r.getNetSalary(), escape(r.getNetSalaryWords()));
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }
}
