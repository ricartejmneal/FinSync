package FinSync;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;

import static FinSync.FinSyncApp.*;

final class FinSyncUI {
    // =====================================================================
    //  THEME
    // =====================================================================
    static final Color BG = new Color(0xF3F6F8);
    static final Color SIDEBAR = new Color(0x123247);
    static final Color SIDEBAR_HOVER = new Color(0x1E4961);
    static final Color ACCENT = new Color(0x087F83);
    static final Color CARD = Color.WHITE;
    static final Color TEXT = new Color(0x1F2937);
    static final Color MUTED = new Color(0x718096);
    static final Color LINE = new Color(0xDFE6E8);
    static final Color GOOD = new Color(0x087F83);
    static final Color BAD = new Color(0xDC2626);
    static final Color WARN = new Color(0xD97706);
    static final Color HEADER_BG = new Color(0xF9FAFB);
    static final Color STRIPE = new Color(0xFAFBFD);

    static Font f(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    static String fmt(BigDecimal v) {
        return String.format(Locale.US, "%,.2f", v);
    }

    static JLabel lab(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(f(style, size));
        l.setForeground(color);
        return l;
    }

    static JLabel formLabel(String text) {
        JLabel label = lab(text, Font.BOLD, 13, TEXT);
        label.setAlignmentX(0f);
        return label;
    }

    static JPasswordField passwordField() {
        JPasswordField field = new JPasswordField();
        field.setFont(f(Font.PLAIN, 14));
        field.setForeground(TEXT);
        field.setBorder(new CompoundBorder(
                new LineBorder(new Color(0xD1D5DB), 1, true),
                new EmptyBorder(6, 10, 6, 10)));
        field.setPreferredSize(new Dimension(180, 42));
        return field;
    }

    static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setForeground(ACCENT);
        button.setFont(f(Font.BOLD, 13));
        return button;
    }

    // =====================================================================
    //  REUSABLE UI PIECES
    // =====================================================================
    static class RoundedPanel extends JPanel {
        Color stripe;
        Color fill = CARD;

        RoundedPanel(LayoutManager lm) {
            super(lm);
            setOpaque(false);
            setBorder(new EmptyBorder(18, 20, 18, 20));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(fill);
            g2.fill(r);
            if (stripe != null) {
                Shape old = g2.getClip();
                g2.clip(r);
                g2.setColor(stripe);
                g2.fillRect(0, 0, 5, getHeight());
                g2.setClip(old);
            }
            g2.setColor(LINE);
            g2.draw(r);
            g2.dispose();
        }
    }

    static class RoundButton extends JButton {
        final boolean primary;

        RoundButton(String text, boolean primary) {
            super(text);
            this.primary = primary;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(f(Font.BOLD, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(getFontMetrics(getFont()).stringWidth(text) + 40, 38));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Color bg;
            if (!isEnabled()) bg = new Color(0xE5E7EB);
            else if (primary) bg = getModel().isPressed() ? new Color(0x1D4ED8)
                    : getModel().isRollover() ? new Color(0x2563EB) : ACCENT;
            else bg = getModel().isRollover() ? new Color(0xE5E7EB) : new Color(0xF3F4F6);
            g2.setColor(bg);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            g2.setColor(!isEnabled() ? new Color(0x9CA3AF) : primary ? Color.WHITE : TEXT);
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), (getWidth() - fm.stringWidth(getText())) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    static class NavButton extends JButton {
        boolean active;

        NavButton(String text) {
            super(text);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(f(Font.BOLD, 14));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            if (active) {
                g2.setColor(ACCENT);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            } else if (getModel().isRollover()) {
                g2.setColor(SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            g2.setColor(active ? Color.WHITE : new Color(0xC7D0E5));
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(getText(), 18, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
            g2.dispose();
        }
    }

    static JTextField field() {
        JTextField t = new JTextField();
        t.setFont(f(Font.PLAIN, 14));
        t.setForeground(TEXT);
        t.setBorder(new CompoundBorder(new LineBorder(new Color(0xD1D5DB), 1, true), new EmptyBorder(6, 10, 6, 10)));
        t.setPreferredSize(new Dimension(180, 38));
        return t;
    }

    static void styleCombo(JComboBox<?> c) {
        c.setFont(f(Font.PLAIN, 14));
        c.setPreferredSize(new Dimension(180, 38));
        c.setBackground(Color.WHITE);
    }

    static void styleAccountCombo(JComboBox<Account> c) {
        styleCombo(c);
        c.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel label = new JLabel();
            label.setOpaque(true);
            label.setFont(f(Font.PLAIN, 13));
            label.setBorder(new EmptyBorder(4, 8, 4, 8));
            label.setText(value == null ? " " : value.type.label + " - " + value.toString());
            label.setForeground(isSelected ? Color.WHITE : TEXT);
            label.setBackground(isSelected ? ACCENT : Color.WHITE);
            return label;
        });
    }

    static JPanel labeled(String text, JComponent c) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = lab(text, Font.PLAIN, 12, MUTED);
        l.setBorder(new EmptyBorder(0, 0, 5, 0));
        l.setAlignmentX(0f);
        c.setAlignmentX(0f);
        p.setAlignmentX(0f);
        p.add(l);
        p.add(c);
        return p;
    }

    static JPanel stack(String title, JComponent c) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = lab(title, Font.PLAIN, 12, MUTED);
        l.setAlignmentX(0f);
        c.setAlignmentX(0f);
        p.add(l);
        p.add(c);
        return p;
    }

