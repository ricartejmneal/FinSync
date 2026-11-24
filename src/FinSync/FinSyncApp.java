package FinSync;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import java.util.List;

/**
 * FinSync - Journal Entry & General Ledger
 *
 * The application model and persistence are here; Swing UI is in FinSyncUI.java.
 * Compile both files and launch FinSync.FinSyncApp.
 *
 * Transactions are saved to ~/.finsync/data.txt.
 * Custom accounts are saved separately in ~/.finsync/accounts.txt.
 */
public class FinSyncApp {

    // =====================================================================
    //  MODEL
    // =====================================================================
    enum Type {
        ASSET("Asset", true), LIABILITY("Liability", false), EQUITY("Equity", false),
        REVENUE("Revenue", false), EXPENSE("Expense", true);

        final String label;
        final boolean debitNormal;

        Type(String label, boolean debitNormal) {
            this.label = label;
            this.debitNormal = debitNormal;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    static class Account {
        final String code, name;
        final Type type;

        Account(String code, String name, Type type) {
            this.code = code;
            this.name = name;
            this.type = type;
        }

        @Override
        public String toString() {
            return code + "  " + name;
        }
    }

    static class Line {
        final Account account;
        final BigDecimal debit, credit;

        Line(Account account, BigDecimal debit, BigDecimal credit) {
            this.account = account;
            this.debit = debit.setScale(2, RoundingMode.HALF_UP);
            this.credit = credit.setScale(2, RoundingMode.HALF_UP);
        }
    }

    static class Entry {
        final int id;
        final LocalDate date;
        final String description;
        final List<Line> lines = new ArrayList<>();

        Entry(int id, LocalDate date, String description) {
            this.id = id;
            this.date = date;
            this.description = description;
        }

        BigDecimal total() {
            BigDecimal s = BigDecimal.ZERO;
            for (Line l : lines) s = s.add(l.debit);
            return s;
        }
    }

    static class Ledger {
        final Map<String, Account> accounts = new TreeMap<>();
        final List<Entry> journal = new ArrayList<>();
        final List<Runnable> listeners = new ArrayList<>();
        int nextId = 1;

        static final List<String[]> DEFAULT_ACCOUNTS = List.of(
                new String[]{"1000", "Cash", "ASSET"},
                new String[]{"1100", "Accounts Receivable", "ASSET"},
                new String[]{"1200", "Equipment", "ASSET"},
                new String[]{"2000", "Accounts Payable", "LIABILITY"},
                new String[]{"2100", "Loans Payable", "LIABILITY"},
                new String[]{"3000", "Owner's Equity", "EQUITY"},
                new String[]{"4000", "Sales Revenue", "REVENUE"},
                new String[]{"4100", "Service Revenue", "REVENUE"},
                new String[]{"5000", "Rent Expense", "EXPENSE"},
                new String[]{"5100", "Salaries Expense", "EXPENSE"},
                new String[]{"5200", "Utilities Expense", "EXPENSE"}
        );

        void changed() {
            for (Runnable r : listeners) r.run();
        }

        void defaultAccounts() {
            for (String[] r : DEFAULT_ACCOUNTS)
                accounts.put(r[0], new Account(r[0], r[1], Type.valueOf(r[2])));
        }

        boolean isDefaultAccount(Account account) {
            for (String[] r : DEFAULT_ACCOUNTS)
                if (r[0].equals(account.code) && r[1].equals(account.name) && r[2].equals(account.type.name()))
                    return true;
            return false;
        }

        List<Account> orderedAccounts() {
            List<Account> result = new ArrayList<>(accounts.values());
            result.sort((a, b) -> {
                int category = Integer.compare(typeOrder(a.type), typeOrder(b.type));
                return category != 0 ? category : a.code.compareTo(b.code);
            });
            return result;
        }

        static int typeOrder(Type type) {
            return switch (type) {
                case ASSET -> 0;
                case LIABILITY -> 1;
                case EQUITY -> 2;
                case REVENUE -> 3;
                case EXPENSE -> 4;
            };
        }

        void addAccount(String code, String name, Type type) {
            if (code.isEmpty() || name.isEmpty()) throw new IllegalArgumentException("Code and name are required.");
            if (accounts.containsKey(code)) throw new IllegalArgumentException("Account code " + code + " already exists.");
            accounts.put(code, new Account(code, name, type));
            changed();
        }

        Entry post(LocalDate date, String desc, List<Line> lines) {
            if (desc == null || desc.isBlank()) throw new IllegalArgumentException("Please enter a description.");
            if (lines.size() < 2) throw new IllegalArgumentException("An entry needs at least two lines.");
            BigDecimal d = BigDecimal.ZERO, c = BigDecimal.ZERO;
            for (Line l : lines) {
                d = d.add(l.debit);
                c = c.add(l.credit);
            }
            if (d.compareTo(c) != 0) throw new IllegalArgumentException("Debits and credits must be equal.");
            Entry e = new Entry(nextId++, date, desc.trim());
            e.lines.addAll(lines);
            journal.add(e);
            changed();
            return e;
        }

        BigDecimal movement(Account a, Line l) {
            return a.type.debitNormal ? l.debit.subtract(l.credit) : l.credit.subtract(l.debit);
        }

        BigDecimal balance(Account a) {
            BigDecimal b = BigDecimal.ZERO;
            for (Entry e : journal)
                for (Line l : e.lines)
                    if (l.account == a) b = b.add(movement(a, l));
            return b;
        }

        BigDecimal total(Type t) {
            BigDecimal b = BigDecimal.ZERO;
            for (Account a : accounts.values()) if (a.type == t) b = b.add(balance(a));
            return b;
        }

        // ---- saving / loading (simple text file) ----
        static String clean(String s) {
            return s.replace('|', '/').replace('\n', ' ');
        }

        void save(Path p) throws IOException {
            List<String> out = new ArrayList<>();
            for (Entry e : journal) {
                out.add("E|" + e.id + "|" + e.date + "|" + clean(e.description));
                for (Line l : e.lines) out.add("L|" + l.account.code + "|" + l.debit + "|" + l.credit);
            }
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            Files.write(p, out, StandardCharsets.UTF_8);
        }

        void saveAccounts(Path p) throws IOException {
            List<String> out = new ArrayList<>();
            for (Account a : accounts.values())
                if (!isDefaultAccount(a))
                    out.add("A|" + a.code + "|" + clean(a.name) + "|" + a.type.name());
            if (p.getParent() != null) Files.createDirectories(p.getParent());
            Files.write(p, out, StandardCharsets.UTF_8);
        }

        void loadAccounts(Path p) throws IOException {
            if (!Files.exists(p)) return;
            for (String s : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                String[] x = s.split("\\|", -1);
                if (x.length == 4 && "A".equals(x[0]) && !accounts.containsKey(x[1]))
                    accounts.put(x[1], new Account(x[1], x[2], Type.valueOf(x[3])));
            }
        }

        void load(Path p) throws IOException {
            Entry cur = null;
            for (String s : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                String[] x = s.split("\\|", -1);
                switch (x[0]) {
                    case "A":
                        // Account presets are defined in the app; ignore legacy account rows.
                        break;
                    case "E":
                        cur = new Entry(Integer.parseInt(x[1]), LocalDate.parse(x[2]), x[3]);
                        journal.add(cur);
                        nextId = Math.max(nextId, cur.id + 1);
                        break;
                    case "L":
                        if (cur != null)
                            cur.lines.add(new Line(accounts.get(x[1]), new BigDecimal(x[2]), new BigDecimal(x[3])));
                        break;
                    default:
                }
            }
        }
    }

    static void loadSample(Ledger L) {
        Object[][] d = {
                {14, "Owner invests cash", "1000", "3000", "50000"},
                {12, "Bought equipment on credit", "1200", "2000", "12000"},
                {9, "Service income received", "1000", "4100", "8500"},
                {7, "Paid office rent", "5000", "1000", "3000"},
                {5, "Sale on credit - invoice 101", "1100", "4000", "6200"},
                {3, "Paid staff salaries", "5100", "1000", "4500"},
                {2, "Paid supplier", "2000", "1000", "5000"},
                {1, "Electricity bill", "5200", "1000", "850"}
        };
        for (Object[] r : d) {
            BigDecimal amt = new BigDecimal((String) r[4]);
            List<Line> ls = new ArrayList<>();
            ls.add(new Line(L.accounts.get((String) r[2]), amt, BigDecimal.ZERO));
            ls.add(new Line(L.accounts.get((String) r[3]), BigDecimal.ZERO, amt));
            L.post(LocalDate.now().minusDays((Integer) r[0]), (String) r[1], ls);
        }
    }

    // =====================================================================
    //  MAIN
    // =====================================================================
    static Ledger open(Path file, Path accountsFile) {
        Ledger L = new Ledger();
        L.defaultAccounts();
        try {
            L.loadAccounts(accountsFile);
        } catch (Exception ex) {
            System.err.println("Could not read accounts: " + ex.getMessage());
        }
        if (Files.exists(file)) {
            try {
                L.load(file);
                return L;
            } catch (Exception ex) {
                System.err.println("Could not read " + file + ": " + ex.getMessage());
                L.journal.clear();
                L.nextId = 1;
            }
        }
        return L;
    }

    public static void main(String[] args) {
        FinSyncUI.launch();
    }

}