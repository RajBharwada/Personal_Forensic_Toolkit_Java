package com.forensics.tool.ui;

import com.forensics.tool.dao.UserDAO;

import javax.swing.*;
import java.awt.*;

/**
 * Re-enter-your-password prompt used before sensitive actions (accepting a
 * new baseline, deleting a case), so a momentarily unlocked session isn't
 * enough on its own to perform them.
 */
public class AuthPrompt {

    public static boolean confirmPassword(Component parent, UserDAO userDAO, int userId, String actionDescription) {
        JPasswordField passwordField = new JPasswordField();
        Object[] message = {"Re-enter your password to " + actionDescription + ":", passwordField};

        int result = JOptionPane.showConfirmDialog(parent, message, "Confirm identity",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);

        if (result != JOptionPane.OK_OPTION) return false;

        try {
            boolean ok = userDAO.verifyPassword(userId, new String(passwordField.getPassword()));
            if (!ok) {
                JOptionPane.showMessageDialog(parent, "Incorrect password.", "Access denied", JOptionPane.ERROR_MESSAGE);
            }
            return ok;
        } catch (Exception e) {
            JOptionPane.showMessageDialog(parent, "Could not verify password: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}