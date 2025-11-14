import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumn;
import javax.swing.table.TableRowSorter;
import javax.swing.Timer;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.geom.Arc2D; // Import for Pie Chart
import java.io.*;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.Collections;
import java.util.Arrays;
import java.util.List;
import java.util.Properties; // NEW: For settings
import java.util.Calendar; // For Financial Advisor
import java.util.HashSet; // For Financial Advisor

// REMOVED: Apache POI (Excel) library imports. They are not built into Java.

public class DailyExpenseCalculator extends JFrame {

    //<editor-fold desc="UI Components">
    private JTextField amountField;
    private JTextField descriptionField;
    private JTextField budgetField;
    private JTextField searchField;
    private JComboBox<String> categoryBox;
    private JTable expenseTable;
    private DefaultTableModel tableModel;
    private JLabel totalLabel;
    private JLabel spentLabel;
    private JLabel remainingLabel;
    private JProgressBar budgetBar;
    private TableRowSorter<DefaultTableModel> sorter;
    private PieChartPanel pieChartPanel;
    private JPanel bottomPanel;
    //</editor-fold>

    //<editor-fold desc="Data Members">
    private ArrayList<Expense> expenseList;
    private double totalExpenses;
    private double monthlyBudget;
    private final String DATA_FILE = "expenses.txt";
    private final String SETTINGS_FILE = "app.properties";
    private Properties appSettings;
    private final String[] CATEGORIES = {"Food", "Transportation", "Entertainment", "Shopping", "Bills", "Healthcare", "Education", "Miscellaneous"};
    //</editor-fold>
    
    //<editor-fold desc="Color Constants">
    private final Color COLOR_BUDGET_RED = new Color(210, 40, 40);
    private final Color COLOR_BUDGET_ORANGE = new Color(240, 150, 0);
    private final Color COLOR_BUDGET_GREEN = new Color(0, 150, 0);
    private final Color COLOR_LABEL_GREEN = new Color(0, 128, 0);
    //</editor-fold>

    public DailyExpenseCalculator() {
        expenseList = new ArrayList<>();
        totalExpenses = 0.0;
        monthlyBudget = 0.0;
        
        loadSettings();
        
        initializeGUI();
        loadData();
        recalculateTotals(); // MODIFIED: Recalculate totals AFTER loading
        updateAllUI(); // This will now correctly update the pie chart
    }

    //<editor-fold desc="GUI Initialization">
    private void initializeGUI() {
        setTitle("Daily Expense Calculator");
        setSize(1200, 700);
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(createBudgetPanel(), BorderLayout.NORTH);
        add(createMainPanel(), BorderLayout.CENTER);
        
        bottomPanel = createBottomPanel();
        add(bottomPanel, BorderLayout.SOUTH);

        // Pie chart is created with initial (empty) data
        pieChartPanel = new PieChartPanel(this, getCategoryTotals(), totalExpenses, monthlyBudget);
        add(pieChartPanel, BorderLayout.EAST);

        addGlobalKeyListeners();
    }

