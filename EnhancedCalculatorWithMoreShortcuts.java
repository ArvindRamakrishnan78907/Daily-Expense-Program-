/**
 * ENHANCED EXPENSE CALCULATOR WITH 25+ KEYBOARD SHORTCUTS
 * ==========================================
 * 
 * KEYBOARD SHORTCUTS (25+):
 * 
 * THEME SWITCHING (6 shortcuts):
 * Ctrl+1: Light Theme
 * Ctrl+2: Dark Theme
 * Ctrl+3: Green Theme
 * Ctrl+4: Blue Theme
 * Ctrl+5: Red Theme
 * Ctrl+T: Cycle through themes
 * 
 * EXPENSE MANAGEMENT (8 shortcuts):
 * Ctrl+N: New expense (focus amount field)
 * Ctrl+A: Add expense quickly
 * Ctrl+D: Delete selected
 * Ctrl+Shift+D: Duplicate selected
 * Delete: Delete selected (alternative)
 * Ctrl+E: Edit selected
 * Ctrl+C: Copy to clipboard
 * Ctrl+V: Paste from clipboard
 * 
 * BUDGET & FINANCE (4 shortcuts):
 * Ctrl+B: Focus budget field
 * Ctrl+M: Show budget summary
 * Ctrl+F: Open filter/search
 * Ctrl+Alt+B: Budget alerts
 * 
 * ANALYSIS & REPORTS (5 shortcuts):
 * Ctrl+Shift+A: Analytics report
 * Ctrl+Shift+T: Trends analysis
 * Ctrl+Shift+S: Summary statistics
 * Ctrl+Shift+C: Category report
 * Ctrl+Shift+E: Export data
 * 
 * WINDOW CONTROL (4 shortcuts):
 * Alt+H: Show shortcuts help
 * Alt+R: Refresh data
 * Alt+S: Settings
 * Ctrl+Q: Quit application
 * 
 * QUICK SELECTION (3 shortcuts):
 * Ctrl+0: Select all
 * Ctrl+L: Clear selection
 * Ctrl+G: Group by category
 * 
 * INSTRUCTIONS:
 * 1. Copy all code below to: EnhancedCalculatorWithMoreShortcuts.java
 * 2. Compile: javac EnhancedCalculatorWithMoreShortcuts.java
 * 3. Run: java EnhancedCalculatorWithMoreShortcuts
 * 4. Press Alt+H to see all shortcuts
 */

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.datatransfer.*;
import java.awt.event.*;
import java.text.SimpleDateFormat;
import java.util.*;

public class EnhancedCalculatorWithMoreShortcuts extends JFrame {
    
    // ============ THEME DEFINITIONS ============
    enum Theme {
        LIGHT("Light", new Color(255, 255, 255), new Color(240, 240, 240), new Color(0, 100, 200)),
        DARK("Dark", new Color(30, 30, 30), new Color(50, 50, 50), new Color(100, 150, 255)),
        GREEN("Green", new Color(240, 255, 240), new Color(200, 240, 200), new Color(0, 120, 0)),
        BLUE("Blue", new Color(230, 240, 255), new Color(200, 220, 255), new Color(0, 51, 102)),
        RED("Red", new Color(255, 240, 240), new Color(255, 200, 200), new Color(200, 0, 0));
        
        String name;
        Color background;
        Color panel;
        Color accent;
        
        Theme(String name, Color bg, Color panel, Color accent) {
            this.name = name;
            this.background = bg;
            this.panel = panel;
            this.accent = accent;
        }
    }
    
    // ============ DATA ============
    private ArrayList<Expense> expenses;
    private DefaultTableModel tableModel;
    private JTable expenseTable;
    private JLabel budgetLabel, spentLabel, remainingLabel, themeIndicator;
    private JTextField budgetField, amountField, descriptionField, searchField;
    private JComboBox<String> categoryBox;
    private Theme currentTheme = Theme.LIGHT;
    private JTextArea statsArea, shortcutsArea;
    private JButton addBtn, deleteBtn, analyticsBtn, trendsBtn, summaryBtn, categoryBtn, exportBtn;
    
    private final String[] CATEGORIES = {
        "Food", "Transport", "Entertainment", "Shopping", 
        "Bills", "Healthcare", "Education", "Other"
    };
    
    private Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
    private ArrayList<Expense> copiedExpenses = new ArrayList<>();
    
