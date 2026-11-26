# FinSync

FinSync is a desktop journal and general ledger application built with Java Swing. It uses MySQL for sign-in accounts and provides tools for recording balanced transactions, reviewing ledger activity, and maintaining a chart of accounts.

## Features

- MySQL-backed sign-up and login with PBKDF2 password hashing and optional saved-email convenience
- Recovery-code password resets stored in MySQL
- Dashboard with assets, liabilities, equity, net income, and recent entries
- Double-entry journal with debit and credit balancing
- Automatic balance suggestions when adding journal lines
- Journal, account ledger, and trial balance reports
- Custom chart-of-accounts management
- Default accounting accounts and optional sample data
- Automatic local persistence

## Requirements

- Java Development Kit (JDK) 25 or newer (the latest LTS release)
- Maven 3.9 or newer
- MySQL 8 or newer
- A desktop environment that supports Java Swing

## Run

1. Create the database and account table by running `database.sql` in MySQL Workbench or from PowerShell:

```powershell
Get-Content -Raw .\database.sql | mysql -u root -p
```

Connect to MySQL as an administrator:

```powershell
mysql -u root -p
```

Then create a dedicated application user (replace the example password with a strong one):

```sql
CREATE USER 'finsync_app'@'localhost' IDENTIFIED BY 'replace-with-a-strong-password';
GRANT SELECT, INSERT, UPDATE ON finsync.finsync_users TO 'finsync_app'@'localhost';
```

2. Set the connection environment variables in the terminal before starting FinSync. The URL defaults to `jdbc:mysql://localhost:3306/finsync`.

```powershell
$env:FINSYNC_DB_USER = "finsync_app"
$env:FINSYNC_DB_PASSWORD = "your-strong-password"
```

Optionally set `FINSYNC_DB_URL` to use a different MySQL host or port. In VS Code, make sure these variables are available in the environment when VS Code starts if you use the Run FinSync task. Do not put database credentials in source files.

3. Apply the application database user setup:

```powershell
Get-Content -Raw .\finsync.sql | mysql -u root -p
```

The password in `.env` must match the password in `finsync.sql`. Copy `.env.example` to `.env` and keep `.env` out of source control.

4. From the project root, build and run:

```powershell
mvn compile exec:java
```

In VS Code, use **Terminal > Run Task > Run FinSync**. The first startup imports existing `~/.finsync/users.txt` account records into MySQL without deleting the original file.

After login, use the sidebar to navigate between the dashboard, journal entry form, journal, ledger, trial balance, and chart of accounts.

## Project Structure

```text
src/
  FinSync/
    FinSyncApp.java       # Accounting model, journal data, and persistence
    FinSyncAuth.java      # Login and account registration
    AuthDatabase.java     # MySQL account authentication and recovery
    FinSyncLoginPage.java # Login form
    FinSyncUI.java        # Swing interface and application reports
database.sql              # MySQL database and account table
pom.xml                   # Maven build and MySQL Connector/J dependency
README.md
users.txt
```

## Data and Account Recovery

FinSync stores authentication records in the MySQL `finsync.finsync_users` table. Passwords and recovery codes are stored as salted PBKDF2 hashes; the original recovery code is shown only when the account is created (or when a legacy account without one first signs in).

Existing local accounts in `~/.finsync/users.txt` are copied to MySQL at startup. The source file is left in place; remove it yourself after confirming the imported accounts work if you no longer need it.

Accounting data remains local to the current user's home directory: `~/.finsync/data.txt` stores journal entries and `~/.finsync/accounts.txt` stores custom accounts. `users.txt` in the project root is not used by the application at runtime.

## Accounting Notes

- Every journal entry requires at least two lines.
- Total debits must equal total credits before an entry can be posted.
- Built-in accounts include cash, receivables, equipment, payables, loans, equity, revenue, and expenses.
- Account balances are updated automatically after entries are posted or sample data is loaded.