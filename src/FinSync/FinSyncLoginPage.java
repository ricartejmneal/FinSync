package FinSync;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class FinSyncLoginPage extends JPanel {
    interface LoginHandler {
        void login(String email, String password, boolean remember);
    }

    private final JLabel subtitle;
    private final JTextField email;

    FinSyncLoginPage(
            LoginHandler onLogin,
            Runnable onCreateAccount,
            Runnable onForgotPassword,
            String rememberedEmail) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setOpaque(false);

        JLabel title = FinSyncAuth.label("Welcome back", Font.BOLD, 30, FinSyncAuth.TEXT);
        title.setAlignmentX(0f);
        add(title);
        add(Box.createVerticalStrut(5));

        subtitle = FinSyncAuth.label("Sign in to your FinSync account.", Font.PLAIN, 13, FinSyncAuth.MUTED);
        subtitle.setAlignmentX(0f);
        add(subtitle);
        add(Box.createVerticalStrut(32));

        email = FinSyncAuth.authField("you@example.com or username");
        JPasswordField password = FinSyncAuth.authPasswordField("Enter your password");
        email.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        password.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        email.setText(rememberedEmail);

        add(FinSyncAuth.formLabel("Email or username"));
        add(Box.createVerticalStrut(8));
        add(email);
        add(Box.createVerticalStrut(16));
        add(FinSyncAuth.formLabel("Password"));
        add(Box.createVerticalStrut(8));
        add(password);
        add(Box.createVerticalStrut(12));

        JCheckBox remember = new JCheckBox("Remember sign-in", !rememberedEmail.isEmpty());
        remember.setOpaque(false);
        remember.setFont(FinSyncAuth.font(Font.PLAIN, 12));
        remember.setForeground(FinSyncAuth.MUTED);
        remember.setBorder(new EmptyBorder(0, 0, 0, 0));
        remember.setFocusPainted(false);

        JPanel options = new JPanel(new BorderLayout());
        options.setOpaque(false);
        options.setAlignmentX(0f);
        options.add(remember, BorderLayout.WEST);
        options.add(FinSyncAuth.linkButton("Password help", onForgotPassword), BorderLayout.EAST);
        add(options);
        add(Box.createVerticalStrut(20));

        JButton login = FinSyncAuth.primaryButton("Sign in");
        login.setAlignmentX(0f);
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        Runnable submit = () -> onLogin.login(
                email.getText().trim(), new String(password.getPassword()), remember.isSelected());
        login.addActionListener(e -> submit.run());
        password.addActionListener(e -> submit.run());
        add(login);
        add(Box.createVerticalStrut(20));

        JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        switchRow.setOpaque(false);
        switchRow.setAlignmentX(0f);
        switchRow.add(FinSyncAuth.label("New to FinSync? ", Font.PLAIN, 12, FinSyncAuth.MUTED));
        switchRow.add(FinSyncAuth.linkButton("Create an account", onCreateAccount));
        add(switchRow);
    }

    void showAccountCreated(String accountEmail) {
        subtitle.setText("Account created. You can now sign in.");
        email.setText(accountEmail);
    }
}