    private JPanel createBudgetPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Monthly Budget"),
                BorderFactory.createEmptyBorder(5, 10, 10, 10)
        ));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // Row 1: Set Budget
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Set Budget (₹):"), gbc);

        gbc.gridx = 1; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        budgetField = new JTextField(10);
        budgetField.addActionListener(new SetBudgetListener());
        panel.add(budgetField, gbc);

        gbc.gridx = 2; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        JButton setBudgetBtn = createStyledButton("Set Budget"); // MODIFIED: Icon removed
        setBudgetBtn.addActionListener(new SetBudgetListener());
        panel.add(setBudgetBtn, gbc);

        // Row 2: Stats
        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        spentLabel = new JLabel("Spent: ₹0.00");
        spentLabel.setFont(spentLabel.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(spentLabel, gbc);

        gbc.gridx = 1; gbc.gridy = 1; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        remainingLabel = new JLabel("Remaining: ₹0.00");
        remainingLabel.setFont(remainingLabel.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(remainingLabel, gbc);

        // Row 3: Progress Bar
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 3; gbc.fill = GridBagConstraints.HORIZONTAL;
        budgetBar = new JProgressBar(0, 100);
        budgetBar.setStringPainted(true);
        budgetBar.setFont(budgetBar.getFont().deriveFont(Font.BOLD, 14f));
        panel.add(budgetBar, gbc);

        return panel;
    }

    private JPanel createMainPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout(0, 5));
        JPanel topPanel = new JPanel(new BorderLayout());
        
        JPanel inputPanel = new JPanel(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Add New Expense"),
                BorderFactory.createEmptyBorder(5, 5, 5, 5)
        ));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 5, 4, 5);
        gbc.anchor = GridBagConstraints.WEST;

        // Row 1
        gbc.gridx = 0; gbc.gridy = 0;
        inputPanel.add(new JLabel("Amount (₹):"), gbc);
        
        gbc.gridx = 1; gbc.gridy = 0;
        amountField = new JTextField(8);
        inputPanel.add(amountField, gbc);

        gbc.gridx = 2; gbc.gridy = 0; gbc.insets = new Insets(4, 15, 4, 5);
        inputPanel.add(new JLabel("Category:"), gbc);
        gbc.insets = new Insets(4, 5, 4, 5);

        gbc.gridx = 3; gbc.gridy = 0;
        categoryBox = new JComboBox<>(CATEGORIES);
        inputPanel.add(categoryBox, gbc);

        // Row 2
        gbc.gridx = 0; gbc.gridy = 1;
        inputPanel.add(new JLabel("Description:"), gbc);

        gbc.gridx = 1; gbc.gridy = 1; gbc.gridwidth = 3; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
        descriptionField = new JTextField(12);
        descriptionField.addActionListener(new AddExpenseListener());
        inputPanel.add(descriptionField, gbc);
        
        gbc.gridwidth = 1; gbc.fill = GridBagConstraints.NONE; gbc.weightx = 0;

        // Add button to the end
        gbc.gridx = 4; gbc.gridy = 0; gbc.gridheight = 2;
        gbc.anchor = GridBagConstraints.EAST;
        JButton addBtn = createStyledButton("Add Expense"); // MODIFIED: Icon removed
        addBtn.addActionListener(new AddExpenseListener());
        inputPanel.add(addBtn, gbc);
        gbc.gridheight = 1;

        SwingUtilities.invokeLater(() -> getRootPane().setDefaultButton(addBtn));

        topPanel.add(inputPanel, BorderLayout.NORTH);
        
        JPanel searchPanel = new JPanel(new GridBagLayout());
        searchPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 5, 5));
        
        GridBagConstraints gbcSearch = new GridBagConstraints();
        gbcSearch.insets = new Insets(0, 5, 0, 5);
        gbcSearch.anchor = GridBagConstraints.WEST;
        
        gbcSearch.gridx = 0; gbcSearch.gridy = 0;
        searchPanel.add(new JLabel("Search Description (F3 or Ctrl+F):"), gbcSearch);
        
        gbcSearch.gridx = 1; gbcSearch.gridy = 0; gbcSearch.fill = GridBagConstraints.HORIZONTAL; gbcSearch.weightx = 1.0;
        searchField = new JTextField(30);
        searchPanel.add(searchField, gbcSearch);
        
        topPanel.add(searchPanel, BorderLayout.SOUTH);
        
        mainPanel.add(topPanel, BorderLayout.NORTH);
        String[] columnNames = {"Date", "Category", "Amount (₹)", "Description"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return true; // MODIFIED: Allow all columns to be editable
            }

            @Override
            public void setValueAt(Object aValue, int row, int column) {
                int modelRow = expenseTable.convertRowIndexToModel(row);
                Expense expense = expenseList.get(modelRow);
                double oldAmount = expense.getAmount();

                try {
                    switch (column) {
                        case 0: // MODIFIED: Handle Date editing
                            String newDateStr = (String) aValue;
                            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
                            sdf.setLenient(false); // Strict parsing
                            try {
                                Date d = sdf.parse(newDateStr);
                                expense.setDate(sdf.format(d));
                                super.setValueAt(sdf.format(d), row, column);
                            } catch (ParseException e) {
                                showMessage("Invalid date format. Please use dd/MM/yyyy", "Error", JOptionPane.ERROR_MESSAGE);
                                // Revert cell value
                                super.setValueAt(expense.getDate(), row, column);
                            }
                            break;
                        case 1:
                            expense.setCategory((String) aValue);
                            super.setValueAt(aValue, row, column);
                            break;
                        case 2:
                            String amountStr = ((String) aValue).replace("₹", "").trim();
                            double newAmount = Double.parseDouble(amountStr);
                            if (newAmount <= 0) {
                                showMessage("Amount must be > 0.", "Invalid", JOptionPane.ERROR_MESSAGE);
                                return;
                            }
                            expense.setAmount(newAmount);
                            totalExpenses = totalExpenses - oldAmount + newAmount;
                            super.setValueAt("₹" + String.format("%.2f", newAmount), row, column);
                            break;
                        case 3:
                            expense.setDescription((String) aValue);
                            super.setValueAt(aValue, row, column);
                            break;
                    }
                    updateStatsUI();
                    refreshPieChart();
                    saveData();
                } catch (NumberFormatException e) {
                    showMessage("Invalid amount. Please enter a number.", "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        expenseTable = new JTable(tableModel);
        expenseTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        sorter = new TableRowSorter<>(tableModel);
        expenseTable.setRowSorter(sorter);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterTable(); }
            public void removeUpdate(DocumentEvent e) { filterTable(); }
            public void changedUpdate(DocumentEvent e) { filterTable(); }
            private void filterTable() {
                String text = searchField.getText();
                sorter.setRowFilter(text.trim().isEmpty() ? null : RowFilter.regexFilter("(?i)" + text, 3));
            }
        });
        TableColumn categoryColumn = expenseTable.getColumnModel().getColumn(1);
        categoryColumn.setCellEditor(new DefaultCellEditor(new JComboBox<>(CATEGORIES)));
        expenseTable.setFont(UIManager.getFont("Table.font"));
        expenseTable.setRowHeight(28);
        addTableListeners();
        JScrollPane scrollPane = new JScrollPane(expenseTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(0, 10, 10, 10));
        mainPanel.add(scrollPane, BorderLayout.CENTER);
        return mainPanel;
    }

    private JPanel createBottomPanel() {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.X_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        totalLabel = new JLabel("Total Expenses: ₹0.00");
        totalLabel.setFont(UIManager.getFont("Label.font").deriveFont(Font.BOLD, 16f));
        totalLabel.setForeground(COLOR_BUDGET_RED);
        totalLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(totalLabel);
        
        panel.add(Box.createHorizontalGlue());
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 5, 5));
        buttonPanel.setAlignmentX(Component.RIGHT_ALIGNMENT);

        if (Boolean.parseBoolean(appSettings.getProperty("show.button.import", "true"))) {
            JButton importBtn = createStyledButton("Import (CSV)"); // MODIFIED: Text & action
            importBtn.addActionListener(e -> importFromCsv());
            buttonPanel.add(importBtn);
        }

        if (Boolean.parseBoolean(appSettings.getProperty("show.button.export", "true"))) {
            JButton exportBtn = createStyledButton("Export (CSV)"); // MODIFIED: Text
            exportBtn.addActionListener(e -> exportAllToCsv());
            buttonPanel.add(exportBtn);
        }
        
        if (Boolean.parseBoolean(appSettings.getProperty("show.button.delete", "true"))) {
            JButton deleteBtn = createStyledButton("Delete Selected"); // MODIFIED: Icon removed
            deleteBtn.setForeground(Color.RED);
            deleteBtn.setFont(deleteBtn.getFont().deriveFont(Font.BOLD));
            deleteBtn.addActionListener(new DeleteExpenseListener());
            buttonPanel.add(deleteBtn);
        }
        
        if (Boolean.parseBoolean(appSettings.getProperty("show.button.clearall", "true"))) {
            JButton clearBtn = createStyledButton("Clear All"); // MODIFIED: Icon removed
            clearBtn.setForeground(Color.RED);
            clearBtn.setFont(clearBtn.getFont().deriveFont(Font.BOLD));
            clearBtn.addActionListener(new ClearAllListener());
            buttonPanel.add(clearBtn);
        }
        
        if (Boolean.parseBoolean(appSettings.getProperty("show.button.summary", "true"))) {
            JButton summaryBtn = createStyledButton("Show Summary"); // MODIFIED: Icon removed
            summaryBtn.addActionListener(new ShowSummaryListener());
            buttonPanel.add(summaryBtn);
        }
        
        if (Boolean.parseBoolean(appSettings.getProperty("show.button.graph", "true"))) {
            JButton graphBtn = createStyledButton("View Graph"); // MODIFIED: Icon removed
            graphBtn.addActionListener(new ViewGraphListener());
            buttonPanel.add(graphBtn);
        }

        if (Boolean.parseBoolean(appSettings.getProperty("show.button.calculator", "true"))) {
            JButton calculatorBtn = createStyledButton("Calculator"); // MODIFIED: Icon removed
            calculatorBtn.addActionListener(new CalculatorListener());
            buttonPanel.add(calculatorBtn);
        }
        
        if (Boolean.parseBoolean(appSettings.getProperty("show.button.advisor", "true"))) {
            JButton advisorBtn = createStyledButton("Financial Advisor"); // MODIFIED: Icon removed
            advisorBtn.addActionListener(new FinancialAdvisorListener());
            buttonPanel.add(advisorBtn);
        }
        
        JButton settingsBtn = createStyledButton("Settings"); // MODIFIED: Icon removed
        settingsBtn.addActionListener(new SettingsListener());
        buttonPanel.add(settingsBtn);

        panel.add(buttonPanel);
        return panel;
    }
    
    public void rebuildBottomPanel() {
        if (bottomPanel != null) {
            remove(bottomPanel);
        }
        bottomPanel = createBottomPanel();
        add(bottomPanel, BorderLayout.SOUTH);
        revalidate();
        repaint();
    }

    // REMOVED: showImportOptions() dialog

    /**
     * MODIFIED: Simplified createStyledButton to only take text
     */
    private JButton createStyledButton(String text) {
        JButton button = new JButton(text);
        button.setMargin(new Insets(4, 10, 4, 10));
        button.setFocusable(false);
        return button;
    }
    //</editor-fold>

    //<editor-fold desc="Event Listeners and Actions">
    private void addGlobalKeyListeners() {
        JComponent rootPane = this.getRootPane();
        InputMap inputMap = rootPane.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW);
        ActionMap actionMap = rootPane.getActionMap();
        
        int ctrl = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        int shift = InputEvent.SHIFT_DOWN_MASK;

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_I, ctrl), "importAction");
        actionMap.put("importAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { if (Boolean.parseBoolean(appSettings.getProperty("show.button.import", "true"))) importFromCsv(); }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_E, ctrl), "exportAction");
        actionMap.put("exportAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { if (Boolean.parseBoolean(appSettings.getProperty("show.button.export", "true"))) exportAllToCsv(); }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F3, 0), "findAction");
        actionMap.put("findAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { searchField.requestFocusInWindow(); }
        });
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, ctrl), "findAction");
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_N, ctrl), "newAction");
        actionMap.put("newAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { amountField.requestFocusInWindow(); }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_B, ctrl), "budgetAction");
        actionMap.put("budgetAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { budgetField.requestFocusInWindow(); }
        });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_S, ctrl), "saveAction");
        actionMap.put("saveAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { saveData(); }
        });
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_D, ctrl | shift), "clearAllAction");
        actionMap.put("clearAllAction", new AbstractAction() {
            public void actionPerformed(ActionEvent e) { if (Boolean.parseBoolean(appSettings.getProperty("show.button.clearall", "true"))) clearAllExpenses(); }
        });
    }

    private void addTableListeners() {
        InputMap inputMap = expenseTable.getInputMap(JComponent.WHEN_FOCUSED);
        ActionMap actionMap = expenseTable.getActionMap();
        int ctrl = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_A, ctrl), "selectAll");
        actionMap.put("selectAll", new AbstractAction() { public void actionPerformed(ActionEvent e) { expenseTable.selectAll(); } });
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_C, ctrl), "copy");
        actionMap.put("copy", new AbstractAction() { public void actionPerformed(ActionEvent e) { copySelectedRowsToClipboard(); } });

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_X, ctrl), "cut");
        actionMap.put("cut", new AbstractAction() { public void actionPerformed(ActionEvent e) {
            copySelectedRowsToClipboard();
            if (Boolean.parseBoolean(appSettings.getProperty("show.button.delete", "true"))) deleteExpense();
        }});

        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_V, ctrl), "paste");
        actionMap.put("paste", new AbstractAction() { public void actionPerformed(ActionEvent e) { pasteRowsFromClipboard(); } });
        
        inputMap.put(KeyStroke.getKeyStroke(KeyEvent.VK_D, ctrl), "duplicate");
        actionMap.put("duplicate", new AbstractAction() { public void actionPerformed(ActionEvent e) { duplicateSelectedRows(); } });
        
        expenseTable.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE) { 
                    if (Boolean.parseBoolean(appSettings.getProperty("show.button.delete", "true"))) deleteExpense();
                }
            }
        });
        
        JPopupMenu contextMenu = new JPopupMenu();
        JMenuItem deleteItem = new JMenuItem("Delete Selected (Del)");
        deleteItem.addActionListener(e -> deleteExpense());
        contextMenu.add(deleteItem);
        JMenuItem duplicateItem = new JMenuItem("Duplicate Selected (Ctrl+D)");
        duplicateItem.addActionListener(e -> duplicateSelectedRows());
        contextMenu.add(duplicateItem);
        contextMenu.addSeparator();
        JMenuItem exportSelectedItemCsv = new JMenuItem("Export Selected to CSV...");
        exportSelectedItemCsv.addActionListener(e -> exportSelectedToCsv());
        contextMenu.add(exportSelectedItemCsv);
        
        contextMenu.addPopupMenuListener(new javax.swing.event.PopupMenuListener() {
            public void popupMenuWillBecomeVisible(javax.swing.event.PopupMenuEvent e) {
                deleteItem.setVisible(Boolean.parseBoolean(appSettings.getProperty("show.button.delete", "true")));
                exportSelectedItemCsv.setVisible(Boolean.parseBoolean(appSettings.getProperty("show.button.export", "true")));
            }
            public void popupMenuWillBecomeInvisible(javax.swing.event.PopupMenuEvent e) {}
            public void popupMenuCanceled(javax.swing.event.PopupMenuEvent e) {}
        });

        expenseTable.addMouseListener(new MouseAdapter() {
            private void handlePopup(MouseEvent e) {
                if (e.isPopupTrigger()) {
                    int r = expenseTable.rowAtPoint(e.getPoint());
                    if (r >= 0 && r < expenseTable.getRowCount() && !expenseTable.isRowSelected(r)) {
                        expenseTable.setRowSelectionInterval(r, r);
                    }
                    if (expenseTable.getSelectedRowCount() > 0) {
                        contextMenu.show(e.getComponent(), e.getX(), e.getY());
                    }
                }
            }
            public void mouseReleased(MouseEvent e) { handlePopup(e); }
            public void mousePressed(MouseEvent e) { handlePopup(e); }
        });
    }

    private class ViewGraphListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            if (expenseList.isEmpty()) {
                showMessage("No data to graph!", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            String orientation = appSettings.getProperty("graph.orientation", "vertical");
            GraphDialog graphDialog = new GraphDialog(DailyExpenseCalculator.this, expenseList, orientation);
            graphDialog.setVisible(true);
        }
    }

    private class CalculatorListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            CalculatorDialog calculator = new CalculatorDialog(DailyExpenseCalculator.this);
            calculator.setVisible(true);
        }
    }

    private class SetBudgetListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            setBudget();
        }
    }

    private class AddExpenseListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            addExpenseFromFields();
        }
    }

    private class DeleteExpenseListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            deleteExpense();
        }
    }

    private class ClearAllListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            clearAllExpenses();
        }
    }

    private class ShowSummaryListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            showSummary();
        }
    }

    private class FinancialAdvisorListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            showFinancialAdvisor();
        }
    }
    
    private class SettingsListener implements ActionListener {
        @Override
        public void actionPerformed(ActionEvent e) {
            SettingsDialog dialog = new SettingsDialog(DailyExpenseCalculator.this);
            dialog.setVisible(true);
        }
    }
    //</editor-fold>

    //<editor-fold desc="Core Logic Methods">
    
    private void setBudget() {
        try {
            double budget = Double.parseDouble(budgetField.getText().trim());
            if (budget <= 0) { showMessage("Budget must be > 0!", "Error", JOptionPane.ERROR_MESSAGE); return; }
            monthlyBudget = budget;
            budgetField.setText("");
            updateAllUI();
            saveSettings();
            showMessage("Budget set successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (NumberFormatException ex) {
            showMessage("Please enter a valid number!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    private void addExpenseFromFields() {
        try {
            double amount = Double.parseDouble(amountField.getText().trim());
            String category = (String) categoryBox.getSelectedItem();
            String description = descriptionField.getText().trim();
            addExpense(new SimpleDateFormat("dd/MM/yyyy").format(new Date()), category, amount, description);
            clearInputs();
        } catch (NumberFormatException ex) {
            showMessage("Please enter a valid amount!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void addExpense(String date, String category, double amount, String description) {
        String limitStr = appSettings.getProperty("limit." + category);
        if (limitStr != null) {
            try {
                double limit = Double.parseDouble(limitStr);
                double current = getCategoryTotals().getOrDefault(category, 0.0);
                if (current + amount > limit) {
                    showMessage("Cannot add this expense. It would exceed the budget limit of ₹" + String.format("%.2f", limit) + " for " + category + ".\nCurrent spent: ₹" + String.format("%.2f", current), "Budget Exceeded", JOptionPane.ERROR_MESSAGE);
                    return;
                }
            } catch (Exception e) {
                // Ignore invalid limit
            }
        }

        if (amount <= 0) { return; }
        if (description == null || description.trim().isEmpty()) { description = "No description"; }
        expenseList.add(new Expense(date, category, amount, description));
        recalculateTotals();
        updateAllUI();
        saveData();
    }

    private void deleteExpense() {
        int[] selectedViewRows = expenseTable.getSelectedRows();
        if (selectedViewRows.length == 0) { showMessage("Please select expense(s) to delete!", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        int choice = JOptionPane.showConfirmDialog(this, "Delete " + selectedViewRows.length + " expense(s)?", "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (choice == JOptionPane.YES_OPTION) {
            int[] modelRows = Arrays.stream(selectedViewRows).map(expenseTable::convertRowIndexToModel).toArray();
            Arrays.sort(modelRows);
            for (int i = modelRows.length - 1; i >= 0; i--) {
                expenseList.remove(modelRows[i]);
            }
            recalculateTotals();
            updateAllUI();
            saveData();
            showMessage(selectedViewRows.length + " expense(s) deleted!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void duplicateSelectedRows() {
        int[] selectedViewRows = expenseTable.getSelectedRows();
        if (selectedViewRows.length == 0) { showMessage("Please select rows to duplicate.", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        String today = new SimpleDateFormat("dd/MM/yyyy").format(new Date());
        for (int viewRow : selectedViewRows) {
            int modelRow = expenseTable.convertRowIndexToModel(viewRow);
            Expense original = expenseList.get(modelRow);
            addExpense(today, original.getCategory(), original.getAmount(), original.getDescription());
        }
        showMessage(selectedViewRows.length + " row(s) duplicated.", "Success", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void copySelectedRowsToClipboard() {
        int[] selectedRows = expenseTable.getSelectedRows();
        if (selectedRows.length == 0) return;
        StringBuilder sb = new StringBuilder();
        for (int row : selectedRows) {
            sb.append(tableModel.getValueAt(row, 1));
            sb.append("\t");
            sb.append(tableModel.getValueAt(row, 2).toString().replace("₹", "").trim());
            sb.append("\t");
            sb.append(tableModel.getValueAt(row, 3));
            sb.append("\n");
        }
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(new StringSelection(sb.toString()), null);
    }

    private void pasteRowsFromClipboard() {
        try {
            String pastedString = (String) Toolkit.getDefaultToolkit().getSystemClipboard().getData(java.awt.datatransfer.DataFlavor.stringFlavor);
            String[] lines = pastedString.split("\n");
            String today = new SimpleDateFormat("dd/MM/yyyy").format(new Date());
            int count = 0;
            for (String line : lines) {
                if (line.trim().isEmpty()) continue;
                String[] parts = line.split("\t");
                if (parts.length >= 3) {
                    try {
                        addExpense(today, parts[0], Double.parseDouble(parts[1]), parts[2]);
                        count++;
                    } catch (NumberFormatException e) { /* Ignore invalid lines */ }
                }
            }
            if (count > 0) showMessage(count + " expense(s) pasted.", "Success", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception e) {
            showMessage("Could not paste data: " + e.getMessage(), "Paste Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearAllExpenses() {
        if (expenseList.isEmpty()) { showMessage("No expenses to clear!", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        int choice = JOptionPane.showConfirmDialog(this, "This will delete ALL expenses. Are you sure?", "Confirm Clear All", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (choice == JOptionPane.YES_OPTION) {
            expenseList.clear();
            recalculateTotals();
            updateAllUI();
            saveData();
            showMessage("All expenses cleared!", "Success", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    //</editor-fold>

    //<editor-fold desc="File I/O and Data Handling">
    
    private void loadSettings() {
        appSettings = new Properties();
        try (InputStream input = new FileInputStream(SETTINGS_FILE)) {
            appSettings.load(input);
        } catch (IOException ex) {
            // File not found, will use defaults
        }
        this.monthlyBudget = Double.parseDouble(appSettings.getProperty("budget.total", "0.0"));
    }

    public void saveSettings() {
        appSettings.setProperty("budget.total", String.valueOf(this.monthlyBudget));
        try (OutputStream output = new FileOutputStream(SETTINGS_FILE)) {
            appSettings.store(output, "Application Settings");
        } catch (IOException io) {
            showMessage("Error saving settings!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    public Properties getSettings() {
        return appSettings;
    }
    
    public String[] getCategories() {
        return CATEGORIES;
    }

    private void importFromCsv() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Import Expenses from CSV");
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV File (*.csv)", "csv"));
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            String[] options = {"Append", "Replace"};
            int choice = JOptionPane.showOptionDialog(this,
                "Add to current list (Append) or delete current list first (Replace)?",
                "Import Option", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
            if (choice != JOptionPane.CLOSED_OPTION) {
                parseAndLoadCsv(selectedFile, choice == 0);
            }
        }
    }

    // REMOVED: importFromExcel()
    
    private void parseAndLoadCsv(File file, boolean appendData) {
        List<Expense> importedExpenses = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            reader.readLine();
            String line;
            while ((line = reader.readLine()) != null) {
                try {
                    Expense expense = Expense.fromCsvString(line);
                    if (expense != null && expense.getAmount() > 0) importedExpenses.add(expense);
                } catch (Exception e) { /* Ignore malformed lines */ }
            }
        } catch (IOException e) {
            showMessage("Error reading file: " + e.getMessage(), "Import Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (importedExpenses.isEmpty()) {
            showMessage("No valid expenses found in file.", "Import Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        if (!appendData) expenseList.clear();
        expenseList.addAll(importedExpenses);
        recalculateTotals();
        updateAllUI();
        saveData();
        showMessage(importedExpenses.size() + " expenses imported.", "Import Complete", JOptionPane.INFORMATION_MESSAGE);
    }

    // REMOVED: parseAndLoadXlsx()

    // REMOVED: getCellValue()

    private void exportAllToCsv() {
        if (expenseList.isEmpty()) { showMessage("No expenses to export!", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        exportToFile(null);
    }

    private void exportSelectedToCsv() {
        int[] selectedRows = expenseTable.getSelectedRows();
        if (selectedRows.length == 0) { showMessage("No rows selected to export!", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        exportToFile(selectedRows);
    }

    private void exportToFile(int[] rowsToExport) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Save as CSV");
        fileChooser.setSelectedFile(new File("expenses.csv"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        if (fileChooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
            File fileToSave = fileChooser.getSelectedFile();
            if (!fileToSave.getName().toLowerCase().endsWith(".csv")) {
                fileToSave = new File(fileToSave.getParentFile(), fileToSave.getName() + ".csv");
            }
            try (PrintWriter writer = new PrintWriter(fileToSave)) {
                writer.println("Date,Category,Amount,Description");
                if (rowsToExport == null) {
                    expenseList.forEach(expense -> writer.println(expense.toCsvString()));
                } else {
                    Arrays.stream(rowsToExport).mapToObj(viewRow -> expenseList.get(expenseTable.convertRowIndexToModel(viewRow)))
                          .forEach(expense -> writer.println(expense.toCsvString()));
                }
                showMessage("Export successful!", "Success", JOptionPane.INFORMATION_MESSAGE);
            } catch (IOException ex) {
                showMessage("Error exporting data: " + ex.getMessage(), "Export Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void saveData() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(DATA_FILE))) {
            expenseList.forEach(expense -> writer.println(expense.toFileString()));
        } catch (IOException e) {
            showMessage("Error saving data!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void loadData() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;
        try (BufferedReader reader = new BufferedReader(new FileReader(DATA_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                expenseList.add(Expense.fromFileString(line));
            }
        } catch (Exception e) {
            showMessage("Error loading data!", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }
    //</editor-fold>

    //<editor-fold desc="UI Update and Helper Methods">
    private void updateAllUI() {
        loadExpensesIntoTable();
        updateStatsUI();
        refreshPieChart();
    }
    
    private void loadExpensesIntoTable() {
        tableModel.setRowCount(0);
        for (Expense expense : expenseList) {
            tableModel.addRow(new Object[]{ expense.getDate(), expense.getCategory(), "₹" + String.format("%.2f", expense.getAmount()), expense.getDescription() });
        }
    }

    private void updateStatsUI() {
        totalLabel.setText("Total Expenses: ₹" + String.format("%.2f", totalExpenses));
        spentLabel.setText("Spent: ₹" + String.format("%.2f", totalExpenses));
        
        double remaining = monthlyBudget - totalExpenses;
        remainingLabel.setText("Remaining: ₹" + String.format("%.2f", remaining));
        
        // Update budget field text in case it was changed via settings
        budgetField.setText(String.format("%.2f", monthlyBudget));

        if (monthlyBudget > 0) {
            int percent = (int) Math.round((totalExpenses / monthlyBudget) * 100);
            budgetBar.setValue(percent);
            
            if (percent > 100) {
                budgetBar.setForeground(COLOR_BUDGET_RED); 
                remainingLabel.setForeground(COLOR_BUDGET_RED);
                budgetBar.setString(String.format("OVER BUDGET (%d%%)", percent));
            } else if (percent > 90) {
                budgetBar.setForeground(COLOR_BUDGET_ORANGE);
                remainingLabel.setForeground(COLOR_BUDGET_ORANGE);
                budgetBar.setString(percent + "% Used");
            } else {
                budgetBar.setForeground(COLOR_BUDGET_GREEN);
                remainingLabel.setForeground(COLOR_LABEL_GREEN);
                budgetBar.setString(percent + "% Used");
            }
        } else {
            budgetBar.setValue(0);
            budgetBar.setString("Set a budget to track spending");
            budgetBar.setForeground(Color.GRAY);
            remainingLabel.setForeground(UIManager.getColor("Label.foreground"));
        }
    }
    
    private void recalculateTotals() {
        totalExpenses = expenseList.stream().mapToDouble(Expense::getAmount).sum();
    }
    
    private void refreshPieChart() {
        if (pieChartPanel != null) {
            pieChartPanel.setData(getCategoryTotals(), totalExpenses, monthlyBudget);
        }
    }

    private Map<String, Double> getCategoryTotals() {
        Map<String, Double> categoryTotals = new LinkedHashMap<>();
        for (Expense expense : expenseList) {
            categoryTotals.merge(expense.getCategory(), expense.getAmount(), Double::sum);
        }
        return categoryTotals;
    }
    
    private void clearInputs() {
        amountField.setText("");
        descriptionField.setText("");
        categoryBox.setSelectedIndex(0);
        amountField.requestFocus();
    }

    private void showMessage(String message, String title, int type) {
        JOptionPane.showMessageDialog(this, message, title, type);
    }
    
    private void showMessage(Component component, String title, int type) {
        JOptionPane.showMessageDialog(this, component, title, type);
    }
    
    private void showSummary() {
        if (expenseList.isEmpty()) { showMessage("No expenses to summarize!", "Info", JOptionPane.INFORMATION_MESSAGE); return; }
        Map<String, Double> categoryTotals = getCategoryTotals();
        StringBuilder summary = new StringBuilder("EXPENSE SUMMARY\n================\n\n");
        if (monthlyBudget > 0) {
            summary.append(String.format("Budget: ₹%.2f\n", monthlyBudget));
            summary.append(String.format("Spent: ₹%.2f\n", totalExpenses));
            summary.append(String.format("Remaining: ₹%.2f\n", monthlyBudget - totalExpenses));
            summary.append(String.format("Used: %.1f%%\n\n", (totalExpenses / monthlyBudget) * 100));
        }
        summary.append("Category Breakdown:\n");
        for (Map.Entry<String, Double> entry : categoryTotals.entrySet()) {
            summary.append(String.format("%s: ₹%.2f (%.1f%%)\n", entry.getKey(), entry.getValue(), (entry.getValue() / totalExpenses) * 100));
        }
        JTextArea textArea = new JTextArea(summary.toString());
        textArea.setEditable(false);
        textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(400, 300));
        showMessage(scrollPane, "Expense Summary", JOptionPane.INFORMATION_MESSAGE);
    }

    // MODIFIED: Helper to parse date string, returns null on failure
    private Date parseDate(String dateStr) {
        try {
            return new SimpleDateFormat("dd/MM/yyyy").parse(dateStr);
        } catch (ParseException e) {
            return null;
        }
    }
    
    /**
     * MODIFIED: Greatly enhanced financial advisor
     */
    private void showFinancialAdvisor() {
        if (expenseList.isEmpty()) {
            showMessage("Add some expenses first!", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog dialog = new JDialog(this, "Financial Advisor", true);
        dialog.setSize(550, 600); // Made taller
        dialog.setLocationRelativeTo(this);
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(UIManager.getFont("EditorPane.font"));
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setMargin(new Insets(10, 10, 10, 10));
        
        StringBuilder advice = new StringBuilder("FINANCIAL ADVISOR REPORT\n========================\n\n");

        // --- 1. Budget & Projection ---
        advice.append("BUDGET & PROJECTION\n--------------------\n");
        if (monthlyBudget > 0) {
            Calendar cal = Calendar.getInstance();
            int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);
            int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
            double dailyBurnRate = totalExpenses / dayOfMonth;
            double projectedSpending = dailyBurnRate * daysInMonth;

            advice.append(String.format("Current Budget: ₹%.2f\n", monthlyBudget));
            advice.append(String.format("Spent so far (Day %d of %d): ₹%.2f\n", dayOfMonth, daysInMonth, totalExpenses));
            advice.append(String.format("Avg. Daily Spend: ₹%.2f\n", dailyBurnRate));
            advice.append(String.format("Projected Monthly Spend: ₹%.2f\n\n", projectedSpending));
            
            if (projectedSpending > monthlyBudget) {
                advice.append(String.format("⚠️ WARNING: At this rate, you are projected to spend ₹%.2f, which is ₹%.2f over your budget!\n\n",
                    projectedSpending, projectedSpending - monthlyBudget));
            } else {
                advice.append(String.format("✅ GOOD: You are on track to stay ₹%.2f within your budget.\n\n",
                    monthlyBudget - projectedSpending));
            }
        } else {
            advice.append("No monthly budget set. Set one for a better analysis.\n\n");
        }

        // --- 2. Needs vs. Wants ---
        advice.append("NEEDS vs. WANTS BREAKDOWN\n--------------------------\n");
        Set<String> needsCategories = new HashSet<>(Arrays.asList("Food", "Transportation", "Bills", "Healthcare"));
        double needsTotal = 0.0;
        double wantsTotal = 0.0;

        for (Expense ex : expenseList) {
            if (needsCategories.contains(ex.getCategory())) {
                needsTotal += ex.getAmount();
            } else {
                wantsTotal += ex.getAmount();
            }
        }

        if (totalExpenses > 0) {
            double needsPercent = (needsTotal / totalExpenses) * 100;
            double wantsPercent = (wantsTotal / totalExpenses) * 100;
            advice.append(String.format("Needs: ₹%.2f (%.1f%%)\n", needsTotal, needsPercent));
            advice.append(String.format("Wants: ₹%.2f (%.1f%%)\n\n", wantsTotal, wantsPercent));

            if (wantsPercent > 50) {
                advice.append("💡 TIP: Over half your spending is on 'Wants'. Review your 'Shopping', 'Entertainment', and 'Miscellaneous' spending for potential savings.\n\n");
            } else if (wantsPercent > 30) {
                advice.append("💡 TIP: Your spending on 'Wants' is significant. Make sure it aligns with your financial goals.\n\n");
            } else {
                advice.append("✅ GOOD: You have a healthy balance between needs and wants.\n\n");
            }
        }

        // --- 3. Recent Activity ---
        advice.append("RECENT ACTIVITY\n----------------\n");
        Calendar cal7 = Calendar.getInstance();
        cal7.add(Calendar.DAY_OF_YEAR, -7);
        Date sevenDaysAgo = cal7.getTime();
        
        Calendar cal30 = Calendar.getInstance();
        cal30.add(Calendar.DAY_OF_YEAR, -30);
        Date thirtyDaysAgo = cal30.getTime();

        double last7DaysTotal = 0.0;
        double last30DaysTotal = 0.0;
        
        for (Expense ex : expenseList) {
            Date expDate = parseDate(ex.getDate());
            if (expDate != null) {
                if (expDate.after(sevenDaysAgo)) {
                    last7DaysTotal += ex.getAmount();
                }
                if (expDate.after(thirtyDaysAgo)) {
                    last30DaysTotal += ex.getAmount();
                }
            }
        }
        advice.append(String.format("Total spending in last 7 days: ₹%.2f\n", last7DaysTotal));
        advice.append(String.format("Total spending in last 30 days: ₹%.2f\n", last30DaysTotal));

        textArea.setText(advice.toString());
        textArea.setCaretPosition(0); // Scroll to top
        dialog.add(new JScrollPane(textArea));
        dialog.setVisible(true);
    }
    //</editor-fold>
    
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            e.printStackTrace();
        }
        SwingUtilities.invokeLater(() -> new DailyExpenseCalculator().setVisible(true));
    }

    //<editor-fold desc="Inner GUI Classes">
    
    class PieChartPanel extends JPanel {
        private DailyExpenseCalculator parentApp;
        private Map<String, Double> data;
        private double totalExpenses, monthlyBudget;
        private Timer animationTimer;
        private double animationProgress = 0.0;
        private final int ANIMATION_STEPS = 20;
        private final int ANIMATION_DELAY = 15;
        private List<Shape> slices = new ArrayList<>();
        private List<String> sliceCategories = new ArrayList<>();
        private int hoveredIndex = -1;
        
        private final Color[] PIE_COLORS = {
            new Color(255, 99, 132), new Color(54, 162, 235), new Color(255, 206, 86),
            new Color(75, 192, 192), new Color(153, 102, 255), new Color(255, 159, 64),
            new Color(199, 199, 199), new Color(255, 99, 255)
        };
        private final Color REMAINING_COLOR = new Color(144, 238, 144);
        private final Font LABEL_FONT = UIManager.getFont("Label.font").deriveFont(Font.BOLD, 12f);

        public PieChartPanel(DailyExpenseCalculator app, Map<String, Double> d, double t, double b) {
            this.parentApp = app;
            setData(d, t, b);
            setPreferredSize(new Dimension(350, 600));
            setBackground(Color.WHITE);
            
            animationTimer = new Timer(ANIMATION_DELAY, e -> {
                animationProgress += 1.0 / ANIMATION_STEPS;
                if (animationProgress >= 1.0) {
                    animationProgress = 1.0;
                    animationTimer.stop();
                }
                repaint();
            });

            addMouseMotionListener(new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    int oldHover = hoveredIndex;
                    hoveredIndex = -1;
                    if (animationProgress >= 1.0) {
                        for (int i = 0; i < slices.size(); i++) {
                            if (slices.get(i).contains(e.getPoint())) {
                                hoveredIndex = i;
                                break;
                            }
                        }
                    }
                    if (oldHover != hoveredIndex) {
                        setCursor(hoveredIndex != -1 ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
                        repaint();
                    }
                }
            });
            
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (hoveredIndex != -1) {
                        String category = sliceCategories.get(hoveredIndex);
                        if (!category.equals("Remaining")) {
                            showCategoryDetails(category);
                        }
                    }
                }
            });
        }

        public void setData(Map<String, Double> d, double t, double b) {
            this.data = d;
            this.totalExpenses = t;
            this.monthlyBudget = b;
            this.animationProgress = 0.0;
            this.hoveredIndex = -1;
            if (animationTimer != null) {
                animationTimer.start();
            } else {
                this.animationProgress = 1.0;
            }
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            
            int x = 50, y = 50, w = 250, h = 250;
            int centerX = x + w / 2;

            if (animationProgress < (1.0 / ANIMATION_STEPS)) {
                slices.clear();
                sliceCategories.clear();
            }

            if (data == null || data.isEmpty() || totalExpenses == 0) {
                g2.setColor(Color.LIGHT_GRAY);
                g2.fillOval(x, y, w, h);
                g2.setColor(Color.BLACK);
                g2.drawOval(x, y, w, h);
                g2.drawString("No expenses to display!", x + 75, y + h / 2);
                return;
            }

            double totalForChart = Math.max(totalExpenses, monthlyBudget);
            if (totalForChart == 0) totalForChart = totalExpenses;
            if (totalForChart == 0) return;

            double startAngle = 0.0;
            int i = 0;
            
            boolean animationJustFinished = (animationProgress == 1.0 && slices.isEmpty());
            
            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double angle = (entry.getValue() / totalForChart) * 360;
                double animatedAngle = angle * animationProgress;
                
                Shape slice = new Arc2D.Double(x, y, w, h, startAngle, animatedAngle, Arc2D.PIE);
                if (animationJustFinished) {
                    slices.add(new Arc2D.Double(x, y, w, h, startAngle, angle, Arc2D.PIE));
                    sliceCategories.add(entry.getKey());
                }

                g2.setColor(PIE_COLORS[i % PIE_COLORS.length]);
                g2.fill(slice);
                
                startAngle += angle;
                i++;
            }

            if (monthlyBudget > totalExpenses) {
                double remAngle = ((monthlyBudget - totalExpenses) / totalForChart) * 360;
                double animatedRemAngle = remAngle * animationProgress;
                
                Shape slice = new Arc2D.Double(x, y, w, h, startAngle, animatedRemAngle, Arc2D.PIE);
                if (animationJustFinished) {
                    slices.add(new Arc2D.Double(x, y, w, h, startAngle, remAngle, Arc2D.PIE));
                    sliceCategories.add("Remaining");
                }

                g2.setColor(REMAINING_COLOR);
                g2.fill(slice);
            }

            if (hoveredIndex != -1 && animationProgress == 1.0) {
                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3.0f));
                g2.draw(slices.get(hoveredIndex));
            }

            String desc;
            if (monthlyBudget > 0) {
                if (totalExpenses > monthlyBudget) {
                    desc = "Exceeded by ₹" + String.format("%.2f", totalExpenses - monthlyBudget);
                } else {
                    desc = String.format("Spent: ₹%.2f (%.1f%%)", totalExpenses, (totalExpenses / monthlyBudget) * 100);
                }
            } else {
                desc = "Total: ₹" + String.format("%.2f", totalExpenses);
            }
            g2.setFont(UIManager.getFont("Label.font").deriveFont(14f));
            g2.setColor(Color.BLACK);
            g2.drawString(desc, centerX - g2.getFontMetrics().stringWidth(desc) / 2, y + h + 40);

            // <editor-fold desc="Legend Drawing Below Pie">
            int legendX = x - 20;
            int legendY = y + h + 80;
            g2.setFont(LABEL_FONT);
            
            i = 0;
            for (Map.Entry<String, Double> entry : data.entrySet()) {
                double percent = (entry.getValue() / totalExpenses) * 100;
                String legendText = String.format("%s: ₹%.2f (%.1f%%)", entry.getKey(), entry.getValue(), percent);

                g2.setColor(PIE_COLORS[i % PIE_COLORS.length]);
                g2.fillRect(legendX, legendY, 15, 15);
                
                g2.setColor(Color.BLACK); // Default
                String limitStr = parentApp.getSettings().getProperty("limit." + entry.getKey());
                if (limitStr != null) {
                    try {
                        double limit = Double.parseDouble(limitStr);
                        if (entry.getValue() > limit) {
                            g2.setColor(COLOR_BUDGET_RED); // Over budget!
                        }
                    } catch (Exception e) {}
                }

                g2.drawString(legendText, legendX + 20, legendY + 12);
                legendY += 20;
                i++;
            }
            
            if (monthlyBudget > totalExpenses) {
                double remAmount = monthlyBudget - totalExpenses;
                double remPercent = (remAmount / monthlyBudget) * 100;
                String legendText = String.format("Remaining: ₹%.2f (%.1f%%)", remAmount, remPercent);

                g2.setColor(REMAINING_COLOR);
                g2.fillRect(legendX, legendY, 15, 15);
                g2.setColor(Color.BLACK);
                g2.drawString(legendText, legendX + 20, legendY + 12);
            }
            // </editor-fold>
        }
        
        private void showCategoryDetails(String category) {
            JDialog dialog = new JDialog(parentApp, "Expenses for: " + category, true);
            dialog.setSize(400, 500);
            dialog.setLocationRelativeTo(parentApp);
            
            JTextArea textArea = new JTextArea();
            textArea.setEditable(false);
            textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
            textArea.setMargin(new Insets(10, 10, 10, 10));
            
            StringBuilder sb = new StringBuilder();
            sb.append(String.format("All Expenses for '%s'\n======================\n\n", category));
            
            double categoryTotal = 0.0;
            for (Expense ex : parentApp.expenseList) {
                if (ex.getCategory().equals(category)) {
                    sb.append(String.format("%s - ₹%.2f\n  %s\n\n", 
                        ex.getDate(), ex.getAmount(), ex.getDescription()));
                    categoryTotal += ex.getAmount();
                }
            }
            sb.append(String.format("======================\nTotal for %s: ₹%.2f", category, categoryTotal));
            
            textArea.setText(sb.toString());
            textArea.setCaretPosition(0);
            
            dialog.add(new JScrollPane(textArea));
            dialog.setVisible(true);
        }
    }
    
    class CalculatorDialog extends JDialog {
        private final JTextField display;
        private String operator = "";
        private double num1 = 0;
        private boolean startNewNumber = true;

        public CalculatorDialog(JFrame owner) {
            super(owner, "Calculator", true);
            setSize(320, 420);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout(5, 5));
            setResizable(false);

            display = new JTextField("0");
            display.setEditable(false);
            display.setHorizontalAlignment(JTextField.RIGHT);
            display.setFont(UIManager.getFont("TextField.font").deriveFont(Font.BOLD, 34f)); 
            display.setBackground(new Color(240, 240, 240));
            display.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            add(display, BorderLayout.NORTH);

            JPanel buttonPanel = new JPanel(new GridLayout(5, 4, 8, 8));
            buttonPanel.setBackground(new Color(240, 240, 240));
            buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            String[] buttons = {
                "C", "CE", "Del", "/",
                "7", "8", "9", "*",
                "4", "5", "6", "-",
                "1", "2", "3", "+",
                " ", "0", ".", "="
            };

            ActionListener listener = new CalculatorButtonListener();

            for (String text : buttons) {
                if (text.equals(" ")) {
                    buttonPanel.add(new JLabel(""));
                } else {
                    JButton button = new JButton(text);
                    button.setFont(UIManager.getFont("Button.font").deriveFont(Font.BOLD, 18f));
                    button.setFocusable(false);
                    button.addActionListener(listener);
                    
                    if ("/*-+".contains(text)) {
                        button.setBackground(new Color(255, 149, 0));
                        button.setForeground(Color.BLACK);
                    } else if (text.equals("=")) {
                         button.setBackground(new Color(0, 120, 215));
                         button.setForeground(Color.WHITE);
                    } else if ("CCEDel".contains(text)) {
                        button.setBackground(new Color(211, 211, 211));
                    } else {
                        button.setBackground(Color.WHITE);
                    }
                    button.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
                    buttonPanel.add(button);
                }
            }
            add(buttonPanel, BorderLayout.CENTER);

            addKeyListener(new KeyAdapter() {
                @Override
                public void keyTyped(KeyEvent e) {
                    char keyChar = e.getKeyChar();
                    if ("0123456789.".indexOf(keyChar) != -1) handleInput(String.valueOf(keyChar));
                    else if ("+-*/".indexOf(keyChar) != -1) handleOperator(String.valueOf(keyChar));
                    else if (keyChar == KeyEvent.VK_ENTER) handleEquals();
                    else if (keyChar == KeyEvent.VK_BACK_SPACE) handleBackspace();
                    else if (keyChar == KeyEvent.VK_ESCAPE) handleClear("C");
                }
            });
            
            addWindowListener(new WindowAdapter() {
                public void windowOpened(WindowEvent e) {
                    requestFocusInWindow();
                }
            });
            setFocusable(true);
        }
        
        private void handleInput(String command) {
            if (display.getText().equals("Error")) display.setText("");
            if (startNewNumber) {
                display.setText(command.equals(".") ? "0." : command);
                startNewNumber = false;
            } else {
                if (command.equals(".") && display.getText().contains(".")) return;
                display.setText(display.getText() + command);
            }
        }
        
        private void handleOperator(String command) {
            try {
                if (!operator.isEmpty() && !startNewNumber) handleEquals();
                num1 = Double.parseDouble(display.getText());
                operator = command;
                startNewNumber = true;
            } catch (NumberFormatException ex) { display.setText("Error"); startNewNumber = true; }
        }

        private void handleEquals() {
             if (operator.isEmpty() || startNewNumber) return;
            try {
                double num2 = Double.parseDouble(display.getText());
                double result = 0;
                switch (operator) {
                    case "+": result = num1 + num2; break;
                    case "-": result = num1 - num2; break;
                    case "*": result = num1 * num2; break;
                    case "/":
                        if (num2 == 0) { display.setText("Error"); startNewNumber = true; return; }
                        result = num1 / num2; break;
                }
                display.setText(String.valueOf(result));
                operator = "";
                startNewNumber = true;
            } catch (NumberFormatException ex) { display.setText("Error"); startNewNumber = true; }
        }
        
        private void handleBackspace() {
            String text = display.getText();
            if (!text.isEmpty() && !startNewNumber && !text.equals("Error")) {
                display.setText(text.substring(0, text.length() - 1));
                if (display.getText().isEmpty()) { display.setText("0"); startNewNumber = true; }
            }
        }

        private void handleClear(String command) {
            if (command.equals("C")) {
                display.setText("0"); operator = ""; num1 = 0;
            } else {
                display.setText("0");
            }
            startNewNumber = true;
        }

        private class CalculatorButtonListener implements ActionListener {
            public void actionPerformed(ActionEvent e) {
                String command = e.getActionCommand();
                if ("0123456789.".contains(command)) handleInput(command);
                else if ("+-*/".contains(command)) handleOperator(command);
                else if (command.equals("=")) handleEquals();
                else if (command.equals("Del")) handleBackspace();
                else if (command.equals("C") || command.equals("CE")) handleClear(command);
                CalculatorDialog.this.requestFocusInWindow();
            }
        }
    }

    class GraphDialog extends JDialog {
        private JComboBox<String> monthSelector;
        private BarGraphPanel barGraphPanel;
        private ArrayList<Expense> expenses;
        
        public GraphDialog(JFrame owner, ArrayList<Expense> exps, String orientation) {
            super(owner, "Expense Graph", true); this.expenses = exps;
            setSize(800, 600); setLocationRelativeTo(owner); setLayout(new BorderLayout());
            JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT)); topPanel.add(new JLabel("Select View:"));
            monthSelector = new JComboBox<>(); monthSelector.addItem("Overall");
            Set<String> months = new LinkedHashSet<>();
            SimpleDateFormat parser=new SimpleDateFormat("dd/MM/yyyy"), formatter=new SimpleDateFormat("MMMM yyyy");
            for(Expense ex:expenses) try { months.add(formatter.format(parser.parse(ex.getDate()))); } catch (ParseException e) {}
            months.forEach(monthSelector::addItem);
            monthSelector.addActionListener(e -> updateGraph()); topPanel.add(monthSelector); add(topPanel, BorderLayout.NORTH);
            barGraphPanel = new BarGraphPanel(orientation);
            add(barGraphPanel, BorderLayout.CENTER); updateGraph();
        }
        private void updateGraph() {
            String selected = (String) monthSelector.getSelectedItem();
            if (selected.equals("Overall")) barGraphPanel.setData(getCategoryTotals(), "Overall Expense Distribution");
            else barGraphPanel.setData(getMonthlyCategoryTotals(selected), "Expenses for " + selected);
        }
        private Map<String, Double> getMonthlyCategoryTotals(String selMonth) {
            Map<String, Double> totals = new LinkedHashMap<>();
            SimpleDateFormat parser=new SimpleDateFormat("dd/MM/yyyy"), formatter=new SimpleDateFormat("MMMM yyyy");
            for (Expense ex : this.expenses) try { if (formatter.format(parser.parse(ex.getDate())).equals(selMonth)) totals.merge(ex.getCategory(), ex.getAmount(), Double::sum); } catch (ParseException e) {}
            return totals;
        }
        
        class BarGraphPanel extends JPanel {
            private Map<String, Double> data; private String title; 
            private final int PADDING = 50;
            private final int LABEL_PADDING_HORIZ = 100;
            private Timer animationTimer;
            private double animationProgress = 0.0;
            private final int ANIMATION_STEPS = 20;
            private final int ANIMATION_DELAY = 15;
            private String orientation;

            public BarGraphPanel(String orientation) {
                this.orientation = orientation;
                animationTimer = new Timer(ANIMATION_DELAY, e -> {
                    animationProgress += 1.0 / ANIMATION_STEPS;
                    if (animationProgress >= 1.0) {
                        animationProgress = 1.0;
                        animationTimer.stop();
                    }
                    repaint();
                });
            }

            public void setData(Map<String, Double> d, String t) {
                data = d;
                title = t;
                animationProgress = 0.0;
                if (animationTimer != null) {
                    animationTimer.start();
                } else {
                    animationProgress = 1.0;
                }
                repaint();
            }

            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (data == null || data.isEmpty()) { g.drawString("No data to display.", getWidth()/2 - 50, getHeight()/2); return; }
                Graphics2D g2=(Graphics2D)g; g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                
                g2.setFont(UIManager.getFont("Label.font").deriveFont(Font.BOLD, 16f));
                FontMetrics titleMetrics = g2.getFontMetrics();
                g2.drawString(title, (getWidth() - titleMetrics.stringWidth(title))/2, PADDING-20);
                
                if (orientation.equals("vertical")) {
                    paintVertical(g2);
                } else {
                    paintHorizontal(g2);
                }
            }
            
            private void paintVertical(Graphics2D g2) {
                int graphWidth=getWidth()-2*PADDING, graphHeight=getHeight()-2*PADDING;
                g2.drawLine(PADDING,getHeight()-PADDING,PADDING,PADDING); // Y-Axis
                g2.drawLine(PADDING,getHeight()-PADDING,getWidth()-PADDING,getHeight()-PADDING); // X-Axis
                
                double maxVal = Collections.max(data.values());
                double step = maxVal / 5.0;
                g2.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 10f));
                FontMetrics metrics = g2.getFontMetrics();
                for (int k = 0; k <= 5; k++) {
                    double val = k * step;
                    int yPos = getHeight() - PADDING - (int)((val / maxVal) * (graphHeight - 20));
                    g2.drawLine(PADDING - 5, yPos, PADDING, yPos); // Tick
                    String tick = String.format("₹%.0f", val);
                    g2.drawString(tick, PADDING - 10 - metrics.stringWidth(tick), yPos + 5);
                    g2.setColor(Color.LIGHT_GRAY);
                    g2.drawLine(PADDING, yPos, getWidth() - PADDING, yPos);
                    g2.setColor(Color.BLACK);
                }
                
                Color[] c = {new Color(255,99,132),new Color(54,162,235),new Color(255,206,86),new Color(75,192,192),new Color(153,102,255),new Color(255,159,64)};
                int barWidth = graphWidth / (data.size()*2); int gap = barWidth; int x = PADDING + gap/2; int i=0;
                
                g2.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 12f));
                metrics = g2.getFontMetrics(); // Update metrics
                
                for (Map.Entry<String, Double> entry : data.entrySet()) {
                    int barH_final = (int)((entry.getValue()/maxVal)* (graphHeight - 20));
                    int barH_animated = (int)(barH_final * animationProgress);
                    
                    int y = getHeight() - PADDING - barH_animated;
                    
                    g2.setColor(c[i%c.length]);
                    g2.fillRect(x, y, barWidth, barH_animated);
                    g2.setColor(Color.BLACK);
                    
                    String valStr=String.format("₹%.0f",entry.getValue());
                    g2.drawString(valStr, x+(barWidth-metrics.stringWidth(valStr))/2, y-5);
                    g2.drawString(entry.getKey(), x+(barWidth-metrics.stringWidth(entry.getKey()))/2, getHeight()-PADDING+15);
                    
                    x+=(barWidth+gap);
                    i++;
                }
            }
            
            private void paintHorizontal(Graphics2D g2) {
                int graphWidth=getWidth()-PADDING-LABEL_PADDING_HORIZ, graphHeight=getHeight()-2*PADDING;
                
                g2.drawLine(LABEL_PADDING_HORIZ, getHeight() - PADDING, LABEL_PADDING_HORIZ, PADDING); // Y-axis
                g2.drawLine(LABEL_PADDING_HORIZ, getHeight() - PADDING, getWidth() - PADDING, getHeight() - PADDING); // X-axis

                double maxVal = Collections.max(data.values());
                double step = maxVal / 5.0;
                int tickInterval = (graphWidth - 20) / 5;
                g2.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 10f));
                FontMetrics metrics = g2.getFontMetrics();
                for (int k = 0; k <= 5; k++) {
                    int xPos = LABEL_PADDING_HORIZ + k * tickInterval;
                    g2.drawLine(xPos, getHeight() - PADDING, xPos, getHeight() - PADDING + 5); // Tick
                    String tick = String.format("₹%.0f", k * step);
                    int sw = metrics.stringWidth(tick);
                    g2.drawString(tick, xPos - sw / 2, getHeight() - PADDING + 20);
                    g2.setColor(Color.LIGHT_GRAY);
                    g2.drawLine(xPos, PADDING, xPos, getHeight() - PADDING);
                    g2.setColor(Color.BLACK);
                }

                Color[] c = {new Color(255,99,132),new Color(54,162,235),new Color(255,206,86),new Color(75,192,192),new Color(153,102,255),new Color(255,159,64)};
                
                int barHeight = graphHeight / (data.size() * 2);
                int gap = barHeight;
                int y = PADDING + gap / 2;
                int i = 0;
                
                g2.setFont(UIManager.getFont("Label.font").deriveFont(Font.PLAIN, 12f));
                metrics = g2.getFontMetrics(); // Update metrics

                for (Map.Entry<String, Double> entry : data.entrySet()) {
                    int barL_final = (int) ((entry.getValue() / maxVal) * (graphWidth - 20));
                    int barL_animated = (int) (barL_final * animationProgress);

                    int x = LABEL_PADDING_HORIZ;

                    g2.setColor(c[i % c.length]);
                    g2.fillRect(x, y, barL_animated, barHeight);
                    g2.setColor(Color.BLACK);

                    String valStr = String.format("₹%.0f", entry.getValue());
                    g2.drawString(valStr, x + barL_animated + 5, y + barHeight / 2 + metrics.getAscent() / 2);
                    
                    String catStr = entry.getKey();
                    g2.drawString(catStr, LABEL_PADDING_HORIZ - metrics.stringWidth(catStr) - 10, y + barHeight / 2 + metrics.getAscent() / 2);

                    y += (barHeight + gap);
                    i++;
                }
            }
        }
    }
    
    class SettingsDialog extends JDialog {
        private JComboBox<String> lafComboBox;
        private Map<String, String> lafMap;
        private DailyExpenseCalculator parentApp;
        
        private Map<String, JCheckBox> buttonCheckboxes = new LinkedHashMap<>();
        private JRadioButton verticalRadio, horizontalRadio;
        
        private DefaultListModel<String> budgetListModel;
        private JList<String> budgetList;
        private JComboBox<String> categoryLimitBox;
        private JTextField amountLimitField;
        private JTextField totalBudgetField;
        private Properties settings;

        public SettingsDialog(DailyExpenseCalculator owner) {
            super(owner, "Settings", true);
            this.parentApp = owner;
            this.settings = new Properties(); 
            this.settings.putAll(parentApp.getSettings());
            
            setSize(550, 550);
            setLocationRelativeTo(owner);
            setLayout(new BorderLayout());

            JTabbedPane tabbedPane = new JTabbedPane();

            tabbedPane.addTab("UI Theme", createThemePanel());
            tabbedPane.addTab("Button Visibility", createVisibilityPanel()); 
            tabbedPane.addTab("Budgets", createCategoryBudgetPanel());
            tabbedPane.addTab("User Manual", createUserManualPanel());

            add(tabbedPane, BorderLayout.CENTER);
            
            JPanel southPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            southPanel.setBorder(BorderFactory.createEmptyBorder(5, 10, 5, 10));
            
            JButton applyButton = new JButton("Apply");
            applyButton.addActionListener(e -> applyAllSettings());
            southPanel.add(applyButton);
            
            JButton closeButton = new JButton("Close");
            closeButton.addActionListener(e -> this.dispose());
            southPanel.add(closeButton);
            
            add(southPanel, BorderLayout.SOUTH);
        }

        private JPanel createThemePanel() {
            lafMap = new LinkedHashMap<>();
            for (UIManager.LookAndFeelInfo lafInfo : UIManager.getInstalledLookAndFeels()) {
                lafMap.put(lafInfo.getName(), lafInfo.getClassName());
            }

            JPanel panel = new JPanel(new GridBagLayout());
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            GridBagConstraints gbc = new GridBagConstraints();

            gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.WEST; gbc.insets = new Insets(5, 5, 5, 5);
            panel.add(new JLabel("UI Theme (Look and Feel):"), gbc);

            gbc.gridx = 1; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
            lafComboBox = new JComboBox<>(lafMap.keySet().toArray(new String[0]));
            lafComboBox.setSelectedItem(UIManager.getLookAndFeel().getName());
            panel.add(lafComboBox, gbc);

            gbc.gridx = 0; gbc.gridy = 1; gbc.anchor = GridBagConstraints.WEST;
            panel.add(new JLabel("Graph Orientation:"), gbc);
            
            verticalRadio = new JRadioButton("Vertical");
            horizontalRadio = new JRadioButton("Horizontal");
            ButtonGroup orientationGroup = new ButtonGroup();
            orientationGroup.add(verticalRadio);
            orientationGroup.add(horizontalRadio);

            JPanel radioPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            radioPanel.add(verticalRadio);
            radioPanel.add(horizontalRadio);
            
            gbc.gridx = 1; gbc.gridy = 1; gbc.fill = GridBagConstraints.HORIZONTAL;
            panel.add(radioPanel, gbc);

            String orientation = settings.getProperty("graph.orientation", "vertical");
            if (orientation.equals("horizontal")) {
                horizontalRadio.setSelected(true);
            } else {
                verticalRadio.setSelected(true);
            }

            gbc.gridx = 0; gbc.gridy = 2; gbc.weighty = 1.0; // Spacer
            panel.add(new JLabel(""), gbc);
            
            return panel;
        }

        private JScrollPane createVisibilityPanel() {
            JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
            panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            
            String[][] buttons = {
                {"show.button.import", "Import (CSV) Button"}, // MODIFIED: Text
                {"show.button.export", "Export (CSV) Button"}, // MODIFIED: Text
                {"show.button.delete", "Delete Selected Button"},
                {"show.button.clearall", "Clear All Button"},
                {"show.button.summary", "Show Summary Button"},
                {"show.button.graph", "View Graph Button"},
                {"show.button.calculator", "Calculator Button"},
                {"show.button.advisor", "Financial Advisor Button"}
            };
            
            for (String[] buttonInfo : buttons) {
                String key = buttonInfo[0];
                String name = buttonInfo[1];
                
                boolean isVisible = Boolean.parseBoolean(settings.getProperty(key, "true"));
                JCheckBox checkBox = new JCheckBox(name, isVisible);
                buttonCheckboxes.put(key, checkBox);
                panel.add(checkBox);
            }
            
            return new JScrollPane(panel);
        }
        
        private JPanel createCategoryBudgetPanel() {
            JPanel mainPanel = new JPanel(new GridBagLayout());
            mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            GridBagConstraints gbc = new GridBagConstraints();
            gbc.insets = new Insets(5, 5, 5, 5);
            gbc.anchor = GridBagConstraints.WEST;
            
            JPanel totalBudgetPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            totalBudgetPanel.add(new JLabel("Total Monthly Budget (₹):"));
            totalBudgetField = new JTextField(10);
            totalBudgetField.setText(settings.getProperty("budget.total", "0.0"));
            totalBudgetPanel.add(totalBudgetField);
            
            gbc.gridx = 0; gbc.gridy = 0; gbc.fill = GridBagConstraints.HORIZONTAL; gbc.weightx = 1.0;
            mainPanel.add(totalBudgetPanel, gbc);
            
            gbc.gridy = 1;
            mainPanel.add(new JSeparator(), gbc);

            JPanel inputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
            categoryLimitBox = new JComboBox<>(parentApp.getCategories());
            amountLimitField = new JTextField(8);
            JButton setButton = new JButton("Set Limit");
            
            inputPanel.add(new JLabel("Category Limit:"));
            inputPanel.add(categoryLimitBox);
            inputPanel.add(new JLabel("Limit (₹):"));
            inputPanel.add(amountLimitField);
            inputPanel.add(setButton);
            
            gbc.gridx = 0; gbc.gridy = 2; gbc.fill = GridBagConstraints.HORIZONTAL;
            mainPanel.add(inputPanel, gbc);
            
            budgetListModel = new DefaultListModel<>();
            budgetList = new JList<>(budgetListModel);
            budgetList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            loadCategoryBudgetsToList();
            
            JScrollPane scrollPane = new JScrollPane(budgetList);
            gbc.gridx = 0; gbc.gridy = 3; gbc.fill = GridBagConstraints.BOTH; gbc.weighty = 1.0;
            mainPanel.add(scrollPane, gbc);
            
            JButton removeButton = new JButton("Remove Selected Limit");
            gbc.gridx = 0; gbc.gridy = 4; gbc.fill = GridBagConstraints.NONE; gbc.weighty = 0;
            gbc.anchor = GridBagConstraints.EAST;
            mainPanel.add(removeButton, gbc);
            
            setButton.addActionListener(e -> setCategoryLimit());
            removeButton.addActionListener(e -> removeCategoryLimit());
            
            return mainPanel;
        }
        
        private void loadCategoryBudgetsToList() {
            budgetListModel.clear();
            for (String propName : settings.stringPropertyNames()) {
                if (propName.startsWith("limit.")) {
                    String category = propName.substring(6);
                    String amount = settings.getProperty(propName);
                    budgetListModel.addElement(String.format("%s: ₹%s", category, amount));
                }
            }
        }
        
        private void setCategoryLimit() {
            String category = (String) categoryLimitBox.getSelectedItem();
            String amountStr = amountLimitField.getText().trim();
            if (category == null || amountStr.isEmpty()) {
                showMessage("Please select a category and enter an amount.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            try {
                double amount = Double.parseDouble(amountStr);
                if (amount <= 0) {
                    showMessage("Limit must be > 0.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                settings.setProperty("limit." + category, String.valueOf(amount));
                loadCategoryBudgetsToList();
                amountLimitField.setText("");
                
            } catch (NumberFormatException ex) {
                showMessage("Invalid amount. Please enter a number.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        }

        private void removeCategoryLimit() {
            String selected = budgetList.getSelectedValue();
            if (selected == null) {
                showMessage("Please select a limit from the list to remove.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            String category = selected.split(":")[0];
            settings.remove("limit." + category);
            loadCategoryBudgetsToList();
        }

        private JScrollPane createUserManualPanel() {
            JEditorPane editorPane = new JEditorPane();
            editorPane.setContentType("text/html");
            editorPane.setEditable(false);
            
            Font font = UIManager.getFont("Label.font");
            editorPane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
            editorPane.setFont(font);
            
            editorPane.setText(getUserManualHtml());
            editorPane.setCaretPosition(0);

            JScrollPane scrollPane = new JScrollPane(editorPane);
            scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            return scrollPane;
        }

        private String getUserManualHtml() {
            // MODIFIED: Updated manual to reflect CSV-only import and other changes
            return "<html><body style='font-family: sans-serif; padding: 5px;'>"
                + "<h1>User Manual</h1>"
                + "<p>Welcome to the Daily Expense Calculator!</p>"
                
                + "<h2>Adding and Managing Expenses</h2>"
                + "<ul>"
                + "<li><b>Add Expense:</b> Fill in the Amount, Category, and Description, then click 'Add Expense' or press <b>Enter</b>.</li>"
                + "<li><b>Set Budget:</b> Enter your total monthly budget and click 'Set Budget'.</li>"
                + "<li><b>Edit Expense:</b> Double-click any cell in the table (Date, Category, Amount, or Description) to edit it.</li>"
                + "<li><b>Sort Table:</b> Click any column header to sort the data.</li>"
                + "<li><b>Delete Expense:</b> Select one or more rows and click 'Delete Selected' or press the <b>Delete</b> key.</li>"
                + "<li><b>Clear All:</b> Click 'Clear All' to permanently delete every expense.</li>"
                + "</ul>"

                + "<h2>Features & Tools</h2>"
                + "<ul>"
                + "<li><b>Search:</b> Type in the search box to filter the table by description.</li>"
                + "<li><b>Import (CSV):</b> Use the Import button to load data from a CSV file.</li>"
                + "<li><b>Export (CSV):</b> Use the Export button to save your data to a CSV file. Excel opens these files.</li>"
                + "<li><b>Show Summary:</b> Displays a simple text summary of your budget and spending.</li>"
                + "<li><b>View Graph:</b> Shows an animated bar chart of your spending by category.</li>"
                + "<li><b>Calculator:</b> A simple pop-up calculator.</li>"
                + "<li><b>Financial Advisor:</b> Provides a detailed report on your spending habits, projections, and more.</li>"
                + "<li><b>Pie Chart:</b> Click a slice to see all expenses for that category. Legend shows totals and highlights over-budget categories in red.</li>"
                + "</ul>"

                + "<h2>Settings</h2>"
                + "<ul>"
                + "<li><b>UI Theme:</b> Change the application's look and feel and set the graph orientation (Vertical/Horizontal).</li>"
                + "<li><b>Button Visibility:</b> Show or hide buttons on the main screen to reduce clutter.</li>"
                + "<li><b>Budgets:</b> Set your Total Monthly Budget and individual spending limits (e.g., 'Food = 500') to track spending per category.</li>"
                + "</ul>"

                + "<h2>Keyboard Shortcuts</h2>"
                + "<table border='0' cellspacing='5'>"
                + "<tr><td><b>Ctrl + N</b></td><td>Focus the 'Amount' field.</td></tr>"
                + "<tr><td><b>Ctrl + B</b></td><td>Focus the 'Set Budget' field.</td></tr>"
                + "<tr><td><b>Ctrl + F</b> or <b>F3</b></td><td>Focus the 'Search' field.</td></tr>"
                + "<tr><td><b>Ctrl + S</b></td><td>Manually save your data.</td></tr>"
                + "<tr><td><b>Ctrl + I</b></td><td>Open Import (CSV) dialog.</td></tr>"
                + "<tr><td><b>Ctrl + E</b></td><td>Open Export (CSV) dialog.</td></tr>"
                + "<tr><td><b>Ctrl + D</b></td><td>(In table) Duplicate selected row(s).</td></tr>"
                + "<tr><td><b>Delete</b></td><td>(In table) Delete selected row(s).</td></tr>"
                + "<tr><td><b>Ctrl + Shift + D</b></td><td>Trigger 'Clear All'.</td></tr>"
                + "</table>";
        }
        
        private void applyAllSettings() {
            try {
                // 1. Apply Look and Feel
                String selectedName = (String) lafComboBox.getSelectedItem();
                String className = lafMap.get(selectedName);
                UIManager.setLookAndFeel(className);
                
                SwingUtilities.updateComponentTreeUI(parentApp);
                SwingUtilities.updateComponentTreeUI(this);
                parentApp.pack();
                parentApp.setSize(1200, 700);
                parentApp.setMinimumSize(new Dimension(900, 600));
                parentApp.setLocationRelativeTo(null);
                
                // 1.5. Apply Total Budget
                try {
                    double newTotalBudget = Double.parseDouble(totalBudgetField.getText().trim());
                    if (newTotalBudget < 0) newTotalBudget = 0.0;
                    settings.setProperty("budget.total", String.valueOf(newTotalBudget));
                    parentApp.monthlyBudget = newTotalBudget;
                    
                } catch (NumberFormatException ex) {
                    showMessage("Invalid Total Budget. Must be a number.", "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                
                // 2. Apply Visibility Settings
                for (Map.Entry<String, JCheckBox> entry : buttonCheckboxes.entrySet()) {
                    settings.setProperty(entry.getKey(), String.valueOf(entry.getValue().isSelected()));
                }
                
                // 3. Apply Graph Orientation
                if (verticalRadio.isSelected()) {
                    settings.setProperty("graph.orientation", "vertical");
                } else {
                    settings.setProperty("graph.orientation", "horizontal");
                }
                
                // 4. Save and Rebuild
                parentApp.appSettings.clear();
                parentApp.appSettings.putAll(this.settings);
                
                parentApp.saveSettings();
                parentApp.rebuildBottomPanel();
                parentApp.updateAllUI();
                
                showMessage("Settings applied successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                
            } catch (Exception ex) {
                showMessage("Could not apply settings: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    //</editor-fold>
}

/**
 * Data class for storing expense information.
 */
class Expense {
    private String date, category, description;
    private double amount;
    public Expense(String date, String cat, double amt, String desc) { this.date=date; this.category=cat; this.amount=amt; this.description=desc; }
    public String getDate() { return date; }
    public String getCategory() { return category; }
    public double getAmount() { return amount; }
    public String getDescription() { return description; }
    public void setCategory(String cat) { this.category = cat; }
    public void setAmount(double amt) { this.amount = amt; }
    public void setDescription(String desc) { this.description = desc; }
    public void setDate(String date) { this.date = date; } // MODIFIED: Added setter for date
    public String toFileString() { return date + "," + category + "," + amount + "," + description; }
    public String toCsvString() {
        String desc = description;
        if (desc.contains(",") || desc.contains("\"")) desc = "\"" + desc.replace("\"", "\"\"") + "\"";
        return date + "," + category + "," + amount + "," + desc;
    }
    public static Expense fromFileString(String line) {
        String[] parts = line.split(",", 4);
        if (parts.length < 4) return new Expense("err", "err", 0, "File error");
        try {
            return new Expense(parts[0], parts[1], Double.parseDouble(parts[2]), parts[3]);
        } catch (Exception e) {
            return new Expense("err", "err", 0, "Parse error");
        }
    }
    
    public static Expense fromCsvString(String line) {
        String[] parts = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)", 4);
        if (parts.length < 4) return null;
        for (int i=0; i<parts.length; i++) {
            if (parts[i] != null && parts[i].startsWith("\"") && parts[i].endsWith("\""))
                parts[i] = parts[i].substring(1, parts[i].length() - 1).replace("\"\"", "\"");
        }
        String date = parts[0];
        try {
            // Validate and re-format the date
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy");
            sdf.setLenient(false);
            Date parsedDate = sdf.parse(date);
            date = sdf.format(parsedDate);
        }
        catch (ParseException e) {
            date = new SimpleDateFormat("dd/MM/yyyy").format(new Date()); // Default to today
        }
        try {
            return new Expense(date, parts[1], Double.parseDouble(parts[2]), parts[3]);
        } catch (Exception e) {
            return null;
        }
    }
}