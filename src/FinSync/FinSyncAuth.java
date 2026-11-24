package FinSync;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

final class FinSyncAuth {
    static final Color BG = new Color(0xF9FCFC);
    static final Color TEXT = new Color(0x15373D);
    static final Color MUTED = new Color(0x617C83);
    static final Color LINE = new Color(0xCAD9DC);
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

    static void launch(Consumer<User> onLogin) {
        SwingUtilities.invokeLater(() -> new AuthFrame(onLogin).setVisible(true));
    }

    static Font font(int style, int size) {
        return new Font("SansSerif", style, size);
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
        private final Consumer<User> onLogin;
        private final BrandPanel brand;
        private final FinSyncLoginPage loginPage;

        AuthFrame(Consumer<User> onLogin) {
            super("FinSync");
            this.onLogin = onLogin;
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
                    "I understand my data is stored locally.",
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
                    String recoveryCode = createAccount(name.getText().trim(), email.getText().trim(),
                            new String(password.getPassword()), agree.isSelected());
                    showRecoveryCode(recoveryCode);
                    loginPage.showAccountCreated(email.getText().trim());
                    showPage("login");
                    name.setText("");
                    email.setText("");
                    password.setText("");
                    agree.setSelected(false);
                } catch (IllegalArgumentException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Create account",
                            JOptionPane.WARNING_MESSAGE);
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
                User user = authenticate(email, password);
                try {
                    String recoveryCode = ensureRecoveryCode(email);
                    if (recoveryCode != null) showRecoveryCode(recoveryCode);
                } catch (IOException ex) {
                    JOptionPane.showMessageDialog(this,
                            "You are signed in, but a recovery code could not be saved: " + ex.getMessage(),
                            "Password recovery", JOptionPane.WARNING_MESSAGE);
                }
                saveRememberedEmail(email, remember);
                dispose();
                onLogin.accept(user);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Sign in", JOptionPane.WARNING_MESSAGE);
            }
        }

        private void showPasswordHelp() {
            JTextField email = authField("Email address or username");
            JTextField recoveryCode = authField("Recovery code");
            JPasswordField password = authPasswordField("New password (at least 8 characters)");
            JPasswordField confirm = authPasswordField("Confirm new password");

            JPanel form = new JPanel();
            form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
            form.setPreferredSize(new Dimension(340, 250));
            form.add(label("Reset a local account password", Font.BOLD, 18, TEXT));
            form.add(Box.createVerticalStrut(8));
            form.add(label("Enter the recovery code saved when you created your account.",
                    Font.PLAIN, 12, MUTED));
            form.add(Box.createVerticalStrut(14));
            form.add(fieldGroup("Email or username", email));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("Recovery code", recoveryCode));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("New password", password));
            form.add(Box.createVerticalStrut(8));
            form.add(fieldGroup("Confirm password", confirm));

            int choice = JOptionPane.showConfirmDialog(this, form,
                    "Password recovery", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (choice != JOptionPane.OK_OPTION) return;

            try {
                resetPassword(email.getText().trim(), recoveryCode.getText().trim(),
                        new String(password.getPassword()), new String(confirm.getPassword()));
                JOptionPane.showMessageDialog(this,
                        "Your password was reset. You can now sign in.",
                        "Password reset", JOptionPane.INFORMATION_MESSAGE);
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(),
                        "Password reset", JOptionPane.WARNING_MESSAGE);
            }
        }

        private void showRecoveryCode(String recoveryCode) {
            JTextArea code = new JTextArea(recoveryCode, 2, 36);
            code.setEditable(false);
            code.setLineWrap(true);
            code.setWrapStyleWord(true);
            code.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
            code.setBorder(new EmptyBorder(10, 10, 10, 10));
            JOptionPane.showMessageDialog(this,
                    new Object[]{
                            "Save this recovery code now. FinSync cannot show it again.",
                            "Keep it private; anyone with it can reset your password.",
                            code
                    },
                    "Your recovery code", JOptionPane.WARNING_MESSAGE);
        }

        private void showHelp() {
            JOptionPane.showMessageDialog(this,
                    "FinSync keeps accounts and accounting data on this computer. "
                            + "Use the Create an account link to set up a local profile.",
                    "FinSync help", JOptionPane.INFORMATION_MESSAGE);
        }

        private void showPrivacy() {
            JOptionPane.showMessageDialog(this,
                    "FinSync stores account and accounting data on this computer. Passwords are stored "
                            + "as PBKDF2 hashes. The app does not currently sync data to an online service.",
                    "Privacy information", JOptionPane.INFORMATION_MESSAGE);
        }

        private void showTerms() {
            JOptionPane.showMessageDialog(this,
                    "FinSync is a local desktop application. It has no published online terms of service. "
                            + "The checkbox confirms that you understand your account and accounting data "
                            + "are stored on this device.",
                    "Local use", JOptionPane.INFORMATION_MESSAGE);
        }

        private static Path usersFile() {
            return Paths.get(System.getProperty("user.home"), ".finsync", "users.txt");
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
                JOptionPane.showMessageDialog(this,
                        "You are signed in, but the Remember me setting could not be saved.",
                        "FinSync", JOptionPane.WARNING_MESSAGE);
            }
        }

        private static String hashPassword(String password, String salt) {
            try {
                javax.crypto.SecretKeyFactory factory =
                        javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
                javax.crypto.spec.PBEKeySpec spec =
                        new javax.crypto.spec.PBEKeySpec(password.toCharArray(),
                                Base64.getDecoder().decode(salt), 120000, 256);
                byte[] hash = factory.generateSecret(spec).getEncoded();
                spec.clearPassword();
                return Base64.getEncoder().encodeToString(hash);
            } catch (Exception ex) {
                throw new IllegalArgumentException("Could not process password.");
            }
        }

        private String createAccount(String name, String email, String password, boolean acceptedLocalStorage) {
            if (name.isBlank()) throw new IllegalArgumentException("Please enter your full name.");
            if (email.isBlank()) throw new IllegalArgumentException("Please enter your email address.");
            if (!email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))
                throw new IllegalArgumentException("Please enter a valid email address.");
            if (password.length() < 8)
                throw new IllegalArgumentException("Password must be at least 8 characters.");
            if (!acceptedLocalStorage)
                throw new IllegalArgumentException("Please confirm that you understand your data is stored locally.");

            String normalized = email.toLowerCase(Locale.ROOT);
            for (String line : readUsers()) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 5 && "U".equals(parts[0])
                        && parts[1].equalsIgnoreCase(normalized))
                    throw new IllegalArgumentException("That email address is already registered.");
            }

            byte[] bytes = new byte[16];
            new SecureRandom().nextBytes(bytes);
            String salt = Base64.getEncoder().encodeToString(bytes);
            String hash = hashPassword(password, salt);
            String recoveryCode = generateRecoveryCode();
            byte[] recoveryBytes = new byte[16];
            new SecureRandom().nextBytes(recoveryBytes);
            String recoverySalt = Base64.getEncoder().encodeToString(recoveryBytes);
            String recoveryHash = hashPassword(recoveryCode, recoverySalt);
            String record = "U|" + normalized + "|" + clean(name) + "|" + salt + "|" + hash
                    + "|" + recoverySalt + "|" + recoveryHash;
            try {
                Path file = usersFile();
                if (file.getParent() != null) Files.createDirectories(file.getParent());
                String existing = readUsersText();
                if (!existing.isEmpty() && !existing.endsWith("\n"))
                    existing += System.lineSeparator();
                Files.write(file, (existing + record + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not save the local account.");
            }
            return recoveryCode;
        }

        private String ensureRecoveryCode(String identifier) throws IOException {
            Path file = usersFile();
            if (!Files.exists(file))
                throw new IOException("The local account record could not be found.");
            List<String> users = new java.util.ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            for (int i = 0; i < users.size(); i++) {
                String[] parts = users.get(i).split("\\|", -1);
                if (parts.length < 5 || !"U".equals(parts[0])
                        || !parts[1].equalsIgnoreCase(identifier))
                    continue;
                if (parts.length >= 7) return null;

                String recoveryCode = generateRecoveryCode();
                byte[] bytes = new byte[16];
                new SecureRandom().nextBytes(bytes);
                String recoverySalt = Base64.getEncoder().encodeToString(bytes);
                String recoveryHash = hashPassword(recoveryCode, recoverySalt);
                users.set(i, String.join("|", parts[0], parts[1], parts[2], parts[3], parts[4],
                        recoverySalt, recoveryHash));
                Files.write(file, users, StandardCharsets.UTF_8);
                return recoveryCode;
            }
            throw new IOException("The local account record could not be found.");
        }

        private void resetPassword(
                String identifier, String recoveryCode, String newPassword, String confirmPassword) {
            if (identifier.isBlank() || recoveryCode.isBlank())
                throw new IllegalArgumentException("Enter your email or username and recovery code.");
            if (newPassword.length() < 8)
                throw new IllegalArgumentException("Password must be at least 8 characters.");
            if (!newPassword.equals(confirmPassword))
                throw new IllegalArgumentException("The passwords do not match.");

            Path file = usersFile();
            if (!Files.exists(file)) throw invalidRecoveryCode();
            List<String> users;
            try {
                users = new java.util.ArrayList<>(Files.readAllLines(file, StandardCharsets.UTF_8));
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not read local accounts.");
            }

            for (int i = 0; i < users.size(); i++) {
                String[] parts = users.get(i).split("\\|", -1);
                if (parts.length < 7 || !"U".equals(parts[0])
                        || !parts[1].equalsIgnoreCase(identifier))
                    continue;
                String actualHash = hashPassword(recoveryCode, parts[5]);
                if (!MessageDigest.isEqual(
                        actualHash.getBytes(StandardCharsets.UTF_8),
                        parts[6].getBytes(StandardCharsets.UTF_8)))
                    throw invalidRecoveryCode();

                byte[] bytes = new byte[16];
                new SecureRandom().nextBytes(bytes);
                parts[3] = Base64.getEncoder().encodeToString(bytes);
                parts[4] = hashPassword(newPassword, parts[3]);
                users.set(i, String.join("|", parts));
                try {
                    Files.write(file, users, StandardCharsets.UTF_8);
                } catch (IOException ex) {
                    throw new IllegalArgumentException("Could not save the new password.");
                }
                return;
            }
            throw invalidRecoveryCode();
        }

        private IllegalArgumentException invalidRecoveryCode() {
            return new IllegalArgumentException(
                    "The email/username or recovery code is incorrect. If this account predates recovery "
                            + "codes, sign in once to create one.");
        }

        private static String generateRecoveryCode() {
            byte[] bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        }

        private User authenticate(String email, String password) {
            if (email.isBlank() || password.isBlank())
                throw new IllegalArgumentException("Please enter your email/username and password.");
            String normalized = email.toLowerCase(Locale.ROOT);
            for (String line : readUsers()) {
                String[] parts = line.split("\\|", -1);
                if (parts.length >= 5 && "U".equals(parts[0])
                        && parts[1].equalsIgnoreCase(normalized)) {
                    if (!MessageDigest.isEqual(
                            hashPassword(password, parts[3]).getBytes(StandardCharsets.UTF_8),
                            parts[4].getBytes(StandardCharsets.UTF_8)))
                        throw new IllegalArgumentException("Incorrect email or password.");
                    return new User(parts[2], parts[1]);
                }
            }
            throw new IllegalArgumentException("Incorrect email or password.");
        }

        private static String clean(String value) {
            return value.replace('|', '/').replace('\n', ' ').replace('\r', ' ');
        }

        private static List<String> readUsers() {
            try {
                Path file = usersFile();
                return Files.exists(file)
                        ? Files.readAllLines(file, StandardCharsets.UTF_8)
                        : List.of();
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not read local accounts.");
            }
        }

        private static String readUsersText() {
            try {
                Path file = usersFile();
                return Files.exists(file)
                        ? Files.readString(file, StandardCharsets.UTF_8)
                        : "";
            } catch (IOException ex) {
                throw new IllegalArgumentException("Could not read local accounts.");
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
            g2.setPaint(new GradientPaint(0, 0, new Color(0x4C9198), 0, height, new Color(0x003842)));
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
