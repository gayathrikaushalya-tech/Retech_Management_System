ReTech – Electronic Device Repair & Service Center Management System

"Java" (https://img.shields.io/badge/Java-21-orange)
"JavaFX" (https://img.shields.io/badge/JavaFX-21-blue)
"MySQL" (https://img.shields.io/badge/Database-MySQL-blue)
"Maven" (https://img.shields.io/badge/Build-Maven-red)

1. Project Overview

ReTech is a desktop-based Electronic Device Repair & Service Center Management System developed using Java, JavaFX and MySQL.

The system is designed to simplify the daily operations of an electronic device repair centre by providing a centralized platform for managing customers, repair jobs, spare parts inventory, invoices, payments and repair history.

The application provides a user-friendly graphical interface and stores information in a relational MySQL database.

2. Main Features

User Authentication

- Secure user login.
- Password hashing using BCrypt.

Dashboard

- Centralized navigation to application modules.
- Overview of customer and repair statistics.
- Low-stock information.

Customer Management

- Add new customers.
- View customer records.
- Search customer information.
- Update customer details.
- Delete customer records.

Repair Management

- Register electronic device repairs.
- Record customer and device information.
- Record reported faults and diagnosis.
- Assign technicians.
- Manage repair statuses.
- Set estimated completion dates.

Spare Parts Management

- Register spare parts.
- Manage part prices and stock quantities.
- Track reorder levels.
- Identify low-stock items.

Repair Parts Allocation

- Allocate spare parts to repair jobs.
- Calculate allocation costs.
- Automatically update inventory quantities.

Invoice Management

- Generate invoices for repair jobs.
- Calculate parts totals and service charges.
- Calculate the grand total.

Payment Management

- Record cash and card payments.
- Calculate change for cash payments.
- Prevent duplicate payment records for an invoice.

Repair History

- View previous repair records.
- Search repairs.
- Display detailed repair information.

Reports and Analytics

- View customer and repair statistics.
- Monitor pending repairs.
- Identify low-stock spare parts.
- View repair status and monthly repair charts.

3. Technologies Used

Technology| Description
Java 21| Programming language
JavaFX| Desktop GUI framework
FXML| User interface layouts
CSS| User interface styling
MySQL 8.0| Relational database
JDBC| Database connectivity
Maven| Dependency and project management
IntelliJ IDEA| Development environment
BCrypt| Password hashing

4. Project Architecture

The application follows an MVC-style layered architecture.

Main packages:

- "Controller" – Handles user interface interactions.
- "Model" – Contains application data models.
- "DAO" – Handles database operations.
- "Service" – Contains business logic and validation.
- "DTO" – Reserved for optional data transfer objects.
- "Util" – Contains utility classes, including database connectivity.

5. Database Setup

The application uses a MySQL database named:

"retech_db"

Database Tables

1. users
2. customers
3. repairs
4. spare_parts
5. repair_part_allocations
6. invoices
7. payments

Setup Instructions

1. Install MySQL Server 8.0 or a compatible version.
2. Open MySQL Workbench.
3. Create a new SQL query.
4. Copy the SQL database creation script provided with the project.
5. Execute the script.
6. Verify that all seven tables have been created under "retech_db".

6. Installation and Execution

Requirements

- JDK 21
- IntelliJ IDEA
- MySQL Server 8.0
- Maven support in IntelliJ IDEA

Step 1: Clone the Repository

git clone YOUR_GITHUB_REPOSITORY_URL

Step 2: Open the Project

1. Open IntelliJ IDEA.
2. Select Open.
3. Select the downloaded ReTech project folder.
4. Allow Maven to import the project dependencies.

Step 3: Configure Database Connection

Open:

"src/main/java/com/retech/Util/DBConnection.java"

The database connection uses environment variables:

- "DB_USER" – MySQL username.
- "DB_PASSWORD" – MySQL password.

Configure these variables in the IntelliJ Run Configuration.

Do not upload database passwords or other credentials to GitHub.

Step 4: Run the Application

Open:

"src/main/java/com/retech/Launcher.java"

Right-click the file and select:

Run 'Launcher.main()'

The application should open with the login screen.

Alternatively, use the JavaFX Maven plugin through IntelliJ's Maven tool window.

7. Default Administrator Account

Use the administrator account created during database setup.

Username: "admin"
Password: "Admin@123"

Change the default password after the first login.

Do not use this sample password for a production deployment.

8. Application Workflow

1. Log in to the application.
2. Register customer details.
3. Register a repair request.
4. Add spare parts to inventory.
5. Allocate required spare parts to repairs.
6. Update repair progress and status.
7. Generate an invoice when the repair is ready for collection.
8. Record customer payment.
9. View repair history and reports.

9. Business Calculations

Parts Total

Sum of the line totals of allocated spare parts.

Line Total

Quantity × Recorded Unit Price

Grand Total

Parts Total + Service Charge

Cash Change

Amount Paid − Invoice Total

10. Testing

The main functional modules were tested, including:

- Application startup.
- User authentication.
- Customer management.
- Repair registration.
- Spare parts management.
- Repair parts allocation.
- Invoice generation.
- Payment processing.
- Repair history.
- Reports and analytics.
- Database persistence.
- Dashboard navigation.

Additional input validation and duplicate transaction tests are documented separately in the project test case document.

11. Future Enhancements

- PDF invoice generation and printing.
- Advanced financial reports.
- Date-range reporting.
- User roles and permissions.
- Automated customer notifications.
- Database backup and recovery.

12. Developer Information

Project Name: ReTech – Electronic Device Repair & Service Center Management System

Student Name: U.K.D.G.Kaushalya

Student ID:pr26121230

Course: iCD121

Academic Year: 2026

---

Developed as an academic software development project.
