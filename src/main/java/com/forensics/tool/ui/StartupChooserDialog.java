package com.forensics.tool.ui;

import com.forensics.tool.model.Case;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Shown once at startup if any cases already exist. Lets the user reopen
 * a previous case (and its baseline/history stay untouched) or skip
 * straight to setting up a new one.
 */
public class StartupChooserDialog extends JDialog {

    private Case selectedCase; // null if the user chose "Start New Case"

    public StartupChooserDialog(Frame owner, List<Case> existingCases) {
        super(owner, "Welcome back", true);
        setSize(500, 400);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));
        ((JPanel) getContentPane()).setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        JLabel heading = new JLabel("Reopen a previous case, or start a new one:");
        add(heading, BorderLayout.NORTH);

        DefaultListModel<Case> listModel = new DefaultListModel<>();
        existingCases.forEach(listModel::addElement);

        JList<Case> caseList = new JList<>(listModel);
        caseList.setCellRenderer((list, value, index, isSelected, hasFocus) -> {
            JLabel label = new JLabel("<html><b>" + value.getCaseName() + "</b><br>"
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
        caseList.setSelectedIndex(0);
        add(new JScrollPane(caseList), BorderLayout.CENTER);

        JButton openButton = new JButton("Open Selected Case");
        JButton newButton = new JButton("Start New Case");

        openButton.addActionListener(e -> {
            selectedCase = caseList.getSelectedValue();
            dispose();
        });
        newButton.addActionListener(e -> {
            selectedCase = null;
            dispose();
        });

        JPanel buttonRow = new JPanel();
        buttonRow.add(newButton);
        buttonRow.add(openButton);
        add(buttonRow, BorderLayout.SOUTH);
    }

    /** @return the case the user chose to reopen, or null if they chose to start a new one */
    public Case getSelectedCase() {
        return selectedCase;
    }
}