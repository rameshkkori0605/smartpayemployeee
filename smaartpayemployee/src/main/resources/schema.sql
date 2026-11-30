-- MySQL 8.x and H2 (MySQL Mode) Compatible Schema
DROP TABLE IF EXISTS payroll_record;
DROP TABLE IF EXISTS attendance;
DROP TABLE IF EXISTS employee;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL
);

CREATE TABLE employee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(50) NOT NULL UNIQUE,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    phone VARCHAR(20),
    department VARCHAR(100),
    designation VARCHAR(100),
    joining_date DATE,
    bank_account VARCHAR(50),
    ifsc_code VARCHAR(20),
    pan VARCHAR(20),
    basic_salary DECIMAL(15,2) NOT NULL,
    hra DECIMAL(15,2) NOT NULL,
    special_allowances DECIMAL(15,2) NOT NULL,
    active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    month INT NOT NULL,
    year INT NOT NULL,
    total_working_days INT NOT NULL,
    days_present INT NOT NULL,
    unpaid_leaves INT NOT NULL,
    overtime_hours DECIMAL(5,2) NOT NULL DEFAULT 0.00,
    CONSTRAINT uq_att_emp_month_year UNIQUE (employee_id, month, year),
    CONSTRAINT fk_att_employee FOREIGN KEY (employee_id) REFERENCES employee(id) ON DELETE CASCADE
);

CREATE TABLE payroll_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    month INT NOT NULL,
    year INT NOT NULL,
    gross_salary DECIMAL(15,2) NOT NULL,
    lop_deduction DECIMAL(15,2) NOT NULL,
    pf DECIMAL(15,2) NOT NULL,
    pt DECIMAL(15,2) NOT NULL,
    tds DECIMAL(15,2) NOT NULL,
    total_deductions DECIMAL(15,2) NOT NULL,
    net_salary DECIMAL(15,2) NOT NULL,
    net_salary_words VARCHAR(500),
    generated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_pay_emp_month_year UNIQUE (employee_id, month, year),
    CONSTRAINT fk_pay_employee FOREIGN KEY (employee_id) REFERENCES employee(id) ON DELETE CASCADE
);
