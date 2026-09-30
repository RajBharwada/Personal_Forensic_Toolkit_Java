package com.forensics.tool.ui;

import com.forensics.tool.dao.UserDAO;
import com.forensics.tool.model.User;

import javax.swing.*;
import java.awt.*;

public class LoginDialog extends JDialog {

    private final UserDAO userDAO = new UserDAO();
    private User loggedInUser;

    private final JTextField usernameField = new JTextField(16);
    private final JPasswordField passwordField = new JPasswordField(16);
    private final JLabel statusLabel = new JLabel(" ");

    public LoginDialog(Frame owner) {
        super(owner, "Sign In", true);
        setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        setResizable(false);

        JPanel content = new JPanel(new BorderLayout(0, 16));
        content.setBorder(BorderFactory.createEmptyBorder(24, 28, 20, 28));
        setContentPane(content);

        JLabel heading = new JLabel("Forensic Toolkit");
        heading.setFont(heading.getFont().deriveFont(Font.BOLD, 19f));
        heading.setHorizontalAlignment(SwingConstants.CENTER);

        JLabel subheading = new JLabel("Sign in or create an account to continue");
        subheading.setHorizontalAlignment(SwingConstants.CENTER);
        subheading.setForeground(new Color(120, 120, 120));

        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);
        subheading.setAlignmentX(Component.CENTER_ALIGNMENT);
        headerPanel.add(heading);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(subheading);
        content.add(headerPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 0, 6, 0);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;

        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        formPanel.add(new JLabel("Username"), gbc);
        gbc.gridy = 1;
        formPanel.add(usernameField, gbc);

        gbc.gridy = 2;
        formPanel.add(new JLabel("Password"), gbc);
        gbc.gridy = 3;
        formPanel.add(passwordField, gbc);

        gbc.gridy = 4;
        statusLabel.setForeground(new Color(200, 60, 60));
        formPanel.add(statusLabel, gbc);

        content.add(formPanel, BorderLayout.CENTER);

        JButton loginButton = new JButton("Log In");
        JButton registerButton = new JButton("Create Account");
        JButton quitButton = new JButton("Quit");

        loginButton.putClientProperty("JButton.buttonType", "roundRect");
        loginButton.setDefaultCapable(true);
        getRootPane().setDefaultButton(loginButton);

        loginButton.addActionListener(e -> attemptLogin());
        registerButton.addActionListener(e -> attemptRegister());
        quitButton.addActionListener(e -> System.exit(0));

        JPanel mainButtons = new JPanel(new GridLayout(1, 2, 10, 0));
        mainButtons.add(registerButton);
        mainButtons.add(loginButton);

        JPanel southPanel = new JPanel();
        southPanel.setLayout(new BoxLayout(southPanel, BoxLayout.Y_AXIS));
        mainButtons.setAlignmentX(Component.CENTER_ALIGNMENT);
        southPanel.add(mainButtons);
        southPanel.add(Box.createVerticalStrut(10));

        JPanel quitRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        quitRow.add(quitButton);
        southPanel.add(quitRow);

        content.add(southPanel, BorderLayout.SOUTH);

        pack();
        setMinimumSize(new Dimension(360, getHeight()));
        setLocationRelativeTo(owner);
    }

    private void attemptLogin() {
        try {
            User user = userDAO.login(usernameField.getText(), new String(passwordField.getPassword()));
            if (user == null) {
                statusLabel.setText("Invalid username or password.");
                return;
            }
            loggedInUser = user;
            dispose();
        } catch (Exception e) {
            statusLabel.setText("Error: " + e.getMessage());
        }
    }

    private void attemptRegister() {
        String username = usernameField.getText().trim();
        String password = new String(passwordField.getPassword());

        if (username.isBlank() || password.isBlank()) {
            statusLabel.setText("Enter a username and password first.");
            return;
        }
        try {
            if (userDAO.usernameExists(username)) {
                statusLabel.setText("That username is already taken.");
                return;
            }
            loggedInUser = userDAO.register(username, password);
            dispose();
        } catch (Exception e) {
            statusLabel.setText("Error: " + e.getMessage());
        }
    }

    public User getLoggedInUser() {
        return loggedInUser;
    }
}