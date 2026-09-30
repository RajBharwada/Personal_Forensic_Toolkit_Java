package com.forensics.tool;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.dao.DatabaseManager;
import com.forensics.tool.model.Case;
import com.forensics.tool.model.User;
import com.forensics.tool.ui.LoginDialog;
import com.forensics.tool.ui.MainFrame;
import com.forensics.tool.ui.StartupChooserDialog;
import com.forensics.tool.ui.ThemeManager;

import javax.swing.*;
import java.util.List;

public class App {

    public static void main(String[] args) throws Exception {
        DatabaseManager.initSchema();

        SwingUtilities.invokeLater(() -> {
            ThemeManager.applyLight();

            JFrame loginOwner = new JFrame();
            LoginDialog loginDialog = new LoginDialog(loginOwner);
            loginDialog.setVisible(true); // blocks until login/register succeeds, or Quit
            loginOwner.dispose();

            User currentUser = loginDialog.getLoggedInUser();
            if (currentUser == null) {
                return;
            }

            MainFrame frame = new MainFrame(currentUser);

            try {
                List<Case> myCases = new CaseDAO().listCasesForUser(currentUser.getUserId());
                if (!myCases.isEmpty()) {
                    StartupChooserDialog chooser = new StartupChooserDialog(frame, myCases);
                    chooser.setVisible(true);

                    Case chosen = chooser.getSelectedCase();
                    if (chosen != null) {
                        frame.loadCase(chosen);
                    }
                }
            } catch (Exception e) {
                System.err.println("Could not check for existing cases: " + e.getMessage());
            }

            frame.setVisible(true);
        });
    }
}