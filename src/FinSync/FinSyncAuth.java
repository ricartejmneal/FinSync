package FinSync;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.BiConsumer;
import java.util.prefs.Preferences;

final class FinSyncAuth {
    static final Color BG = new Color(0xF3F6F8);
    static final Color TEXT = new Color(0x1F2937);
    static final Color MUTED = new Color(0x718096);
    static final Color LINE = new Color(0xDFE6E8);
    static final Color TEAL = new Color(0x087F83);
    static final Color TEAL_DARK = new Color(0x076C70);
    static final Color AQUA = new Color(0x58D8CB);
    private static final String REMEMBERED_EMAIL_KEY = "rememberedEmail";

    static final class User {
        final String name;
        final String email;

        User(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }

    static void launch(BiConsumer<User, JFrame> onLogin) {
        SwingUtilities.invokeLater(() -> {
            try {
                AuthDatabase.initialize();
                new AuthFrame(onLogin).setVisible(true);
            } catch (AuthDatabase.AuthException ex) {
                showDatabaseError(ex);
            }
        });
    }

    static void show(JFrame frame, BiConsumer<User, JFrame> onLogin) {
        SwingUtilities.invokeLater(() -> {
            try {
                AuthDatabase.initialize();
                AuthFrame auth = new AuthFrame(onLogin);
                auth.attachTo(frame);
            } catch (AuthDatabase.AuthException ex) {
                showDatabaseError(ex);
            }
        });
    }

    private static void showDatabaseError(AuthDatabase.AuthException ex) {
        JOptionPane.showMessageDialog(null, ex.getMessage(), "MySQL setup required", JOptionPane.ERROR_MESSAGE);
    }

    static Font font(int style, int size) {
        return new Font("Segoe UI", style, size);
    }

    static JLabel label(String text, int style, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(style, size));
        label.setForeground(color);
        return label;
    }

    static JLabel formLabel(String text) {
        JLabel label = label(text, Font.PLAIN, 12, TEXT);
        label.setAlignmentX(0f);
        return label;
    }

    static JTextField authField(String hint) {
        return new HintTextField(hint);
    }

    static JPasswordField authPasswordField(String hint) {
        return new HintPasswordField(hint);
    }

    private static void styleField(JTextComponent field) {
        field.setFont(font(Font.PLAIN, 13));
        field.setForeground(TEXT);
        field.setCaretColor(TEAL);
        field.setBackground(Color.WHITE);
        field.setBorder(new CompoundBorder(
                new LineBorder(LINE, 1, true),
                new EmptyBorder(7, 11, 7, 11)));
        field.setPreferredSize(new Dimension(280, 42));
    }

    private static void paintHint(JTextComponent field, Graphics graphics, String hint, boolean empty) {
        if (!empty || field.hasFocus()) return;
        Graphics2D g2 = (Graphics2D) graphics.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setFont(field.getFont());
        g2.setColor(new Color(0x7C9298));
        FontMetrics metrics = g2.getFontMetrics();
        Insets insets = field.getInsets();
        int y = (field.getHeight() - metrics.getHeight()) / 2 + metrics.getAscent();
        g2.drawString(hint, insets.left, y);
        g2.dispose();
    }

    private static final class HintTextField extends JTextField {
        private final String hint;

        HintTextField(String hint) {
            this.hint = hint;
            styleField(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint, getText().isEmpty());
        }
    }

    private static final class HintPasswordField extends JPasswordField {
        private final String hint;

        HintPasswordField(String hint) {
            this.hint = hint;
            styleField(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            paintHint(this, g, hint, getPassword().length == 0);
        }
    }

    static JButton linkButton(String text, Runnable action) {
        JButton button = new JButton(text);
        button.setFont(font(Font.BOLD, 11));
        button.setForeground(TEAL);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setMargin(new Insets(2, 4, 2, 4));
        button.addActionListener(e -> action.run());
        return button;
    }

    static JButton primaryButton(String text) {
        return new AuthButton(text);
    }

    static void showAuthDialog(Component parent, String title, String message, boolean warning) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(new Color(0xB9D7D8));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(24, 28, 22, 28));