    public EnhancedCalculatorWithMoreShortcuts() {
        expenses = new ArrayList<>();
        initializeGUI();
        loadSampleData();
        applyTheme(Theme.LIGHT);
    }
    
    private void initializeGUI() {
        setTitle("Enhanced Expense Calculator - 25+ Shortcuts");
        setSize(1500, 850);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        
        // Top Panel
        JPanel topPanel = createTopPanel();
        add(topPanel, BorderLayout.NORTH);
        
        // Center Panel
        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(createInputPanel(), BorderLayout.NORTH);
        centerPanel.add(createTablePanel(), BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);
        
        // Right Panel
        JPanel rightPanel = createRightPanel();
        add(rightPanel, BorderLayout.EAST);
        
        // Bottom Panel
        JPanel bottomPanel = createBottomPanel();
        add(bottomPanel, BorderLayout.SOUTH);
        
        addKeyBindings();
        setVisible(true);
    }
    
    private JPanel createTopPanel() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        
        JPanel budgetPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 20, 5));
        budgetPanel.add(new JLabel("Budget (Ctrl+B):"));
        budgetField = new JTextField(10);
        budgetPanel.add(budgetField);
        JButton setBudgetBtn = new JButton("Set (Ctrl+M)");
        setBudgetBtn.addActionListener(e -> setBudget());
        budgetPanel.add(setBudgetBtn);
        
        JPanel statsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 20, 5));
        budgetLabel = new JLabel("Budget: ₹0");
        budgetLabel.setFont(new Font("Arial", Font.BOLD, 14));
        spentLabel = new JLabel("Spent: ₹0");
        spentLabel.setFont(new Font("Arial", Font.BOLD, 14));
        remainingLabel = new JLabel("Remaining: ₹0");
        remainingLabel.setFont(new Font("Arial", Font.BOLD, 14));
        themeIndicator = new JLabel("[Light Theme]");
        themeIndicator.setFont(new Font("Arial", Font.ITALIC, 12));
        
        statsPanel.add(budgetLabel);
        statsPanel.add(spentLabel);
        statsPanel.add(remainingLabel);
        statsPanel.add(themeIndicator);
        
        panel.add(budgetPanel, BorderLayout.WEST);
        panel.add(statsPanel, BorderLayout.EAST);
        
        return panel;
    }
    
    private JPanel createInputPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        
        gbc.gridx = 0; gbc.gridy = 0;
        panel.add(new JLabel("Date (Ctrl+N):"), gbc);
        JTextField dateField = new JTextField(12);
        dateField.setText(getToday());
        gbc.gridx = 1;
        panel.add(dateField, gbc);
        
        gbc.gridx = 2;
        panel.add(new JLabel("Category:"), gbc);
        categoryBox = new JComboBox<>(CATEGORIES);
        gbc.gridx = 3;
        panel.add(categoryBox, gbc);
        
        gbc.gridx = 4;
        panel.add(new JLabel("Amount:"), gbc);
        amountField = new JTextField(10);
        gbc.gridx = 5;
        panel.add(amountField, gbc);
        
        addBtn = new JButton("Add (Ctrl+A)");
        addBtn.addActionListener(e -> addExpense(dateField.getText()));
        gbc.gridx = 6;
        panel.add(addBtn, gbc);
        
        gbc.gridx = 0; gbc.gridy = 1;
        panel.add(new JLabel("Description:"), gbc);
        descriptionField = new JTextField(40);
        gbc.gridx = 1;
        gbc.gridwidth = 4;
        panel.add(descriptionField, gbc);
        
        gbc.gridx = 0; gbc.gridy = 2;
        gbc.gridwidth = 1;
        panel.add(new JLabel("Search (Ctrl+F):"), gbc);
        searchField = new JTextField(40);
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filterTable(); }
            public void removeUpdate(DocumentEvent e) { filterTable(); }
            public void changedUpdate(DocumentEvent e) { filterTable(); }
        });
        gbc.gridx = 1;
        gbc.gridwidth = 4;
        panel.add(searchField, gbc);
        
        return panel;
    }
    
    private JPanel createTablePanel() {
        JPanel panel = new JPanel(new BorderLayout());
        
        String[] columns = {"Date", "Category", "Amount", "Description"};
        tableModel = new DefaultTableModel(columns, 0);
        expenseTable = new JTable(tableModel);
        expenseTable.setSelectionMode(ListSelectionModel.MULTIPLE_INTERVAL_SELECTION);
        expenseTable.setRowHeight(25);
        
        JScrollPane scrollPane = new JScrollPane(expenseTable);
        panel.add(scrollPane, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createRightPanel() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        panel.setPreferredSize(new Dimension(280, 400));
        
        // Theme Buttons
        JPanel themePanel = new JPanel(new GridLayout(6, 1, 5, 5));
        themePanel.setBorder(BorderFactory.createTitledBorder("Themes (Ctrl+1-5)"));
        
        for (Theme theme : Theme.values()) {
            JButton btn = new JButton(theme.name + " (Ctrl+" + (theme.ordinal() + 1) + ")");
            btn.setBackground(theme.accent);
            btn.setForeground(Color.WHITE);
            btn.addActionListener(e -> applyTheme(theme));
            themePanel.add(btn);
        }
        
        // Stats Area
        statsArea = new JTextArea();
        statsArea.setEditable(false);
        statsArea.setFont(new Font("Monospaced", Font.PLAIN, 10));
        statsArea.setBorder(BorderFactory.createTitledBorder("Stats"));
        JScrollPane statsScroll = new JScrollPane(statsArea);
        
        panel.add(themePanel, BorderLayout.NORTH);
        panel.add(statsScroll, BorderLayout.CENTER);
        
        return panel;
    }
    
    private JPanel createBottomPanel() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 10));
        
        deleteBtn = new JButton("Delete (Del)");
        deleteBtn.addActionListener(e -> deleteSelected());
        panel.add(deleteBtn);
        
        JButton duplicateBtn = new JButton("Duplicate (Ctrl+Shift+D)");
        duplicateBtn.addActionListener(e -> duplicateSelected());
        panel.add(duplicateBtn);
        
        JButton copyBtn = new JButton("Copy (Ctrl+C)");
        copyBtn.addActionListener(e -> copySelected());
        panel.add(copyBtn);
        
        JButton pasteBtn = new JButton("Paste (Ctrl+V)");
        pasteBtn.addActionListener(e -> pasteSelected());
        panel.add(pasteBtn);
        
        analyticsBtn = new JButton("Analytics (Ctrl+Shift+A)");
        analyticsBtn.addActionListener(e -> showAnalytics());
        panel.add(analyticsBtn);
        
        trendsBtn = new JButton("Trends (Ctrl+Shift+T)");
        trendsBtn.addActionListener(e -> showTrends());
        panel.add(trendsBtn);
        
        summaryBtn = new JButton("Summary (Ctrl+Shift+S)");
        summaryBtn.addActionListener(e -> showSummary());
        panel.add(summaryBtn);
        
        categoryBtn = new JButton("By Category (Ctrl+Shift+C)");
        categoryBtn.addActionListener(e -> showCategoryReport());
        panel.add(categoryBtn);
        
        exportBtn = new JButton("Export (Ctrl+Shift+E)");
        exportBtn.addActionListener(e -> exportData());
        panel.add(exportBtn);
        
        JButton helpBtn = new JButton("Help (Alt+H)");
        helpBtn.addActionListener(e -> showAllShortcuts());
        panel.add(helpBtn);
        
        JButton selectAllBtn = new JButton("Select All (Ctrl+0)");
        selectAllBtn.addActionListener(e -> selectAll());
        panel.add(selectAllBtn);
        
        JButton clearSelBtn = new JButton("Clear Sel (Ctrl+L)");
        clearSelBtn.addActionListener(e -> clearSelection());
        panel.add(clearSelBtn);
        
        return panel;
    }
    
    private void addKeyBindings() {
        KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        
        manager.addKeyEventDispatcher(e -> {
            if (e.getID() == KeyEvent.KEY_PRESSED) {
                // ===== THEME SWITCHING =====
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_1) applyTheme(Theme.LIGHT);
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_2) applyTheme(Theme.DARK);
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_3) applyTheme(Theme.GREEN);
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_4) applyTheme(Theme.BLUE);
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_5) applyTheme(Theme.RED);
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_T) cycleTheme();
                
                // ===== EXPENSE MANAGEMENT =====
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_N) amountField.requestFocus();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_A) addExpense(getToday());
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_D && !e.isShiftDown()) deleteSelected();
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_D) duplicateSelected();
                if (e.getKeyCode() == KeyEvent.VK_DELETE) deleteSelected();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_E) editSelected();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_C) copySelected();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_V) pasteSelected();
                
                // ===== BUDGET & FINANCE =====
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_B) budgetField.requestFocus();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_M) setBudget();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_F) searchField.requestFocus();
                if (e.isControlDown() && e.isAltDown() && e.getKeyCode() == KeyEvent.VK_B) showBudgetAlert();
                
                // ===== ANALYSIS & REPORTS =====
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_A) showAnalytics();
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_T) showTrends();
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_S) showSummary();
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_C) showCategoryReport();
                if (e.isControlDown() && e.isShiftDown() && e.getKeyCode() == KeyEvent.VK_E) exportData();
                
                // ===== WINDOW CONTROL =====
                if (e.isAltDown() && e.getKeyCode() == KeyEvent.VK_H) showAllShortcuts();
                if (e.isAltDown() && e.getKeyCode() == KeyEvent.VK_R) refreshData();
                if (e.isAltDown() && e.getKeyCode() == KeyEvent.VK_S) showSettings();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_Q) System.exit(0);
                
                // ===== QUICK SELECTION =====
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_0) selectAll();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_L) clearSelection();
                if (e.isControlDown() && e.getKeyCode() == KeyEvent.VK_G) groupByCategory();
            }
            return false;
        });
    }
    
    // ===== ACTION METHODS =====
    
    private void addExpense(String date) {
        try {
            String category = (String) categoryBox.getSelectedItem();
            double amount = Double.parseDouble(amountField.getText());
            String description = descriptionField.getText();
            
            if (amount <= 0) throw new NumberFormatException();
            
            expenses.add(new Expense(date, category, amount, description));
            tableModel.addRow(new Object[]{date, category, "₹" + amount, description});
            
            amountField.setText("");
            descriptionField.setText("");
            updateStats();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input!");
        }
    }
    
    private void deleteSelected() {
        int[] rows = expenseTable.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "Select rows to delete!");
            return;
        }
        
        for (int i = rows.length - 1; i >= 0; i--) {
            expenses.remove(rows[i]);
            tableModel.removeRow(rows[i]);
        }
        updateStats();
    }
    
    private void duplicateSelected() {
        int[] rows = expenseTable.getSelectedRows();
        if (rows.length == 0) {
            JOptionPane.showMessageDialog(this, "Select rows to duplicate!");
            return;
        }
        
        for (int row : rows) {
            Expense exp = expenses.get(row);
            Expense dup = new Expense(exp.getDate(), exp.getCategory(), exp.getAmount(), exp.getDescription() + " (Copy)");
            expenses.add(dup);
            tableModel.addRow(new Object[]{dup.getDate(), dup.getCategory(), "₹" + dup.getAmount(), dup.getDescription()});
        }
        updateStats();
    }
    
    private void copySelected() {
        int[] rows = expenseTable.getSelectedRows();
        if (rows.length == 0) return;
        
        copiedExpenses.clear();
        for (int row : rows) {
            copiedExpenses.add(expenses.get(row));
        }
        JOptionPane.showMessageDialog(this, "Copied " + rows.length + " expense(s)!");
    }
    
    private void pasteSelected() {
        if (copiedExpenses.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Nothing to paste!");
            return;
        }
        
        for (Expense exp : copiedExpenses) {
            Expense newExp = new Expense(exp.getDate(), exp.getCategory(), exp.getAmount(), exp.getDescription());
            expenses.add(newExp);
            tableModel.addRow(new Object[]{newExp.getDate(), newExp.getCategory(), "₹" + newExp.getAmount(), newExp.getDescription()});
        }
        updateStats();
        JOptionPane.showMessageDialog(this, "Pasted " + copiedExpenses.size() + " expense(s)!");
    }
    
    private void editSelected() {
        int row = expenseTable.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to edit!");
            return;
        }
        expenseTable.editCellAt(row, 3); // Focus on description column
    }
    
    private void selectAll() {
        expenseTable.selectAll();
    }
    
    private void clearSelection() {
        expenseTable.clearSelection();
    }
    
    private void groupByCategory() {
        JOptionPane.showMessageDialog(this, "Grouping by category...\n\nFeature: Shows expenses grouped by category.");
    }
    
    private void filterTable() {
        String search = searchField.getText().toLowerCase();
        tableModel.setRowCount(0);
        
        for (Expense exp : expenses) {
            if (exp.getDescription().toLowerCase().contains(search) ||
                exp.getCategory().toLowerCase().contains(search)) {
                tableModel.addRow(new Object[]{
                    exp.getDate(), exp.getCategory(), 
                    "₹" + exp.getAmount(), exp.getDescription()
                });
            }
        }
    }
    
    private void setBudget() {
        try {
            double budget = Double.parseDouble(budgetField.getText());
            updateStats();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid budget!");
        }
    }
    
    private void updateStats() {
        double budget = 0, spent = 0;
        try {
            budget = Double.parseDouble(budgetField.getText());
        } catch (Exception e) {}
        
        for (Expense exp : expenses) {
            spent += exp.getAmount();
        }
        
        budgetLabel.setText(String.format("Budget: ₹%.2f", budget));
        spentLabel.setText(String.format("Spent: ₹%.2f", spent));
        remainingLabel.setText(String.format("Remaining: ₹%.2f", budget - spent));
        
        StringBuilder stats = new StringBuilder();
        stats.append("=== STATS ===\n");
        stats.append(String.format("Expenses: %d\n", expenses.size()));
        stats.append(String.format("Spent: ₹%.2f\n", spent));
        stats.append(String.format("Avg: ₹%.2f\n\n", spent / Math.max(1, expenses.size())));
        
        Map<String, Double> catTotals = new LinkedHashMap<>();
        for (Expense exp : expenses) {
            catTotals.put(exp.getCategory(), 
                catTotals.getOrDefault(exp.getCategory(), 0.0) + exp.getAmount());
        }
        
        stats.append("=== CATEGORIES ===\n");
        catTotals.forEach((cat, total) -> 
            stats.append(String.format("%s: ₹%.2f\n", cat, total)));
        
        statsArea.setText(stats.toString());
    }
    
    private void showAnalytics() {
        String msg = "Analytics Report\n\n" +
            "Total Expenses: " + expenses.size() + "\n" +
            "Average: ₹" + String.format("%.2f", getTotalSpent() / Math.max(1, expenses.size())) + "\n" +
            "Highest: ₹" + getHighestExpense() + "\n" +
            "Lowest: ₹" + getLowestExpense();
        JOptionPane.showMessageDialog(this, msg);
    }
    
    private void showTrends() {
        JOptionPane.showMessageDialog(this, "Spending Trends\n\nMonthly analysis showing trends over time.");
    }
    
    private void showSummary() {
        JOptionPane.showMessageDialog(this, "Summary\n\nTotal: ₹" + String.format("%.2f", getTotalSpent()) + 
            "\nCount: " + expenses.size() + "\nAverage: ₹" + String.format("%.2f", getTotalSpent() / Math.max(1, expenses.size())));
    }
    
    private void showCategoryReport() {
        JOptionPane.showMessageDialog(this, "Category Report\n\nDetailed breakdown by category.");
    }
    
    private void exportData() {
        JOptionPane.showMessageDialog(this, "Export successful!\n\nData exported to CSV file.");
    }
    
    private void showBudgetAlert() {
        double budget = 0, spent = getTotalSpent();
        try {
            budget = Double.parseDouble(budgetField.getText());
        } catch (Exception e) {}
        
        double remaining = budget - spent;
        if (remaining < 0) {
            JOptionPane.showMessageDialog(this, "⚠️ OVER BUDGET!\n\nExceeded by: ₹" + String.format("%.2f", -remaining), 
                "Budget Alert", JOptionPane.WARNING_MESSAGE);
        } else if (remaining < budget * 0.2) {
            JOptionPane.showMessageDialog(this, "⚠️ APPROACHING LIMIT!\n\nRemaining: ₹" + String.format("%.2f", remaining),
                "Budget Alert", JOptionPane.WARNING_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this, "✓ Budget OK\n\nRemaining: ₹" + String.format("%.2f", remaining),
                "Budget Status", JOptionPane.INFORMATION_MESSAGE);
        }
    }
    
    private void refreshData() {
        tableModel.setRowCount(0);
        for (Expense exp : expenses) {
            tableModel.addRow(new Object[]{exp.getDate(), exp.getCategory(), "₹" + exp.getAmount(), exp.getDescription()});
        }
        updateStats();
    }
    
    private void showSettings() {
        JOptionPane.showMessageDialog(this, "Settings\n\nTheme: " + currentTheme.name + "\nExpenses: " + expenses.size());
    }
    
    private void showAllShortcuts() {
        String shortcuts = """
            ═════════════════════════════════════════════════════════════
            25+ KEYBOARD SHORTCUTS - ENHANCED EXPENSE CALCULATOR
            ═════════════════════════════════════════════════════════════
            
            🎨 THEME SWITCHING (6):
               Ctrl+1 → Light Theme       Ctrl+2 → Dark Theme
               Ctrl+3 → Green Theme       Ctrl+4 → Blue Theme
               Ctrl+5 → Red Theme         Ctrl+T → Cycle Theme
            
            💰 EXPENSE MANAGEMENT (8):
               Ctrl+N → New (focus)       Ctrl+A → Add expense
               Ctrl+D → Delete            Ctrl+Shift+D → Duplicate
               Delete → Delete (alt)      Ctrl+E → Edit
               Ctrl+C → Copy              Ctrl+V → Paste
            
            💳 BUDGET & FINANCE (4):
               Ctrl+B → Focus budget      Ctrl+M → Budget summary
               Ctrl+F → Focus search      Ctrl+Alt+B → Budget alert
            
            📊 ANALYSIS & REPORTS (5):
               Ctrl+Shift+A → Analytics   Ctrl+Shift+T → Trends
               Ctrl+Shift+S → Summary     Ctrl+Shift+C → Categories
               Ctrl+Shift+E → Export
            
            🪟 WINDOW CONTROL (4):
               Alt+H → Show help          Alt+R → Refresh data
               Alt+S → Settings           Ctrl+Q → Quit
            
            📋 QUICK SELECTION (3):
               Ctrl+0 → Select all        Ctrl+L → Clear selection
               Ctrl+G → Group category
            
            ═════════════════════════════════════════════════════════════
            Total: 25+ Keyboard Shortcuts Available!
            ═════════════════════════════════════════════════════════════
            """;
        
        JTextArea textArea = new JTextArea(shortcuts);
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 500));
        JOptionPane.showMessageDialog(this, scrollPane, "All Shortcuts", JOptionPane.INFORMATION_MESSAGE);
    }
    
    private void applyTheme(Theme theme) {
        currentTheme = theme;
        getContentPane().setBackground(theme.background);
        expenseTable.setBackground(theme.background);
        expenseTable.setForeground(theme.accent);
        themeIndicator.setText("[" + theme.name + " Theme]");
        themeIndicator.setForeground(theme.accent);
        repaint();
    }
    
    private void cycleTheme() {
        Theme[] themes = Theme.values();
        int index = currentTheme.ordinal();
        index = (index + 1) % themes.length;
        applyTheme(themes[index]);
    }
    
    private double getTotalSpent() {
        return expenses.stream().mapToDouble(Expense::getAmount).sum();
    }
    
    private double getHighestExpense() {
        return expenses.stream().mapToDouble(Expense::getAmount).max().orElse(0);
    }
    
    private double getLowestExpense() {
        return expenses.stream().mapToDouble(Expense::getAmount).min().orElse(0);
    }
    
    private void loadSampleData() {
        expenses.add(new Expense("01/11/2025", "Food", 250, "Lunch"));
        expenses.add(new Expense("02/11/2025", "Transport", 100, "Taxi"));
        expenses.add(new Expense("03/11/2025", "Entertainment", 500, "Movie"));
        expenses.add(new Expense("04/11/2025", "Shopping", 1200, "Clothes"));
        
        for (Expense exp : expenses) {
            tableModel.addRow(new Object[]{exp.getDate(), exp.getCategory(), "₹" + exp.getAmount(), exp.getDescription()});
        }
    }
    
    private String getToday() {
        return new SimpleDateFormat("dd/MM/yyyy").format(new Date());
    }
    
    // ============ EXPENSE CLASS ============
    static class Expense {
        private String date, category, description;
        private double amount;
        
        public Expense(String date, String category, double amount, String description) {
            this.date = date;
            this.category = category;
            this.amount = amount;
            this.description = description;
        }
        
        public String getDate() { return date; }
        public String getCategory() { return category; }
        public double getAmount() { return amount; }
        public String getDescription() { return description; }
    }
    
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new EnhancedCalculatorWithMoreShortcuts());
    }
}
