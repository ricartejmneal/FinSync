# FinSync

FinSync is a desktop journal and general ledger application built with Java Swing. It provides local account authentication and tools for recording balanced transactions, reviewing ledger activity, and maintaining a chart of accounts.

## Features

- Local sign-up and login with PBKDF2 password hashing and optional saved-email convenience
- One-time recovery codes for local password resets
- Dashboard with assets, liabilities, equity, net income, and recent entries
- Double-entry journal with debit and credit balancing
- Automatic balance suggestions when adding journal lines
- Journal, account ledger, and trial balance reports
- Custom chart-of-accounts management
- Default accounting accounts and optional sample data
- Automatic local persistence

## Requirements

- Java Development Kit (JDK) 17 or newer
- A desktop environment that supports Java Swing

## Run

From the project root on Windows:

```powershell
javac -d out (Get-ChildItem -Recurse -Filter *.java).FullName
java -cp out FinSync.FinSyncApp
```

You can also use:

```powershell
javac -d out src\FinSync\*.java
java -cp out FinSync.FinSyncApp
```

After login, use the sidebar to navigate between the dashboard, journal entry form, journal, ledger, trial balance, and chart of accounts.

## Project Structure

```text
src/
  FinSync/
    FinSyncApp.java       # Accounting model, journal data, and persistence
    FinSyncAuth.java      # Login and account registration
    FinSyncLoginPage.java # Login form
    FinSyncUI.java        # Swing interface and application reports
README.md
users.txt
```

## Local Data

FinSync stores account data in the current user's home directory:

- `~/.finsync/users.txt` - local user accounts
- `~/.finsync/data.txt` - posted journal entries
- `~/.finsync/accounts.txt` - custom chart-of-account entries

New accounts receive a one-time recovery code. Save it securely; FinSync stores only its salted hash and cannot display it again. Existing local accounts are offered a code the next time they sign in.

`users.txt` in the project root is not used by the application at runtime.

## Accounting Notes

- Every journal entry requires at least two lines.
- Total debits must equal total credits before an entry can be posted.
- Built-in accounts include cash, receivables, equipment, payables, loans, equity, revenue, and expenses.
- Account balances are updated automatically after entries are posted or sample data is loaded.