        JPanel titleRow = new JPanel(new BorderLayout(12, 0));
        titleRow.setOpaque(false);
        JPanel icon = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(warning ? new Color(0xFFF4CC) : new Color(0xE7F3F3));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(warning ? new Color(0xC58A00) : TEAL);
                g2.setFont(font(Font.BOLD, 18));
                FontMetrics fm = g2.getFontMetrics();
                String symbol = warning ? "!" : "i";
                g2.drawString(symbol, (getWidth() - fm.stringWidth(symbol)) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        icon.setOpaque(false);
        icon.setPreferredSize(new Dimension(44, 44));
        titleRow.add(icon, BorderLayout.WEST);
        titleRow.add(label(title, Font.BOLD, 18, TEXT), BorderLayout.CENTER);
        card.add(titleRow, BorderLayout.NORTH);

        JLabel copy = label("<html><body style='width:300px'>" + escapeHtml(message) + "</body></html>",
                Font.PLAIN, 13, MUTED);
        copy.setBorder(new EmptyBorder(16, 56, 16, 0));
        card.add(copy, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        JButton ok = primaryButton("OK");
        ok.setPreferredSize(new Dimension(96, 38));
        ok.setMaximumSize(new Dimension(96, 38));
        ok.addActionListener(e -> dialog.dispose());
        actions.add(ok);
        card.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(card);
        dialog.setSize(410, 210);
        dialog.setShape(new RoundRectangle2D.Double(0, 0, 410, 210, 20, 20));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(ok);
        dialog.setVisible(true);
    }

    static boolean showAuthConfirm(Component parent, String title, JComponent form) {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(parent),
                title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setUndecorated(true);
        dialog.setResizable(false);
        dialog.setBackground(new Color(0, 0, 0, 0));

        JPanel card = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 18, 18);
                g2.setColor(LINE);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(new EmptyBorder(22, 24, 20, 24));

        JLabel heading = label(title, Font.BOLD, 18, TEXT);
        heading.setBorder(new EmptyBorder(0, 0, 14, 0));
        card.add(heading, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);

        final boolean[] confirmed = {false};
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.setBorder(new EmptyBorder(14, 0, 0, 0));
        JButton cancel = new AuthButton("Cancel");
        cancel.setPreferredSize(new Dimension(96, 38));
        JButton accept = primaryButton("Reset password");
        accept.setPreferredSize(new Dimension(150, 38));
        cancel.addActionListener(e -> dialog.dispose());
        accept.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });
        actions.add(cancel);
        actions.add(accept);
        card.add(actions, BorderLayout.SOUTH);

        dialog.setContentPane(card);
        dialog.pack();
        int width = Math.max(420, dialog.getPreferredSize().width);
        int height = Math.max(500, dialog.getPreferredSize().height);
        dialog.setSize(width, height);
        dialog.setShape(new RoundRectangle2D.Double(0, 0, width, height, 20, 20));
        dialog.setLocationRelativeTo(parent);
        dialog.getRootPane().setDefaultButton(cancel);
        dialog.setVisible(true);
        return confirmed[0];
    }

    private static String escapeHtml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static final class AuthButton extends JButton {
        AuthButton(String text) {
            super(text);
            setFont(font(Font.BOLD, 13));
            setForeground(Color.WHITE);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(280, 44));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color fill = getModel().isPressed() ? TEAL_DARK
                    : getModel().isRollover() ? new Color(0x099096) : TEAL;
            g2.setColor(fill);
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
            g2.setFont(getFont());
            g2.setColor(getForeground());
            FontMetrics metrics = g2.getFontMetrics();
            g2.drawString(getText(),
                    (getWidth() - metrics.stringWidth(getText())) / 2,
                    (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
            g2.dispose();
        }
    }

    private static final class AuthFrame extends JFrame {
        private final CardLayout cards = new CardLayout();
        private final JPanel pages = new JPanel(cards);
        private final BiConsumer<User, JFrame> onLogin;
        private final BrandPanel brand;
        private final FinSyncLoginPage loginPage;
        private JFrame ownerFrame;

        AuthFrame(BiConsumer<User, JFrame> onLogin) {
            super("FinSync");
            this.onLogin = onLogin;
            ownerFrame = this;
            brand = new BrandPanel();
            loginPage = new FinSyncLoginPage(
                    this::handleLogin,
                    () -> showPage("signup"),
                    this::showPasswordHelp,
                    loadRememberedEmail());
            pages.setOpaque(false);
            pages.setPreferredSize(new Dimension(390, 480));
            pages.add(loginPage, "login");
            pages.add(buildSignupPage(), "signup");

            JPanel authPanel = buildAuthPanel();
            brand.setMinimumSize(new Dimension(400, 0));
            authPanel.setMinimumSize(new Dimension(420, 0));

            JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, brand, authPanel);
            split.setResizeWeight(0.585);
            split.setDividerSize(0);
            split.setBorder(null);
            split.setContinuousLayout(true);

            setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            setMinimumSize(new Dimension(900, 600));
            setSize(1100, 700);
            setExtendedState(JFrame.MAXIMIZED_BOTH);
            setContentPane(split);
            setLocationRelativeTo(null);
        }

        void attachTo(JFrame frame) {
            ownerFrame = frame;
            frame.setTitle("FinSync");
            frame.setMinimumSize(new Dimension(900, 600));
            frame.setSize(1100, 700);
            frame.setExtendedState(JFrame.MAXIMIZED_BOTH);
            frame.setContentPane(getContentPane());
            frame.setLocationRelativeTo(null);
            frame.revalidate();
            frame.repaint();
        }

        private JPanel buildAuthPanel() {
            JPanel panel = new JPanel(new BorderLayout());
            panel.setBackground(BG);

            JPanel top = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
            top.setOpaque(false);
            top.setBorder(new EmptyBorder(24, 30, 0, 38));
            top.add(linkButton("Need help?", this::showHelp));
            panel.add(top, BorderLayout.NORTH);

            JPanel center = new JPanel(new GridBagLayout());
            center.setOpaque(false);
            center.setBorder(new EmptyBorder(8, 42, 8, 42));
            center.add(pages);
            panel.add(center, BorderLayout.CENTER);

            JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 0));
            footer.setOpaque(false);
            footer.setBorder(new EmptyBorder(0, 12, 28, 12));
            footer.add(label("© FinSync", Font.PLAIN, 10, MUTED));
            footer.add(linkButton("Privacy", this::showPrivacy));
            footer.add(linkButton("Terms", this::showTerms));
            panel.add(footer, BorderLayout.SOUTH);
            return panel;
        }

        private static JPanel fieldGroup(String title, JComponent field) {
            JPanel group = new JPanel();
            group.setOpaque(false);
            group.setLayout(new BoxLayout(group, BoxLayout.Y_AXIS));
            group.setAlignmentX(0f);
            JLabel label = formLabel(title);
            label.setBorder(new EmptyBorder(0, 0, 7, 0));
            group.add(label);
            field.setAlignmentX(0f);
            field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
            group.add(field);
            return group;
        }

        private JPanel buildSignupPage() {
            JPanel panel = new JPanel();
            panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
            panel.setOpaque(false);

            JLabel title = label("Create an account", Font.BOLD, 30, TEXT);
            title.setAlignmentX(0f);
            panel.add(title);
            panel.add(Box.createVerticalStrut(5));

            JLabel subtitle = label("Start your next chapter with FinSync.", Font.PLAIN, 13, MUTED);
            subtitle.setAlignmentX(0f);
            panel.add(subtitle);
            panel.add(Box.createVerticalStrut(30));

            JTextField name = authField("Enter your full name");
            JTextField email = authField("you@example.com");
            JPasswordField password = authPasswordField("Create a password");
            panel.add(fieldGroup("Full name", name));
            panel.add(Box.createVerticalStrut(15));
            panel.add(fieldGroup("Email address", email));
            panel.add(Box.createVerticalStrut(15));
            panel.add(fieldGroup("Password", password));
            panel.add(Box.createVerticalStrut(8));

            JLabel hint = label("Use at least 8 characters.", Font.PLAIN, 11, MUTED);
            hint.setAlignmentX(0f);
            panel.add(hint);
            panel.add(Box.createVerticalStrut(10));

            JCheckBox agree = new JCheckBox();
            agree.setOpaque(false);
            agree.setFocusPainted(false);
            agree.setBorder(new EmptyBorder(0, 0, 0, 0));
            JLabel terms = label(
                    "I understand my account is stored in MySQL.",
                    Font.PLAIN, 10, MUTED);
            JPanel agreement = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
            agreement.setOpaque(false);
            agreement.setAlignmentX(0f);
            agreement.add(agree);
            agreement.add(terms);
            agreement.add(linkButton("Privacy", this::showPrivacy));
            agreement.add(linkButton("Terms", this::showTerms));
            panel.add(agreement);
            panel.add(Box.createVerticalStrut(20));

            JButton create = primaryButton("Create account");
            create.setAlignmentX(0f);
            create.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            Runnable submit = () -> {
                try {
                    String recoveryCode = AuthDatabase.createAccount(name.getText().trim(), email.getText().trim(),
                            new String(password.getPassword()), agree.isSelected());
                    showRecoveryCode(recoveryCode);
                    loginPage.showAccountCreated(email.getText().trim());
                    showPage("login");
                    name.setText("");
                    email.setText("");
                    password.setText("");
                    agree.setSelected(false);
                } catch (IllegalArgumentException | AuthDatabase.AuthException ex) {
                    showAuthDialog(this, "Create account", ex.getMessage(), true);
                }
            };
            create.addActionListener(e -> submit.run());
            password.addActionListener(e -> submit.run());
            panel.add(create);
            panel.add(Box.createVerticalStrut(18));

            JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
            switchRow.setOpaque(false);
            switchRow.setAlignmentX(0f);
            switchRow.add(label("Already have an account? ", Font.PLAIN, 12, MUTED));
            switchRow.add(linkButton("Sign in", () -> showPage("login")));
            panel.add(switchRow);
            return panel;
        }

        private void showPage(String page) {
            cards.show(pages, page);
            brand.showSignup(page.equals("signup"));
        }

        private void handleLogin(String email, String password, boolean remember) {
            try {
                User user = AuthDatabase.authenticate(email, password);
                try {
                    String recoveryCode = AuthDatabase.ensureRecoveryCode(email);
                    if (recoveryCode != null) showRecoveryCode(recoveryCode);
                } catch (AuthDatabase.AuthException ex) {
                    showAuthDialog(this, "Password recovery",
                            "You are signed in, but a recovery code could not be saved: " + ex.getMessage(), true);
                }
                saveRememberedEmail(email, remember);
                onLogin.accept(user, ownerFrame);
            } catch (IllegalArgumentException | AuthDatabase.AuthException ex) {
                showAuthDialog(this, "Sign in", ex.getMessage(), true);
            }
        }

        private void showPasswordHelp() {
            JTextField email = authField("you@example.com");
            JTextField recoveryCode = authField("Recovery code");
            JPasswordField password = authPasswordField("New password (at least 8 characters)");
            JPasswordField confirm = authPasswordField("Confirm new password");

            JPanel form = new JPanel();
            form.setOpaque(false);
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.setPreferredSize(new Dimension(340, 370));
            form.add(label("Reset your account password", Font.BOLD, 18, TEXT));
            form.add(Box.createVerticalStrut(8));
            form.add(label("<html><body style='width:310px'>Enter the recovery code shown when you created your account.</body></html>",
                    Font.PLAIN, 12, MUTED));
            form.add(Box.createVerticalStrut(14));
            form.add(fieldGroup("Email address", email));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("Recovery code", recoveryCode));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("New password", password));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("Confirm password", confirm));

            if (!showAuthConfirm(this, "Password recovery", form)) return;

            try {
                AuthDatabase.resetPassword(email.getText().trim(), recoveryCode.getText().trim(),
                        new String(password.getPassword()), new String(confirm.getPassword()));
                showAuthDialog(this, "Password reset",
                        "Your password was reset. You can now sign in.", false);
            } catch (IllegalArgumentException | AuthDatabase.AuthException ex) {
                showAuthDialog(this, "Password reset", ex.getMessage(), true);
            }
        }

        private void showRecoveryCode(String recoveryCode) {
            JTextArea code = new JTextArea(recoveryCode, 2, 36);
            code.setEditable(false);
            code.setLineWrap(true);
            code.setWrapStyleWord(true);
            code.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
            code.setBorder(new EmptyBorder(10, 10, 10, 10));
            showAuthDialog(this, "Your recovery code",
                    "Save this recovery code now. FinSync cannot show it again.\n"
                            + "Keep it private; anyone with it can reset your password.\n\n"
                            + recoveryCode, true);
        }

        private void showHelp() {
            showAuthDialog(this, "FinSync help",
                    "FinSync stores account credentials in the configured MySQL database. "
                            + "Use the Create an account link to add a profile.",
                    false);
        }

        private void showPrivacy() {
            showAuthDialog(this, "Privacy information",
                    "FinSync stores account credentials and salted PBKDF2 password hashes in your configured "
                            + "MySQL database. Configure database access only for trusted users.",
                    false);
        }

        private void showTerms() {
            showAuthDialog(this, "Local use",
                    "FinSync is a desktop application. It has no published online terms of service. "
                            + "The checkbox confirms that you understand your account is stored in MySQL.",
                    false);
        }

        private static String loadRememberedEmail() {
            try {
                return Preferences.userNodeForPackage(FinSyncAuth.class)
                        .get(REMEMBERED_EMAIL_KEY, "");
            } catch (SecurityException ex) {
                System.err.println("Could not read the remembered email preference: " + ex.getMessage());
                return "";
            }
        }

        private void saveRememberedEmail(String email, boolean remember) {
            try {
                Preferences preferences = Preferences.userNodeForPackage(FinSyncAuth.class);
                if (remember) preferences.put(REMEMBERED_EMAIL_KEY, email.trim());
                else preferences.remove(REMEMBERED_EMAIL_KEY);
            } catch (SecurityException ex) {
                showAuthDialog(this, "FinSync",
                        "You are signed in, but the Remember me setting could not be saved.", true);
            }
        }

    }

    private static final class BrandPanel extends JPanel {
        private final JLabel copy = label(
                "<html><body style='width:330px'>Welcome to FinSync. A fresh perspective<br>"
                        + "is just below the surface.</body></html>",
                Font.PLAIN, 15, new Color(0xD5E8E9));

        BrandPanel() {
            setLayout(new BorderLayout());
            setOpaque(false);
            add(buildBrandHeader(), BorderLayout.NORTH);
            add(buildBrandMessage(), BorderLayout.CENTER);
            add(buildBrandFooter(), BorderLayout.SOUTH);
        }

        private JPanel buildBrandHeader() {
            JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            header.setOpaque(false);
            header.setBorder(new EmptyBorder(36, 42, 0, 18));

            JPanel mark = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(new Color(0x00AEB4));
                    g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                    g2.setColor(new Color(0x77F0E2));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.drawOval(1, 1, getWidth() - 3, getHeight() - 3);
                    g2.setFont(font(Font.BOLD, 9));
                    FontMetrics metrics = g2.getFontMetrics();
                    g2.setColor(Color.WHITE);
                    g2.drawString("FinSync", (getWidth() - metrics.stringWidth("FinSync")) / 2,
                            (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
                    g2.dispose();
                }
            };
            mark.setOpaque(false);
            mark.setPreferredSize(new Dimension(46, 46));

            JPanel name = new JPanel();
            name.setOpaque(false);
            name.setLayout(new BoxLayout(name, BoxLayout.Y_AXIS));
            JLabel logo = label("FinSync", Font.BOLD, 21, Color.WHITE);
            JLabel tagline = label("CONNECTED BY THE OCEAN", Font.PLAIN, 8, new Color(0xC5E4E5));
            name.add(logo);
            name.add(Box.createVerticalStrut(2));
            name.add(tagline);

            header.add(mark);
            header.add(name);
            return header;
        }

        private JPanel buildBrandMessage() {
            JPanel message = new JPanel();
            message.setOpaque(false);
            message.setLayout(new BoxLayout(message, BoxLayout.Y_AXIS));
            message.setBorder(new EmptyBorder(0, 52, 0, 36));
            message.add(Box.createVerticalGlue());

            JLabel eyebrow = label("A DEEPER CONNECTION", Font.BOLD, 10, new Color(0xA7F2E9));
            eyebrow.setAlignmentX(0f);
            message.add(eyebrow);
            message.add(Box.createVerticalStrut(20));

            JLabel headline = label(
                    "<html>Dive into your<br>next chapter.</html>",
                    Font.BOLD, 42, Color.WHITE);
            headline.setAlignmentX(0f);
            message.add(headline);
            message.add(Box.createVerticalStrut(20));

            copy.setAlignmentX(0f);
            message.add(copy);
            message.add(Box.createVerticalGlue());
            return message;
        }

        void showSignup(boolean signup) {
            copy.setText(signup
                    ? "<html><body style='width:330px'>Join FinSync. A fresh perspective<br>"
                            + "is just below the surface.</body></html>"
                    : "<html><body style='width:330px'>Welcome to FinSync. A fresh perspective<br>"
                            + "is just below the surface.</body></html>");
        }

        private JPanel buildBrandFooter() {
            JPanel footer = new JPanel();
            footer.setOpaque(false);
            footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));
            footer.setBorder(new EmptyBorder(0, 54, 46, 20));
            JPanel rule = new JPanel();
            rule.setBackground(AQUA);
            rule.setMaximumSize(new Dimension(28, 2));
            rule.setPreferredSize(new Dimension(28, 2));
            rule.setAlignmentX(0f);
            footer.add(rule);
            footer.add(Box.createVerticalStrut(14));
            JLabel slogan = label("Stay curious. Go deeper.", Font.PLAIN, 10, new Color(0xC5E4E5));
            slogan.setAlignmentX(0f);
            footer.add(slogan);
            return footer;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            int width = getWidth();
            int height = getHeight();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setPaint(new GradientPaint(0, 0, new Color(0x087F83), 0, height, new Color(0x123247)));
            g2.fillRect(0, 0, width, height);

            g2.setComposite(AlphaComposite.SrcOver.derive(0.12f));
            for (int i = 0; i < 6; i++) {
                Path2D beam = new Path2D.Float();
                float start = width * (0.18f + i * 0.13f);
                beam.moveTo(start, 0);
                beam.lineTo(start + width * 0.035f, 0);
                beam.lineTo(start + width * 0.23f, height);
                beam.lineTo(start + width * 0.10f, height);
                beam.closePath();
                g2.setColor(new Color(0xB9F0ED));
                g2.fill(beam);
            }

            g2.setComposite(AlphaComposite.SrcOver.derive(0.78f));
            g2.setColor(new Color(0x052D36));
            Path2D tail = new Path2D.Float();
            tail.moveTo(width * 0.59, height * 0.70);
            tail.curveTo(width * 0.57, height * 0.78, width * 0.61, height * 0.86, width * 0.60, height * 0.96);
            tail.curveTo(width * 0.66, height * 0.89, width * 0.63, height * 0.79, width * 0.62, height * 0.70);
            tail.closePath();
            g2.fill(tail);

            Graphics2D manta = (Graphics2D) g2.create();
            manta.translate(width * 0.10, height * 0.24);
            manta.scale(width * 0.80 / 1000.0, height * 0.57 / 1000.0);
            Path2D silhouette = new Path2D.Float();
            silhouette.moveTo(500, 500);
            silhouette.curveTo(450, 470, 370, 400, 250, 365);
            silhouette.curveTo(245, 430, 305, 490, 390, 525);
            silhouette.curveTo(310, 555, 235, 625, 175, 705);
            silhouette.curveTo(310, 685, 410, 620, 468, 570);
            silhouette.curveTo(488, 558, 512, 558, 532, 570);
            silhouette.curveTo(590, 620, 690, 685, 825, 705);
            silhouette.curveTo(765, 625, 690, 555, 610, 525);
            silhouette.curveTo(695, 490, 755, 430, 750, 365);
            silhouette.curveTo(630, 400, 550, 470, 500, 500);
            silhouette.closePath();
            manta.setColor(new Color(0x062D35));
            manta.fill(silhouette);
            manta.dispose();

            g2.setComposite(AlphaComposite.SrcOver.derive(0.18f));
            g2.setColor(new Color(0xD8FFFF));
            for (int i = 0; i < 24; i++) {
                int x = (int) ((i * 97L + 53) % Math.max(width, 1));
                int y = (int) ((i * 131L + 79) % Math.max(height, 1));
                int diameter = i % 4 == 0 ? 4 : 2;
                g2.fillOval(x, y, diameter, diameter);
            }

            g2.setComposite(AlphaComposite.SrcOver.derive(0.12f));
            g2.setStroke(new BasicStroke(1.2f));
            g2.setColor(new Color(0xD1F8F5));
            for (int i = 0; i < 5; i++) {
                int y = (int) (height * (0.57 + i * 0.08));
                g2.drawArc(-width / 5 + i * 44, y, width + width / 4, 90, 8, 145);
            }
            g2.dispose();
        }
    }
}
