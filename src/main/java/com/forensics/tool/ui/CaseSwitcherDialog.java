package com.forensics.tool.ui;

import com.forensics.tool.dao.CaseDAO;
import com.forensics.tool.model.Case;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Lets the user switch to a different existing case, start a new one,
 * or permanently delete a case they no longer need.
 */
public class CaseSwitcherDialog extends JDialog {

    private Case selectedCase; // null if user chose "Start New Case" or just closed the dialog
    private boolean startNewRequested = false;

    private final CaseDAO caseDAO = new CaseDAO();
    private final DefaultListModel<Case> listModel = new DefaultListModel<>();
    private final JList<Case> caseList = new JList<>(listModel);

    private final com.forensics.tool.dao.UserDAO userDAO = new com.forensics.tool.dao.UserDAO();
    private final com.forensics.tool.dao.AuditLogDAO auditLogDAO = new com.forensics.tool.dao.AuditLogDAO();
    private final com.forensics.tool.model.User currentUser;

    public CaseSwitcherDialog(Frame owner, List<Case> existingCases, int currentCaseId,
                               com.forensics.tool.model.User currentUser) {
        super(owner, "Switch Case", true);
        this.currentUser = currentUser;
        setSize(520, 420);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        add(new JLabel("Select a case to switch to, or manage existing cases:"), BorderLayout.NORTH);

        existingCases.forEach(listModel::addElement);
        caseList.setCellRenderer((list, value, index, isSelected, hasFocus) -> {
            String marker = value.getCaseId() == currentCaseId ? " (current)" : "";
            JLabel label = new JLabel("<html><b>" + value.getCaseName() + marker + "</b><br>"
                    + "<small>" + value.getFolderPath() + "</small></html>");
            label.setOpaque(true);
            label.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
            if (isSelected) {
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            } else {
                label.setBackground(list.getBackground());
                label.setForeground(list.getForeground());
            }
            return label;
        });
        add(new JScrollPane(caseList), BorderLayout.CENTER);

        JButton switchButton = new JButton("Switch to Selected");
        JButton newButton = new JButton("Start New Case");
        JButton deleteButton = new JButton("Delete Selected");

        switchButton.addActionListener(e -> {
            selectedCase = caseList.getSelectedValue();
            if (selectedCase != null) dispose();
        });

        newButton.addActionListener(e -> {
            startNewRequested = true;
            dispose();
        });

        deleteButton.addActionListener(e -> onDeleteClicked());

        JPanel buttonRow = new JPanel();
        buttonRow.add(deleteButton);
        buttonRow.add(newButton);
        buttonRow.add(switchButton);
        add(buttonRow, BorderLayout.SOUTH);
    }

        private void onDeleteClicked() {
        Case toDelete = caseList.getSelectedValue();
        if (toDelete == null) {
            JOptionPane.showMessageDialog(this, "Select a case first.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Permanently delete \"" + toDelete.getCaseName() + "\"?\n\n"
                        + "This removes its baseline and ALL scan history.\n"
                        + "This cannot be undone.",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE);
        if (confirm != JOptionPane.YES_OPTION) return;

        if (!AuthPrompt.confirmPassword(this, userDAO, currentUser.getUserId(), "delete this case")) {
            return;
        }

        try {
            auditLogDAO.log(currentUser.getUserId(), toDelete.getCaseId(), "DELETE_CASE",
                    "Deleted case: " + toDelete.getCaseName() + " (" + toDelete.getFolderPath() + ")");
            caseDAO.deleteCase(toDelete.getCaseId());
            listModel.removeElement(toDelete);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Could not delete case: " + e.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private int selectedCaseIdIfCurrent(Case c) {
        return c.getCaseId();
    }

    public Case getSelectedCase() {
        return selectedCase;
    }

    public boolean isStartNewRequested() {
        return startNewRequested;
    }
}