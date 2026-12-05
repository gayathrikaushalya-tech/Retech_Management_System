ReTech – Electronic Device Repair & Service Center Management System

A JavaFX desktop application for managing customers, electronic device repairs, spare parts, invoices and payments at a repair centre.

Built using Java 21, JavaFX 21, MySQL 8, JDBC and Maven, following an MVC-style layered architecture.

Technologies Used

- Java 21
- JavaFX 21
- MySQL 8
- JDBC
- Maven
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
2. Connect to MySQL server.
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

5. Run the Application

Using IntelliJ IDEA

1. Open the ReTech project.
2. Allow Maven to resolve dependencies.
3. Configure the database connection.
4. Run "com.retech.Launcher.main()".

Using Maven

mvn clean javafx:run

This command requires the JavaFX Maven plugin to be configured in "pom.xml".

Main Features

- User login and authentication
- Dashboard
- Customer registration and management
- Electronic device repair registration
- Repair status management
- Spare parts management
- Spare part allocation
- Automatic stock deduction
- Stock restoration when eligible allocations are removed or repairs are cancelled
- Invoice generation
- Payment processing
- Repair history
- Reports and stock monitoring

Main Repair Workflow

1. Log in to the application.
2. Register a customer.
3. Register a repair with the initial status Received.
4. Allocate spare parts when required.
5. Update the repair status through:
    - Received
    - Diagnosing
    - In Progress
    - Ready for Collection
6. Generate an invoice.
7. Record the payment.
8. Complete the collection process.
9. Review repair history and reports.

Calculations

- Line Total = Quantity × Recorded Unit Price
- Parts Total = Sum of allocated part line totals
- Grand Total = Parts Total + Service Charge
- Cash Change = Amount Paid − Grand Total
- Card Payment = Exact invoice total
- Low Stock = Stock Quantity ≤ Reorder Level

Project Structure

ReTech/
│
├── database/
│   └── schema.sql
│
├── src/
│   └── main/
│       ├── java/
│       │   └── com/retech/
│       │       ├── Controller/
│       │       ├── Service/
│       │       ├── DAO/
│       │       ├── Model/
│       │       └── Util/
│       │
│       └── resources/
│           └── View/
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

Security and Data

- Database credentials are kept outside the Java source code.
- Prepared statements are used for database operations.
- Passwords are handled through the authentication service.
- Foreign keys maintain relationships between database records.
- Transaction handling helps maintain data consistency.
- All sample data used for testing is fictional.

Author

Developed as a Java application development coursework project.