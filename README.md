ReTech – Electronic Device Repair & Service Center Management System

Project Overview

ReTech is a JavaFX desktop application developed to manage the daily operations of an electronic device repair and service centre.

The system provides functionality for managing customers, electronic device repairs, spare parts, repair allocations, invoices, payments and reports.

Built using Java 21, JavaFX 21, MySQL 8, JDBC and Maven, the application follows an MVC-style layered architecture.

Technologies Used

- Java 21
- JavaFX 21
- MySQL 8
- JDBC
- Maven
- JUnit 5
- IntelliJ IDEA

Requirements

- JDK 21
- Maven 3.9+ (or IntelliJ IDEA bundled Maven)
- MySQL Server 8.0+
- IntelliJ IDEA or another Java IDE

1. Database Setup

Create the database and its seven tables using the supplied SQL script.

Option A – MySQL Command Line

From the project root, execute:

mysql -u root -p < database/schema.sql

Option B – MySQL Workbench

1. Open MySQL Workbench.
2. Connect to the MySQL server.
3. Open "database/schema.sql".
4. Execute the SQL script.
5. Confirm that the "retech_db" database and its seven tables have been created.

2. Database Configuration

Database credentials are not stored in the Java source code.

The application supports two configuration methods.

Option A – Properties File

1. Copy "db.properties.example".
2. Rename the copied file to "db.properties".
3. Place "db.properties" in the project root, alongside "pom.xml".
4. Enter your own MySQL credentials.

Example configuration:

db.url=jdbc:mysql://localhost:3306/retech_db
db.user=mysql_username
db.password=mysql_password

The actual "db.properties" file is excluded from Git using ".gitignore".

Option B – Environment Variables

Alternatively, configure the following environment variables:

- "DB_URL" – MySQL database connection URL (optional; defaults to the local "retech_db" database).
- "DB_USER" – MySQL username.
- "DB_PASSWORD" – MySQL password.

Environment variables take priority over values in the properties file.

3. Test the Database Connection

Run:

"com.retech.Util.DBConnectionTest"

A successful connection displays:

Database Connected Successfully!

4. Create the Administrator Account

Run:

"com.retech.Util.AdminSetup"

This utility creates the initial administrator account using the application's user registration service.

Demo credentials configured by the setup utility:

Username| Password
admin| Admin@123

The password should be stored as a BCrypt hash by the authentication service.

Run the setup utility only once unless the existing administrator account has been removed.

Change the demonstration password before using the application in a real environment.

5. Run the Application

Using IntelliJ IDEA

1. Open the ReTech project.
2. Allow Maven to resolve dependencies.
3. Configure the database connection.
4. Run "com.retech.Launcher.main()".

Using Maven

Execute:

mvn clean javafx:run

This command requires the JavaFX Maven plugin to be configured in "pom.xml".

Main Features

- User login and authentication.
- Dashboard with operational summaries.
- Customer registration and management.
- Electronic device repair registration.
- Repair status management.
- Spare parts management.
- Spare part allocation.
- Automatic stock deduction.
- Stock restoration when eligible allocations are removed or repairs are cancelled.
- Invoice generation.
- Cash and card payment processing.
- Payment validation and cash change calculation.
- Prevention of repair collection before full payment.
- Repair history.
- Reports and stock monitoring.
- Invoice PDF export.

Main Repair Workflow

1. Log in to the application.

2. Register a customer.

3. Register a repair with the initial status "Received".

4. Allocate spare parts when required.

5. Update the repair status through the following sequence:

    - Received
    - Diagnosing
    - In Progress
    - Ready for Collection
    - Collected

6. Generate an invoice when the repair is Ready for Collection.

7. Record the full payment.

8. Complete the collection process.

9. Review repair history and reports.

Cancelled repairs are handled separately. Collected and Cancelled are terminal statuses and cannot be advanced to another status.

Business Rules and Calculations

- Line Total = Quantity × Recorded Unit Price
- Parts Total = Sum of allocated part line totals
- Grand Total = Parts Total + Service Charge
- Cash Change = Amount Paid − Grand Total
- Card Payment = Exact Invoice Total
- Actual Payment = Amount Paid − Change Amount
- Low Stock = Stock Quantity ≤ Reorder Level

Additional validation rules:

- Repairs must follow the required status sequence.
- Invoices can only be generated for repairs marked Ready for Collection.
- A duplicate invoice or payment is not permitted.
- Cash payments must cover the invoice total.
- Card payments must equal the invoice total.
- A repair can only be collected after full payment.
- Eligible spare-part stock is restored when a repair is cancelled.

Project Structure

ReTech/
│
├── database/
│   └── schema.sql
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/retech/
│   │   │       ├── Controller/
│   │   │       ├── Service/
│   │   │       ├── DAO/
│   │   │       ├── Model/
│   │   │       └── Util/
│   │   │
│   │   └── resources/
│   │       └── View/
│   │
│   └── test/
│       └── java/
│           └── com/retech/
│               └── Service/
│                   ├── RepairStatusRulesTest.java
│                   ├── InvoiceCalculationRulesTest.java
│                   └── PaymentCalculationRulesTest.java
│
├── db.properties.example
├── .gitignore
├── pom.xml
└── README.md

Database Tables

The application uses seven main database tables:

1. "users"
2. "customers"
3. "spare_parts"
4. "repairs"
5. "repair_part_allocations"
6. "invoices"
7. "payments"

Testing

JUnit 5 is used for unit testing business rules and calculations.

The test suite covers:

- Valid and invalid repair status transitions.
- Invoice grand total calculations.
- Invalid and negative invoice amounts.
- Cash payment and change calculations.
- Exact card payment validation.
- Insufficient payment rejection.
- Fully paid invoice validation.

Run Unit Tests

Using Maven:

mvn test

Alternatively, run the individual test classes from IntelliJ IDEA using the green Run icon.

Test Results

Record the final test results after running the complete test suite.

- Repair status tests: 12 passed.
- Invoice calculation tests: 6 passed.
- Payment calculation tests: 14 passed.

These are the individual test results previously obtained. Run the complete test suite again before submitting the project.

Security and Data

- Database credentials are kept outside the Java source code.
- Prepared statements are used for database operations.
- Passwords are handled through the authentication service using BCrypt hashing.
- Foreign keys maintain relationships between database records.
- Transaction handling helps maintain data consistency.
- All sample data used for testing is fictional.

Author

Developed as a Java application development coursework project.