    static DefaultTableModel model(JTable t) {
        return (DefaultTableModel) t.getModel();
    }

    static class CellR extends DefaultTableCellRenderer {
        CellR(int align) {
            setHorizontalAlignment(align);
        }

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean foc, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            if (!sel) setBackground(r % 2 == 0 ? Color.WHITE : STRIPE);
            return this;
        }
    }

    static JTable table(String[] cols, int... rightCols) {
        final Set<Integer> right = new HashSet<>();
        for (int c : rightCols) right.add(c);
        DefaultTableModel m = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
        JTable t = new JTable(m);
        t.setRowHeight(34);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFont(f(Font.PLAIN, 13));
        t.setForeground(TEXT);
        t.setSelectionBackground(new Color(0xDBEAFE));
        t.setSelectionForeground(TEXT);
        t.setFillsViewportHeight(true);
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 36));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int r, int c) {
                super.getTableCellRendererComponent(tb, v, false, false, r, c);
                setBackground(HEADER_BG);
                setForeground(MUTED);
                setFont(f(Font.BOLD, 12));
                setHorizontalAlignment(right.contains(c) ? RIGHT : LEFT);
                setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, LINE), new EmptyBorder(0, 12, 0, 12)));
                return this;
            }
        });
        for (int i = 0; i < cols.length; i++)
            t.getColumnModel().getColumn(i).setCellRenderer(new CellR(right.contains(i) ? SwingConstants.RIGHT : SwingConstants.LEFT));
        return t;
    }

    static void widths(JTable t, int... w) {
        for (int i = 0; i < w.length; i++) t.getColumnModel().getColumn(i).setPreferredWidth(w[i]);
    }

    static JScrollPane scroll(JTable t) {
        JScrollPane sp = new JScrollPane(t);
        sp.setColumnHeaderView(t.getTableHeader());
        sp.setBorder(new LineBorder(LINE));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    static void warn(Component parent, String msg) {
        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(parent), "FinSync", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(new Color(0xB9D7D8));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(22, 24, 20, 24));

        JPanel heading = new JPanel(new BorderLayout(12, 0));
        heading.setOpaque(false);
        JPanel icon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xFFF4CC));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(0xB77900));
                g2.setFont(f(Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("!", (getWidth() - fm.stringWidth("!")) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        icon.setPreferredSize(new Dimension(42, 42));
        heading.add(icon, BorderLayout.WEST);
        heading.add(lab("Something needs attention", Font.BOLD, 18, TEXT), BorderLayout.CENTER);
        card.add(heading, BorderLayout.NORTH);

        JTextArea message = new JTextArea(msg);
        message.setFont(f(Font.PLAIN, 13));
        message.setForeground(MUTED);
        message.setOpaque(false);
        message.setEditable(false);
        message.setFocusable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setRows(Math.max(2, Math.min(5, (msg.length() + 43) / 44)));
        message.setColumns(34);
        message.setBorder(new EmptyBorder(14, 54, 14, 0));
        card.add(message, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        RoundButton ok = new RoundButton("OK", true);
        ok.setPreferredSize(new Dimension(88, 36));
        ok.addActionListener(e -> dialog.dispose());
        actions.add(ok);
        card.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(card);
        dialog.pack();
        int height = Math.max(174, dialog.getPreferredSize().height);
        dialog.setSize(410, height);
        dialog.setShape(new RoundRectangle2D.Double(0, 0, 410, height, 20, 20));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.getRootPane().registerKeyboardAction(
                e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        dialog.setVisible(true);
    }

    static void confirmLogout(Component parent, String userName, Runnable onLogout) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent), "Log out", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(CARD);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(new Color(0xB9D7D8));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);

        JPanel icon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xE7F3F3));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(ACCENT);
                g2.setFont(f(Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("?", (getWidth() - fm.stringWidth("?")) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        icon.setPreferredSize(new Dimension(44, 44));

        JLabel title = lab("Log out?", Font.BOLD, 20, TEXT);
        title.setBorder(new EmptyBorder(2, 0, 0, 0));
        titleRow.add(icon, BorderLayout.WEST);
        titleRow.add(title, BorderLayout.CENTER);
        copy.add(titleRow);
        copy.add(Box.createVerticalStrut(14));

        JLabel message = lab("<html>Are you sure you want to log out<br><b>" +
                        userName + "</b>?</html>", Font.PLAIN, 13, MUTED);
        message.setBorder(new EmptyBorder(0, 56, 0, 0));
        copy.add(message);
        card.add(copy, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(22, 0, 0, 0));
        RoundButton cancel = new RoundButton("Cancel", false);
        RoundButton confirm = new RoundButton("Log out", true);
        cancel.addActionListener(e -> dialog.dispose());
        confirm.addActionListener(e -> {
            dialog.dispose();
            onLogout.run();
        });
        actions.add(cancel);
        actions.add(confirm);
        card.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(card);
        dialog.setSize(410, 210);
        dialog.setShape(new RoundRectangle2D.Double(0, 0, 410, 210, 20, 20));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(cancel);
        dialog.setVisible(true);
    }

    // =====================================================================
    //  PAGES
    // =====================================================================
    static abstract class Page extends JPanel {
        Page() {
            super(new BorderLayout(0, 16));
            setOpaque(false);
        }

        abstract void refresh();
    }

    // ---------------------------------------------------------------- Dashboard
    static class DashboardPage extends Page {
        final Ledger L;
        final JLabel[] vals = new JLabel[4];
        final JTable recent = table(new String[]{"Entry", "Date", "Description", "Amount"}, 3);
        final JLabel entries = lab("", Font.BOLD, 13, TEXT), accounts = lab("", Font.BOLD, 13, TEXT),
                tb = lab("", Font.BOLD, 13, GOOD), eq = lab("", Font.PLAIN, 12, MUTED);
        final RoundButton sample = new RoundButton("Load sample data", false);

        DashboardPage(Ledger L, Consumer<String> nav) {
            this.L = L;
            JPanel stats = new JPanel(new GridLayout(1, 4, 16, 0));
            stats.setOpaque(false);
            String[] names = {"Total assets", "Total liabilities", "Owner's equity", "Net Income"};
            for (int i = 0; i < 4; i++) {
                RoundedPanel c = new RoundedPanel(new BorderLayout(0, 6));
                c.fill = i == 3 ? ACCENT : CARD;
                vals[i] = lab("0.00", Font.BOLD, 26, TEXT);
                vals[i].setForeground(i == 3 ? Color.WHITE : TEXT);
                c.add(lab(names[i], Font.PLAIN, 13, i == 3 ? new Color(0xD7F1F0) : MUTED), BorderLayout.NORTH);
                c.add(vals[i], BorderLayout.CENTER);
                stats.add(c);
            }
            add(stats, BorderLayout.NORTH);

            RoundedPanel recentCard = new RoundedPanel(new BorderLayout(0, 12));
            recentCard.add(lab("Recent entries", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            widths(recent, 60, 100, 300, 120);
            recentCard.add(scroll(recent), BorderLayout.CENTER);

            RoundedPanel side = new RoundedPanel(null);
            side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
            side.setPreferredSize(new Dimension(320, 0));
            side.add(lab("Books status", Font.BOLD, 16, TEXT));
            side.add(Box.createVerticalStrut(14));
            side.add(kv("Entries posted", entries));
            side.add(kv("Accounts", accounts));
            side.add(kv("Trial balance", tb));
            side.add(Box.createVerticalStrut(10));
            eq.setAlignmentX(0f);
            side.add(eq);
            side.add(Box.createVerticalStrut(20));
            RoundButton newEntry = new RoundButton("New journal entry", true);
            newEntry.setAlignmentX(0f);
            newEntry.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            newEntry.addActionListener(e -> nav.accept("New Entry"));
            side.add(newEntry);
            side.add(Box.createVerticalStrut(8));
            sample.setAlignmentX(0f);
            sample.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            sample.addActionListener(e -> loadSample(L));
            side.add(sample);
            side.add(Box.createVerticalGlue());

            JPanel lower = new JPanel(new BorderLayout(16, 0));
            lower.setOpaque(false);
            lower.add(recentCard, BorderLayout.CENTER);
            lower.add(side, BorderLayout.EAST);
            add(lower, BorderLayout.CENTER);
        }

        static JPanel kv(String k, JLabel v) {
            JPanel p = new JPanel(new BorderLayout());
            p.setOpaque(false);
            p.add(lab(k, Font.PLAIN, 13, MUTED), BorderLayout.WEST);
            p.add(v, BorderLayout.EAST);
            p.setAlignmentX(0f);
            p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
            return p;
        }

        @Override
        void refresh() {
            BigDecimal a = L.total(Type.ASSET), li = L.total(Type.LIABILITY), e = L.total(Type.EQUITY);
            BigDecimal ni = L.total(Type.REVENUE).subtract(L.total(Type.EXPENSE));
            vals[0].setText("₱" + fmt(a));
            vals[1].setText("₱" + fmt(li));
            vals[2].setText("₱" + fmt(e));
            vals[3].setText("₱" + fmt(ni));
            vals[3].setForeground(Color.WHITE);

            DefaultTableModel m = model(recent);
            m.setRowCount(0);
            for (int i = L.journal.size() - 1; i >= 0 && i >= L.journal.size() - 8; i--) {
                Entry en = L.journal.get(i);
                m.addRow(new Object[]{"#" + en.id, en.date.toString(), en.description, "₱" + fmt(en.total())});
            }
            entries.setText(String.valueOf(L.journal.size()));
            accounts.setText(String.valueOf(L.accounts.size()));
            boolean ok = a.compareTo(li.add(e).add(ni)) == 0;
            tb.setText(ok ? "Balanced" : "Out of balance");
            tb.setForeground(ok ? GOOD : BAD);
            eq.setText("<html>Assets " + fmt(a) + " = Liabilities + Equity + Net income " + fmt(li.add(e).add(ni)) + "</html>");
            sample.setVisible(L.journal.isEmpty());
        }
    }

    // ---------------------------------------------------------------- New entry
    static class EntryPage extends Page {
        final Ledger L;
        final JTextField date = field(), desc = field(), amount = field();
        final JComboBox<Account> acct = new JComboBox<>();
        final JComboBox<String> side = new JComboBox<>(new String[]{"Debit", "Credit"});
        final JTable tbl = table(new String[]{"Account", "Debit", "Credit"}, 1, 2);
        final List<Line> pending = new ArrayList<>();
        final JLabel dTot = lab("0.00", Font.BOLD, 18, TEXT), cTot = lab("0.00", Font.BOLD, 18, TEXT),
                status = lab("", Font.BOLD, 14, MUTED), notice = lab(" ", Font.BOLD, 13, GOOD);
        final RoundButton addBtn = new RoundButton("Add line", false), removeBtn = new RoundButton("Remove line", false),
                clearBtn = new RoundButton("Clear", false), postBtn = new RoundButton("Post entry", true);

        EntryPage(Ledger L) {
            this.L = L;
            date.setText(LocalDate.now().toString());
            amount.setHorizontalAlignment(JTextField.RIGHT);
            styleAccountCombo(acct);
            styleCombo(side);

            RoundedPanel head = new RoundedPanel(new GridBagLayout());
            GridBagConstraints g = new GridBagConstraints();
            g.fill = GridBagConstraints.HORIZONTAL;
            g.insets = new Insets(0, 0, 0, 14);
            g.gridx = 0;
            head.add(labeled("Date (yyyy-mm-dd)", date), g);
            g.gridx = 1;
            g.weightx = 1;
            g.insets = new Insets(0, 0, 0, 0);
            head.add(labeled("Description", desc), g);
            add(head, BorderLayout.NORTH);

            RoundedPanel mid = new RoundedPanel(new BorderLayout(0, 12));
            JPanel adder = new JPanel(new GridBagLayout());
            adder.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.fill = GridBagConstraints.HORIZONTAL;
            c.anchor = GridBagConstraints.SOUTH;
            c.insets = new Insets(0, 0, 0, 12);
            c.gridx = 0;
            c.weightx = 1;
            adder.add(labeled("Account", acct), c);
            c.gridx = 1;
            c.weightx = 0;
            adder.add(labeled("Side", side), c);
            c.gridx = 2;
            adder.add(labeled("Amount", amount), c);
            c.gridx = 3;
            c.fill = GridBagConstraints.NONE;
            c.insets = new Insets(0, 0, 0, 0);
            adder.add(addBtn, c);
            JPanel top = new JPanel(new BorderLayout(0, 10));
            top.setOpaque(false);
            top.add(lab("Journal lines", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            top.add(adder, BorderLayout.CENTER);
            widths(tbl, 420, 130, 130);
            mid.add(top, BorderLayout.NORTH);
            mid.add(scroll(tbl), BorderLayout.CENTER);
            add(mid, BorderLayout.CENTER);

            RoundedPanel foot = new RoundedPanel(new BorderLayout(16, 0));
            JPanel totals = new JPanel(new FlowLayout(FlowLayout.LEFT, 28, 0));
            totals.setOpaque(false);
            totals.add(stack("Total debits", dTot));
            totals.add(stack("Total credits", cTot));
            totals.add(stack("Status", status));
            JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 4));
            btns.setOpaque(false);
            btns.add(notice);
            btns.add(removeBtn);
            btns.add(clearBtn);
            btns.add(postBtn);
            foot.add(totals, BorderLayout.WEST);
            foot.add(btns, BorderLayout.EAST);
            add(foot, BorderLayout.SOUTH);

            addBtn.addActionListener(e -> addLine());
            amount.addActionListener(e -> addLine());
            removeBtn.addActionListener(e -> {
                int r = tbl.getSelectedRow();
                if (r < 0) {
                    warn(this, "Select a line to remove first.");
                    return;
                }
                pending.remove(r);
                rebuild();
            });
            clearBtn.addActionListener(e -> {
                pending.clear();
                rebuild();
            });
            postBtn.addActionListener(e -> post());
            refresh();
            rebuild();
        }

        BigDecimal diff() {
            BigDecimal d = BigDecimal.ZERO;
            for (Line l : pending) d = d.add(l.debit).subtract(l.credit);
            return d;
        }

        void addLine() {
            Account a = (Account) acct.getSelectedItem();
            if (a == null) return;
            BigDecimal amt;
            try {
                amt = new BigDecimal(amount.getText().trim().replace(",", ""));
            } catch (NumberFormatException ex) {
                warn(this, "Enter a valid amount, for example 1500.00");
                return;
            }
            if (amt.signum() <= 0) {
                warn(this, "The amount must be greater than zero.");
                return;
            }
            boolean dr = side.getSelectedIndex() == 0;
            pending.add(new Line(a, dr ? amt : BigDecimal.ZERO, dr ? BigDecimal.ZERO : amt));
            rebuild();
            // smart suggestion: propose the balancing amount on the opposite side
            BigDecimal d = diff();
            if (d.signum() > 0) {
                side.setSelectedIndex(1);
                amount.setText(d.toPlainString());
            } else if (d.signum() < 0) {
                side.setSelectedIndex(0);
                amount.setText(d.negate().toPlainString());
            } else {
                amount.setText("");
            }
            acct.requestFocusInWindow();
        }

        void post() {
            LocalDate dt;
            try {
                dt = LocalDate.parse(date.getText().trim());
            } catch (DateTimeParseException ex) {
                warn(this, "Please use the date format yyyy-mm-dd, for example 2026-12-06.");
                return;
            }
            try {
                Entry en = L.post(dt, desc.getText(), new ArrayList<>(pending));
                pending.clear();
                desc.setText("");
                amount.setText("");
                rebuild();
                notice.setText("Entry #" + en.id + " posted");
                Timer t = new Timer(3500, e -> notice.setText(" "));
                t.setRepeats(false);
                t.start();
            } catch (IllegalArgumentException ex) {
                warn(this, ex.getMessage());
            }
        }

        void rebuild() {
            DefaultTableModel m = model(tbl);
            m.setRowCount(0);
            BigDecimal d = BigDecimal.ZERO, c = BigDecimal.ZERO;
            for (Line l : pending) {
                m.addRow(new Object[]{l.account.toString(),
                        l.debit.signum() > 0 ? fmt(l.debit) : "", l.credit.signum() > 0 ? fmt(l.credit) : ""});
                d = d.add(l.debit);
                c = c.add(l.credit);
            }
            dTot.setText(fmt(d));
            cTot.setText(fmt(c));
            boolean bal = d.compareTo(c) == 0;
            if (pending.isEmpty()) {
                status.setText("Add lines to begin");
                status.setForeground(MUTED);
            } else if (bal) {
                status.setText("Balanced");
                status.setForeground(GOOD);
            } else {
                status.setText("Out of balance by " + fmt(d.subtract(c).abs()));
                status.setForeground(BAD);
            }
            postBtn.setEnabled(bal && pending.size() >= 2);
            removeBtn.setEnabled(!pending.isEmpty());
            clearBtn.setEnabled(!pending.isEmpty());
        }

        @Override
        void refresh() {
            Account sel = (Account) acct.getSelectedItem();
            acct.removeAllItems();
            for (Account a : L.orderedAccounts()) acct.addItem(a);
            if (sel != null && L.accounts.containsValue(sel)) acct.setSelectedItem(sel);
        }
    }

    // ---------------------------------------------------------------- Journal
    static class JournalPage extends Page {
        final Ledger L;
        final JTable tbl = table(new String[]{"Entry", "Date", "Description", "Account", "Debit", "Credit"}, 4, 5);

        JournalPage(Ledger L) {
            this.L = L;
            widths(tbl, 60, 100, 260, 260, 110, 110);
            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
            card.add(lab("All posted entries", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            card.add(scroll(tbl), BorderLayout.CENTER);
            add(card, BorderLayout.CENTER);
        }

        @Override
        void refresh() {
            DefaultTableModel m = model(tbl);
            m.setRowCount(0);
            for (int i = L.journal.size() - 1; i >= 0; i--) {
                Entry e = L.journal.get(i);
                boolean first = true;
                for (Line l : e.lines) {
                    m.addRow(new Object[]{first ? "#" + e.id : "", first ? e.date.toString() : "",
                            first ? e.description : "",
                            (l.debit.signum() > 0 ? "" : "      ") + l.account,
                            l.debit.signum() > 0 ? fmt(l.debit) : "", l.credit.signum() > 0 ? fmt(l.credit) : ""});
                    first = false;
                }
            }
        }
    }

    // ---------------------------------------------------------------- Ledger
    static class LedgerPage extends Page {
        final Ledger L;
        final JComboBox<Account> acct = new JComboBox<>();
        final JTable tbl = table(new String[]{"Date", "Entry", "Description", "Debit", "Credit", "Balance"}, 3, 4, 5);
        final JLabel ending = lab("0.00", Font.BOLD, 20, TEXT), info = lab(" ", Font.PLAIN, 13, MUTED);
        boolean updating;

        LedgerPage(Ledger L) {
            this.L = L;
            styleAccountCombo(acct);
            acct.setPreferredSize(new Dimension(360, 38));
            widths(tbl, 100, 60, 280, 110, 110, 120);

            RoundedPanel top = new RoundedPanel(new BorderLayout(16, 0));
            JPanel left = new JPanel(new BorderLayout(0, 6));
            left.setOpaque(false);
            left.add(labeled("Account", acct), BorderLayout.NORTH);
            left.add(info, BorderLayout.SOUTH);
            top.add(left, BorderLayout.WEST);
            top.add(stack("Ending balance", ending), BorderLayout.EAST);
            add(top, BorderLayout.NORTH);

            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
            card.add(lab("Transactions", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            card.add(scroll(tbl), BorderLayout.CENTER);
            add(card, BorderLayout.CENTER);
            acct.addActionListener(e -> {
                if (!updating) fill();
            });
        }

        void fill() {
            DefaultTableModel m = model(tbl);
            m.setRowCount(0);
            Account a = (Account) acct.getSelectedItem();
            if (a == null) {
                ending.setText("0.00");
                info.setText(" ");
                return;
            }
            BigDecimal run = BigDecimal.ZERO;
            for (Entry e : L.journal)
                for (Line l : e.lines) {
                    if (l.account != a) continue;
                    run = run.add(L.movement(a, l));
                    m.addRow(new Object[]{e.date.toString(), "#" + e.id, e.description,
                            l.debit.signum() > 0 ? fmt(l.debit) : "", l.credit.signum() > 0 ? fmt(l.credit) : "", fmt(run)});
                }
            ending.setText(fmt(run));
            info.setText(a.type + " account - normal " + (a.type.debitNormal ? "debit" : "credit") + " balance");
        }

        @Override
        void refresh() {
            updating = true;
            Account sel = (Account) acct.getSelectedItem();
            acct.removeAllItems();
            for (Account a : L.orderedAccounts()) acct.addItem(a);
            if (sel != null && L.accounts.containsValue(sel)) acct.setSelectedItem(sel);
            updating = false;
            fill();
        }
    }

    // ---------------------------------------------------------------- Trial balance
    static class TrialPage extends Page {
        final Ledger L;
        final JTable tbl = table(new String[]{"Code", "Account", "Type", "Debit", "Credit"}, 3, 4);
        final JLabel dTot = lab("0.00", Font.BOLD, 18, TEXT), cTot = lab("0.00", Font.BOLD, 18, TEXT),
                status = lab("", Font.BOLD, 14, GOOD);

        TrialPage(Ledger L) {
            this.L = L;
            widths(tbl, 80, 300, 110, 140, 140);
            RoundedPanel card = new RoundedPanel(new BorderLayout(0, 12));
            card.add(lab("Account balances", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            card.add(scroll(tbl), BorderLayout.CENTER);
            add(card, BorderLayout.CENTER);

            RoundedPanel foot = new RoundedPanel(new FlowLayout(FlowLayout.LEFT, 36, 0));
            foot.add(stack("Total debits", dTot));
            foot.add(stack("Total credits", cTot));
            foot.add(stack("Result", status));
            add(foot, BorderLayout.SOUTH);
        }

        @Override
        void refresh() {
            DefaultTableModel m = model(tbl);
            m.setRowCount(0);
            BigDecimal td = BigDecimal.ZERO, tc = BigDecimal.ZERO;
            for (Account a : L.accounts.values()) {
                BigDecimal d = BigDecimal.ZERO, c = BigDecimal.ZERO;
                boolean used = false;
                for (Entry e : L.journal)
                    for (Line l : e.lines)
                        if (l.account == a) {
                            used = true;
                            d = d.add(l.debit);
                            c = c.add(l.credit);
                        }
                if (!used) continue;
                BigDecimal net = d.subtract(c);
                BigDecimal dr = net.signum() > 0 ? net : BigDecimal.ZERO;
                BigDecimal cr = net.signum() < 0 ? net.negate() : BigDecimal.ZERO;
                td = td.add(dr);
                tc = tc.add(cr);
                m.addRow(new Object[]{a.code, a.name, a.type.toString(),
                        dr.signum() > 0 ? fmt(dr) : "", cr.signum() > 0 ? fmt(cr) : ""});
            }
            dTot.setText(fmt(td));
            cTot.setText(fmt(tc));
            boolean ok = td.compareTo(tc) == 0;
            status.setText(ok ? "Balanced" : "Out of balance by " + fmt(td.subtract(tc).abs()));
            status.setForeground(ok ? GOOD : BAD);
        }
    }

    // ---------------------------------------------------------------- Accounts
    static class AccountsPage extends Page {
        final Ledger L;
        final JTable tbl = table(new String[]{"Code", "Name", "Type", "Balance"}, 3);
        final JTextField code = field(), name = field();
        final JComboBox<Type> type = new JComboBox<>(Type.values());

        AccountsPage(Ledger L) {
            this.L = L;
            styleCombo(type);
            widths(tbl, 80, 300, 110, 140);
            RoundedPanel listCard = new RoundedPanel(new BorderLayout(0, 12));
            listCard.add(lab("Chart of accounts", Font.BOLD, 16, TEXT), BorderLayout.NORTH);
            listCard.add(scroll(tbl), BorderLayout.CENTER);

            RoundedPanel form = new RoundedPanel(null);
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.setPreferredSize(new Dimension(320, 0));
            form.add(lab("New account", Font.BOLD, 16, TEXT));
            form.add(Box.createVerticalStrut(14));
            form.add(labeled("Code", code));
            form.add(Box.createVerticalStrut(10));
            form.add(labeled("Name", name));
            form.add(Box.createVerticalStrut(10));
            form.add(labeled("Type", type));
            form.add(Box.createVerticalStrut(18));
            RoundButton add = new RoundButton("Add account", true);
            add.setAlignmentX(0f);
            add.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            add.addActionListener(e -> {
                try {
                    L.addAccount(code.getText().trim(), name.getText().trim(), (Type) type.getSelectedItem());
                    code.setText("");
                    name.setText("");
                } catch (IllegalArgumentException ex) {
                    warn(this, ex.getMessage());
                }
            });
            form.add(add);
            form.add(Box.createVerticalGlue());

            JPanel row = new JPanel(new BorderLayout(16, 0));
            row.setOpaque(false);
            row.add(listCard, BorderLayout.CENTER);
            row.add(form, BorderLayout.EAST);
            add(row, BorderLayout.CENTER);
        }

        @Override
        void refresh() {
            DefaultTableModel m = model(tbl);
            m.setRowCount(0);
            for (Account a : L.orderedAccounts())
                m.addRow(new Object[]{a.code, a.name, a.type.toString(), fmt(L.balance(a))});
        }
    }

    // =====================================================================
    //  SHELL (sidebar + header + pages)
    // =====================================================================
    static class Shell extends JPanel {
        final Ledger L;
        final Path file;
        final Path accountsFile;
        final FinSyncAuth.User user;
        final Runnable onLogout;
        final CardLayout cards = new CardLayout();
        final JPanel content = new JPanel(cards);
        final Map<String, Page> pages = new LinkedHashMap<>();
        final Map<String, NavButton> navs = new LinkedHashMap<>();
        final Map<String, String> subs = new HashMap<>();
        final JLabel title = lab("", Font.BOLD, 26, TEXT), sub = lab(" ", Font.PLAIN, 14, MUTED);
        final RoundButton headerNewEntry = new RoundButton("+ New journal entry", true);

        Shell(Ledger L, Path file, Path accountsFile, FinSyncAuth.User user, Runnable onLogout) {
            super(new BorderLayout());
            this.L = L;
            this.file = file;
            this.accountsFile = accountsFile;
            this.user = user;
            this.onLogout = onLogout;
            setBackground(BG);

            pages.put("Dashboard", new DashboardPage(L, this::show));
            pages.put("New Entry", new EntryPage(L));
            pages.put("Journal", new JournalPage(L));
            pages.put("Ledger", new LedgerPage(L));
            pages.put("Trial Balance", new TrialPage(L));
            pages.put("Accounts", new AccountsPage(L));
            subs.put("Dashboard", "A quick look at your books - as of " +
                    LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy")));
            subs.put("New Entry", "Record a transaction - debits must equal credits before you can post");
            subs.put("Journal", "Every posted entry, newest first");
            subs.put("Ledger", "Account activity with a running balance");
            subs.put("Trial Balance", "Confirm that total debits equal total credits");
            subs.put("Accounts", "Manage your chart of accounts");

            JPanel side = new JPanel();
            side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
            side.setBackground(SIDEBAR);
            side.setPreferredSize(new Dimension(200, 0));
            side.setBorder(new EmptyBorder(26, 16, 20, 16));
            JLabel logo = lab("<html><span style='color:#58C8C1'>Fin</span>Sync</html>", Font.BOLD, 21, Color.WHITE);
            logo.setBorder(new EmptyBorder(0, 6, 4, 0));
            side.add(logo);
            JLabel tag = lab("Dive into your " + "next chapter.", Font.PLAIN, 12, new Color(0x8A94AD));
            tag.setBorder(new EmptyBorder(0, 6, 24, 0));
            side.add(tag);
            JLabel menu = lab("MENU", Font.BOLD, 10, new Color(0x829AAD));
            menu.setBorder(new EmptyBorder(0, 18, 10, 0));
            side.add(menu);

            content.setOpaque(false);
            for (String name : pages.keySet()) {
                NavButton b = new NavButton(name);
                b.setAlignmentX(0f);
                b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
                b.setPreferredSize(new Dimension(200, 42));
                b.addActionListener(e -> show(name));
                navs.put(name, b);
                side.add(b);
                side.add(Box.createVerticalStrut(4));
                content.add(pages.get(name), name);
            }
            side.add(Box.createVerticalGlue());
            JLabel signedIn = lab("Signed in as " + user.name, Font.PLAIN, 12, new Color(0xC7D0E5));
            signedIn.setBorder(new EmptyBorder(0, 6, 8, 0));
            side.add(signedIn);
            RoundButton logout = new RoundButton("Log out", false);
            logout.setAlignmentX(0f);
            logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
            logout.addActionListener(e -> {
                confirmLogout(this, user.name, onLogout);
            });
            side.add(logout);
            side.add(Box.createVerticalStrut(10));
            side.add(lab("Saved automatically", Font.PLAIN, 12, new Color(0x8A94AD)));

            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            JPanel titleBox = new JPanel();
            titleBox.setOpaque(false);
            titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
            title.setAlignmentX(0f);
            sub.setAlignmentX(0f);
            titleBox.add(title);
            titleBox.add(Box.createVerticalStrut(2));
            titleBox.add(sub);
            head.add(titleBox, BorderLayout.WEST);

            headerNewEntry.setVisible(false);
            headerNewEntry.addActionListener(e -> show("New Entry"));
            head.add(headerNewEntry, BorderLayout.EAST);

            JPanel main = new JPanel(new BorderLayout(0, 18));
            main.setOpaque(false);
            main.setBorder(new EmptyBorder(26, 30, 26, 30));
            main.add(head, BorderLayout.NORTH);
            main.add(content, BorderLayout.CENTER);

            add(side, BorderLayout.WEST);
            add(main, BorderLayout.CENTER);

            L.listeners.add(this::onChange);
            for (Page p : pages.values()) p.refresh();
            show("Dashboard");
        }

        void onChange() {
            for (Page p : pages.values()) p.refresh();
            if (file != null) {
                try {
                    L.save(file);
                } catch (IOException ex) {
                    System.err.println("Could not save: " + ex.getMessage());
                }
            }
            if (accountsFile != null) {
                try {
                    L.saveAccounts(accountsFile);
                } catch (IOException ex) {
                    System.err.println("Could not save accounts: " + ex.getMessage());
                }
            }
        }

        void show(String name) {
            cards.show(content, name);
            title.setText(name);
            sub.setText(subs.getOrDefault(name, " "));
            headerNewEntry.setVisible(name.equals("Dashboard"));
            for (Map.Entry<String, NavButton> en : navs.entrySet()) {
                en.getValue().active = en.getKey().equals(name);
                en.getValue().repaint();
            }
            pages.get(name).refresh();
        }
    }

    static void launch() {
        SwingUtilities.invokeLater(() -> {
            try {
                for (UIManager.LookAndFeelInfo i : UIManager.getInstalledLookAndFeels())
                    if ("Nimbus".equals(i.getName())) {
                        UIManager.setLookAndFeel(i.getClassName());
                        break;
                    }
            } catch (Exception ignored) {
            }
            openAuth();
        });
    }

    private static void openAuth() {
        FinSyncAuth.launch(FinSyncUI::openMain);
    }

    private static void openMain(FinSyncAuth.User user, JFrame frame) {
        SwingUtilities.invokeLater(() -> {
            Path directory = Paths.get(System.getProperty("user.home"), ".finsync");
            Path file = directory.resolve("data.txt");
            Path accountsFile = directory.resolve("accounts.txt");
            frame.setContentPane(new Shell(
                    FinSyncApp.open(file, accountsFile), file, accountsFile, user,
                    () -> {
                        FinSyncAuth.show(frame, FinSyncUI::openMain);
                    }));
            frame.setTitle("FinSync - Journal & General Ledger");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(1240, 780);
            frame.setMinimumSize(new Dimension(1040, 660));
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setVisible(true);
        });
    }
}