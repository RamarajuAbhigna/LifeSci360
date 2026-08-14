# LifeSci360 - Clinical Research & Laboratory Management Platform

<div align="center">

![LifeSci360](https://img.shields.io/badge/LifeSci360-Clinical%20Research-blue?style=for-the-badge)
![Java](https://img.shields.io/badge/Java-17-blue) 
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.0-green)
![React](https://img.shields.io/badge/React-19.2.7-blue)
![MySQL](https://img.shields.io/badge/MySQL-5.7%2B-orange)

A comprehensive full-stack platform for managing clinical research, laboratory operations, and patient data with multi-role access control and compliance tracking.

</div>

---

## 📋 Quick Overview

LifeSci360 is an integrated clinical research and laboratory management platform that streamlines operations across multiple research sites, manages clinical trials, tracks patient data, and ensures regulatory compliance.

**Key Features:**
- 🏥 Multi-site clinical research management
- 🔬 Laboratory result tracking and sample management
- 👥 Role-based access control (7 user roles)
- 📋 Clinical trial management (CTM)
- 📊 Analytics and reporting dashboards
- 🔐 JWT-based authentication
- 📑 Comprehensive audit logging
- 🌐 RESTful API with Swagger/OpenAPI docs

---

## 📖 About LifeSci360

LifeSci360 is designed specifically for the life sciences and clinical research industry. It provides an end-to-end solution for:

- **Clinical Trial Management**: From protocol design through patient enrollment and data collection
- **Laboratory Operations**: Complete sample management, lab testing workflows, and result tracking
- **Patient Data Management**: Comprehensive patient profiles with visit history and protocol participation
- **Multi-Site Coordination**: Manage multiple research sites with consistent workflows and reporting
- **Regulatory Compliance**: Built-in audit trails, compliance tracking, and regulatory documentation
- **Real-Time Analytics**: Interactive dashboards showing trial progress, lab metrics, and compliance status
- **Secure Data Handling**: Enterprise-grade security with JWT authentication, role-based access, and encrypted communication

### Why LifeSci360?

✅ **Purpose-Built**: Specifically designed for clinical research operations, not adapted from other domains  
✅ **Scalable**: Handles multi-site operations with thousands of patients and test results  
✅ **Secure**: Enterprise security standards with complete audit trails for regulatory compliance  
✅ **User-Friendly**: Intuitive interfaces tailored for different user roles (researchers, lab technicians, admins, etc.)  
✅ **Flexible**: Easily customizable workflows and configurations for different trial types  
✅ **Modern Stack**: Built with latest technologies for reliability and maintainability  

### Key Business Value

- **Faster Trial Enrollment**: Streamlined patient enrollment workflows reduce enrollment timelines
- **Better Data Quality**: Automated validation and audit trails ensure data integrity
- **Improved Compliance**: Built-in compliance tracking simplifies regulatory submissions
- **Reduced Errors**: Structured workflows and validations minimize data entry errors
- **Real-Time Visibility**: Dashboards provide immediate insights into trial and lab operations
- **Cost Reduction**: Automated processes reduce manual work and associated costs

---

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────┐
│                   BROWSER (React)                       │
│            Vite + Bootstrap + React Router              │
└────────────────────────┬────────────────────────────────┘
                         │ Axios HTTP Requests
                         ▼
┌─────────────────────────────────────────────────────────┐
│              API SECURITY & AUTHENTICATION              │
│          JWT Tokens | Spring Security | RBAC            │
└────────────────────────┬────────────────────────────────┘
                         │ REST API Calls
                         ▼
┌─────────────────────────────────────────────────────────┐
│           SPRING BOOT BACKEND (Port 8080)               │
│  ┌──────────────────────────────────────────────────┐   │
│  │ Controllers → Services → Repositories → Entities │   │
│  └──────────────────────────────────────────────────┘   │
└────────────────────────┬────────────────────────────────┘
                         │ JDBC/Hibernate
                         ▼
┌─────────────────────────────────────────────────────────┐
│                  MYSQL DATABASE                         │
│  Users | Patients | Labs | Protocols | Audit Logs      │
└─────────────────────────────────────────────────────────┘
```

---

## 🛠️ Tech Stack

**Backend:**
- Java 17 | Spring Boot 3.3.0 | Spring Security | Spring Data JPA
- MySQL 5.7+ | JJWT 0.11.5 | Maven | Springdoc OpenAPI 2.5.0

**Frontend:**
- React 19.2.7 | Vite 8.1.1 | Bootstrap 5.3.8 | SASS
- Axios 1.18.1 | React Router DOM 7.18.1 | React Icons

---

## 👥 User Roles

| Role | Responsibilities |
|------|------------------|
| **Admin** | System management, user administration, security |
| **Investigator** | Protocol management, patient enrollment, site coordination |
| **Lab Technician** | Lab testing, sample management, result entry |
| **Data Manager** | Data entry, validation, quality assurance |
| **Regulatory Officer** | Compliance tracking, audit oversight, submissions |
| **Research Scientist** | Data analysis, dashboards, report generation |
| **Site Coordinator** | Site operations, local user management |

---

## 📁 Project Structure

```
lifesci360/
├── frontend/                     # React Frontend
│   ├── src/
│   │   ├── pages/               # Role-based pages
│   │   ├── components/          # Reusable components
│   │   ├── services/            # API services
│   │   └── styles/              # SASS styles
│   ├── package.json
│   └── vite.config.js
│
├── lifesci360/                  # Spring Boot Backend
│   ├── src/main/
│   │   ├── java/com/lifesci360/
│   │   │   ├── controller/      # REST APIs
│   │   │   ├── service/         # Business logic
│   │   │   ├── repository/      # Data access
│   │   │   ├── entity/          # JPA entities
│   │   │   └── config/          # Configuration
│   │   └── resources/
│   │       └── application.yml
│   └── pom.xml
│
└── README.md                    # This file
```

---

## 🚀 Getting Started

### Prerequisites

**Backend:**
- Java Development Kit (JDK) 17+
- Maven 3.6.0+
- MySQL Server 5.7+

**Frontend:**
- Node.js 16.0.0+
- npm 8.0.0+

### Installation

1. **Clone Repository**

```bash
git clone https://github.com/ramarajuhvssabhigna/lifesci360.git
cd lifesci360
```

2. **Backend Setup**

```bash
cd lifesci360

# Install dependencies
mvn clean install

# Configure MySQL in src/main/resources/application.yml
# Update: spring.datasource.url, username, password

# Build
mvn clean build
```

3. **Frontend Setup**

```bash
cd ../frontend

# Install dependencies
npm install

# Update API URL in src/constants/api.js if needed
# Default: http://localhost:8080/api
```

---

## 🏃 Running the Application

### Start Backend

```bash
cd lifesci360
mvn spring-boot:run

# Available at: http://localhost:8080
# API Docs: http://localhost:8080/swagger-ui.html
```

### Start Frontend

```bash
cd frontend
npm run dev

# Available at: http://localhost:5173
```

### Production Build

```bash
# Backend
cd lifesci360
mvn clean package
# Output: target/lifesci360-0.0.1-SNAPSHOT.jar

# Frontend
cd ../frontend
npm run build
# Output: dist/
```

---

## 📚 API Endpoints

### Authentication
```
POST   /api/auth/login              - User login
POST   /api/auth/register           - User registration
POST   /api/auth/refresh            - Refresh JWT token
```

### Core Modules
```
GET/POST /api/patients             - Patient management
GET/POST /api/protocols            - Protocol management
GET/POST /api/lab-results          - Lab results
GET/POST /api/samples              - Sample tracking
GET      /api/audit-logs           - Audit trail
GET      /api/analytics/dashboard  - Analytics
```

**Full API Documentation:** http://localhost:8080/swagger-ui.html

---

## 💾 Database Configuration

Update `lifesci360/src/main/resources/application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/lifesci360
    username: root
    password: your_password
    driver-class-name: com.mysql.cj.jdbc.Driver
  
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: false
```

---

## 🔐 Security Features

✅ **JWT Authentication** - 24-hour token expiry (configurable)  
✅ **Role-Based Access Control** - Granular permissions per role  
✅ **Password Hashing** - BCrypt with salt  
✅ **Audit Logging** - Complete activity tracking  
✅ **Input Validation** - All endpoints validated  
✅ **SQL Injection Prevention** - JPA parameterized queries  

**Best Practices:**
- Change JWT secret in production
- Enable HTTPS/SSL in production
- Use strong passwords
- Regularly audit logs
- Keep dependencies updated

---

## 🐛 Troubleshooting

### Backend Issues

**Port 8080 already in use:**
```yaml
# In application.yml
server:
  port: 8081
```

**MySQL connection failed:**
- Verify MySQL is running: `mysql -u root -p`
- Check credentials in `application.yml`
- Create database: `CREATE DATABASE lifesci360;`

### Frontend Issues

**npm install fails:**
```bash
npm cache clean --force
rm -rf node_modules package-lock.json
npm install
```

**Vite port already in use:**
Edit `vite.config.js` and change the port number.

---

<div align="center">

**LifeSci360 © 2026 | Version 0.0.1-SNAPSHOT**

A comprehensive platform for clinical research excellence

</div>
