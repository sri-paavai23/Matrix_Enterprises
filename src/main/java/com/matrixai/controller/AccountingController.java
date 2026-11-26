package com.matrixai.controller;

import com.matrixai.entity.Ledger;
import com.matrixai.security.UserSession;
import com.matrixai.service.AccountingService;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
public class AccountingController {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // Tab 1: Trial Balance
    @FXML private Label lblTrialBalanceStatus;
    @FXML private DatePicker dtTrialBalanceDate;
    @FXML private Label lblTrialTotals;

    @FXML private TableView<AccountingService.TrialBalanceRow> tblTrialBalance;
    @FXML private TableColumn<AccountingService.TrialBalanceRow, String> colTbCode;
    @FXML private TableColumn<AccountingService.TrialBalanceRow, String> colTbName;
    @FXML private TableColumn<AccountingService.TrialBalanceRow, String> colTbGroup;
    @FXML private TableColumn<AccountingService.TrialBalanceRow, BigDecimal> colTbDebit;
    @FXML private TableColumn<AccountingService.TrialBalanceRow, BigDecimal> colTbCredit;

    // Tab 2: Ledger Statement
    @FXML private ComboBox<Ledger> cmbLedgers;
    @FXML private DatePicker dtLedgerFrom;
    @FXML private DatePicker dtLedgerTo;

    @FXML private TableView<AccountingService.StatementLine> tblLedgerStatement;
    @FXML private TableColumn<AccountingService.StatementLine, String> colStmtDate;
    @FXML private TableColumn<AccountingService.StatementLine, String> colStmtVoucher;
    @FXML private TableColumn<AccountingService.StatementLine, String> colStmtNarration;
    @FXML private TableColumn<AccountingService.StatementLine, BigDecimal> colStmtDebit;
    @FXML private TableColumn<AccountingService.StatementLine, BigDecimal> colStmtCredit;

    // Tab 3: Profit & Loss Statement
    @FXML private DatePicker dtPnlFrom;
    @FXML private DatePicker dtPnlTo;
    @FXML private Label lblNetRevenue;
    @FXML private Label lblCogs;
    @FXML private Label lblGrossProfit;
    @FXML private Label lblTotalExpenses;
    @FXML private Label lblNetProfit;

    @FXML private TableView<AccountingService.ExpenseItem> tblExpenses;
    @FXML private TableColumn<AccountingService.ExpenseItem, String> colExpName;
    @FXML private TableColumn<AccountingService.ExpenseItem, String> colExpGroup;
    @FXML private TableColumn<AccountingService.ExpenseItem, BigDecimal> colExpAmount;

    // Tab 4: Balance Sheet
    @FXML private DatePicker dtBsDate;
    @FXML private Label lblBsStatus;
    @FXML private Label lblBsCash;
    @FXML private Label lblBsBank;
    @FXML private Label lblBsDebtors;
    @FXML private Label lblBsStock;
    @FXML private Label lblBsInputGst;
    @FXML private Label lblBsTotalAssets;
    @FXML private Label lblBsCreditors;
    @FXML private Label lblBsOutputGst;
    @FXML private Label lblBsCapital;
    @FXML private Label lblBsRetained;
    @FXML private Label lblBsTotalLiabEquity;

    // Tab 5: Cash & Bank Accounts
    @FXML private DatePicker dtCashFrom;
    @FXML private DatePicker dtCashTo;
    @FXML private Label lblCashTotals;

    @FXML private TableView<AccountingService.CashAccountRow> tblCashBank;
    @FXML private TableColumn<AccountingService.CashAccountRow, String> colCashName;
    @FXML private TableColumn<AccountingService.CashAccountRow, BigDecimal> colCashOpening;
    @FXML private TableColumn<AccountingService.CashAccountRow, BigDecimal> colCashReceipts;
    @FXML private TableColumn<AccountingService.CashAccountRow, BigDecimal> colCashPayments;
    @FXML private TableColumn<AccountingService.CashAccountRow, BigDecimal> colCashClosing;

    // Tab 6: Manual Journal Voucher
    @FXML private ComboBox<String> cmbVoucherType;
    @FXML private DatePicker dtVoucherDate;
    @FXML private TextField txtVoucherNarration;
    @FXML private ComboBox<Ledger> cmbLine1Ledger;
    @FXML private TextField txtLine1Dr;
    @FXML private ComboBox<Ledger> cmbLine2Ledger;
    @FXML private TextField txtLine2Cr;

    private final AccountingService accountingService;
    private final UserSession userSession;

    private final ObservableList<AccountingService.TrialBalanceRow> trialBalanceList = FXCollections.observableArrayList();
    private final ObservableList<AccountingService.StatementLine> statementList = FXCollections.observableArrayList();
    private final ObservableList<AccountingService.ExpenseItem> expensesList = FXCollections.observableArrayList();
    private final ObservableList<AccountingService.CashAccountRow> cashBankList = FXCollections.observableArrayList();

    public AccountingController(AccountingService accountingService) {
        this(accountingService, null);
    }

    @Autowired
    public AccountingController(AccountingService accountingService,
                                @Autowired(required = false) UserSession userSession) {
        this.accountingService = accountingService;
        this.userSession = userSession;
    }

    @FXML
    public void initialize() {
        if (userSession != null && userSession.isStaff()) {
            throw new SecurityException("ACCESS DENIED: Staff role is not authorized to access double-entry accounting or ledgers.");
        }
        dtTrialBalanceDate.setValue(LocalDate.now());
        dtLedgerFrom.setValue(LocalDate.now().withDayOfMonth(1));
        dtLedgerTo.setValue(LocalDate.now());

        if (dtPnlFrom != null) dtPnlFrom.setValue(LocalDate.now().withDayOfMonth(1));
        if (dtPnlTo != null) dtPnlTo.setValue(LocalDate.now());
        if (dtBsDate != null) dtBsDate.setValue(LocalDate.now());
        if (dtCashFrom != null) dtCashFrom.setValue(LocalDate.now().withDayOfMonth(1));
        if (dtCashTo != null) dtCashTo.setValue(LocalDate.now());
        if (dtVoucherDate != null) dtVoucherDate.setValue(LocalDate.now());

        setupTrialBalanceTable();
        setupLedgerStatementTable();
        setupPnlTable();
        setupCashBankTable();
        setupLedgerCombos();

        handleRefreshTrialBalance();
        handleGeneratePnl();
        handleGenerateBalanceSheet();
        handleRefreshCashBank();
    }

    private void setupTrialBalanceTable() {
        colTbCode.setCellValueFactory(new PropertyValueFactory<>("code"));
        colTbName.setCellValueFactory(new PropertyValueFactory<>("name"));
        colTbGroup.setCellValueFactory(new PropertyValueFactory<>("group"));
        colTbDebit.setCellValueFactory(new PropertyValueFactory<>("debit"));
        colTbCredit.setCellValueFactory(new PropertyValueFactory<>("credit"));

        tblTrialBalance.setItems(trialBalanceList);
    }

    private void setupLedgerStatementTable() {
        colStmtDate.setCellValueFactory(cellData -> {
            LocalDate d = cellData.getValue().date;
            return new javafx.beans.property.SimpleStringProperty(d != null ? d.format(DATE_FMT) : "-");
        });
        colStmtVoucher.setCellValueFactory(new PropertyValueFactory<>("voucherNo"));
        colStmtNarration.setCellValueFactory(new PropertyValueFactory<>("narration"));
        colStmtDebit.setCellValueFactory(new PropertyValueFactory<>("debit"));
        colStmtCredit.setCellValueFactory(new PropertyValueFactory<>("credit"));

        tblLedgerStatement.setItems(statementList);
    }

    private void setupPnlTable() {
        if (tblExpenses == null) return;
        colExpName.setCellValueFactory(new PropertyValueFactory<>("accountName"));
        colExpGroup.setCellValueFactory(new PropertyValueFactory<>("groupName"));
        colExpAmount.setCellValueFactory(new PropertyValueFactory<>("amount"));
        tblExpenses.setItems(expensesList);
    }

    private void setupCashBankTable() {
        if (tblCashBank == null) return;
        colCashName.setCellValueFactory(new PropertyValueFactory<>("accountName"));
        colCashOpening.setCellValueFactory(new PropertyValueFactory<>("openingBalance"));
        colCashReceipts.setCellValueFactory(new PropertyValueFactory<>("receipts"));
        colCashPayments.setCellValueFactory(new PropertyValueFactory<>("payments"));
        colCashClosing.setCellValueFactory(new PropertyValueFactory<>("closingBalance"));
        tblCashBank.setItems(cashBankList);
    }

    private void setupLedgerCombos() {
        List<Ledger> ledgers = accountingService.getAllLedgers();
        if (cmbLedgers != null) {
            cmbLedgers.getItems().setAll(ledgers);
            setupLedgerCellFactory(cmbLedgers);
            if (!ledgers.isEmpty()) cmbLedgers.getSelectionModel().select(0);
        }
        if (cmbLine1Ledger != null) {
            cmbLine1Ledger.getItems().setAll(ledgers);
            setupLedgerCellFactory(cmbLine1Ledger);
        }
        if (cmbLine2Ledger != null) {
            cmbLine2Ledger.getItems().setAll(ledgers);
            setupLedgerCellFactory(cmbLine2Ledger);
        }
        if (cmbVoucherType != null) {
            cmbVoucherType.getItems().setAll("Journal", "Payment", "Receipt", "Contra");
            cmbVoucherType.getSelectionModel().select(0);
        }
    }

    private void setupLedgerCellFactory(ComboBox<Ledger> cmb) {
        cmb.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Ledger item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (" + item.getCode() + ")");
            }
        });
        cmb.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Ledger item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? "" : item.getName() + " (" + item.getCode() + ")");
            }
        });
    }

    @FXML
    public void handleRefreshTrialBalance() {
        LocalDate asOf = dtTrialBalanceDate.getValue() != null ? dtTrialBalanceDate.getValue() : LocalDate.now();
        AccountingService.TrialBalance tb = accountingService.generateTrialBalance(asOf);

        trialBalanceList.setAll(tb.rows);

        lblTrialTotals.setText(String.format("Total Debits: ₹ %.2f | Total Credits: ₹ %.2f", tb.totalDebit, tb.totalCredit));

        if (tb.isBalanced) {
            lblTrialBalanceStatus.setText("✓ TRIAL BALANCE: BALANCED (Σ Dr = Σ Cr = ₹ " + tb.totalDebit + ")");
            lblTrialBalanceStatus.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 4; -fx-font-weight: bold;");
        } else {
            BigDecimal diff = tb.totalDebit.subtract(tb.totalCredit).abs();
            lblTrialBalanceStatus.setText("⚠️ UNBALANCED TRIAL BALANCE: Difference ₹ " + diff);
            lblTrialBalanceStatus.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 4; -fx-font-weight: bold;");
        }
    }

    @FXML
    public void handleLoadLedgerStatement() {
        Ledger ledger = cmbLedgers.getValue();
        if (ledger == null) return;

        LocalDate from = dtLedgerFrom.getValue() != null ? dtLedgerFrom.getValue() : LocalDate.now().minusMonths(1);
        LocalDate to = dtLedgerTo.getValue() != null ? dtLedgerTo.getValue() : LocalDate.now();

        AccountingService.LedgerStatement stmt = accountingService.getLedgerStatement(ledger.getId(), from, to);
        statementList.setAll(stmt.lines);
    }

    @FXML
    public void handleGeneratePnl() {
        if (dtPnlFrom == null || dtPnlTo == null) return;
        LocalDate from = dtPnlFrom.getValue() != null ? dtPnlFrom.getValue() : LocalDate.now().withDayOfMonth(1);
        LocalDate to = dtPnlTo.getValue() != null ? dtPnlTo.getValue() : LocalDate.now();

        AccountingService.ProfitAndLossStatement pnl = accountingService.generateProfitAndLossStatement(from, to);
        lblNetRevenue.setText(String.format("₹ %.2f", pnl.netSalesRevenue));
        lblCogs.setText(String.format("₹ %.2f", pnl.cogs));
        lblGrossProfit.setText(String.format("₹ %.2f (%.1f%%)", pnl.grossProfit, pnl.grossProfitMarginPercent));
        lblTotalExpenses.setText(String.format("₹ %.2f", pnl.totalOperatingExpenses));
        lblNetProfit.setText(String.format("₹ %.2f (%.1f%%)", pnl.netProfit, pnl.netProfitMarginPercent));
        expensesList.setAll(pnl.operatingExpenses);
    }

    @FXML
    public void handleGenerateBalanceSheet() {
        if (dtBsDate == null) return;
        LocalDate asOf = dtBsDate.getValue() != null ? dtBsDate.getValue() : LocalDate.now();

        AccountingService.BalanceSheet bs = accountingService.generateBalanceSheet(asOf);
        lblBsCash.setText(String.format("₹ %.2f", bs.cashInHand));
        lblBsBank.setText(String.format("₹ %.2f", bs.bankBalances));
        lblBsDebtors.setText(String.format("₹ %.2f", bs.sundryDebtors));
        lblBsStock.setText(String.format("₹ %.2f", bs.closingStockValuation));
        lblBsInputGst.setText(String.format("₹ %.2f", bs.inputGstCredit));
        lblBsTotalAssets.setText(String.format("₹ %.2f", bs.totalAssets));

        lblBsCreditors.setText(String.format("₹ %.2f", bs.sundryCreditors));
        lblBsOutputGst.setText(String.format("₹ %.2f", bs.outputGstLiability));
        lblBsCapital.setText(String.format("₹ %.2f", bs.capitalAccount));
        lblBsRetained.setText(String.format("₹ %.2f", bs.retainedEarnings));
        lblBsTotalLiabEquity.setText(String.format("₹ %.2f", bs.totalLiabilitiesAndEquity));

        if (bs.isBalanced) {
            lblBsStatus.setText("✓ BALANCE SHEET BALANCED: ₹ " + bs.totalAssets);
            lblBsStatus.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 4; -fx-font-weight: bold;");
        } else {
            lblBsStatus.setText("⚠️ UNBALANCED (Diff: ₹ " + bs.difference + ")");
            lblBsStatus.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-padding: 6 12; -fx-background-radius: 4; -fx-font-weight: bold;");
        }
    }

    @FXML
    public void handleRefreshCashBank() {
        if (dtCashFrom == null || dtCashTo == null) return;
        LocalDate from = dtCashFrom.getValue() != null ? dtCashFrom.getValue() : LocalDate.now().withDayOfMonth(1);
        LocalDate to = dtCashTo.getValue() != null ? dtCashTo.getValue() : LocalDate.now();

        AccountingService.CashAndBankSummary summary = accountingService.getCashAndBankSummary(from, to);
        cashBankList.setAll(summary.accounts);
        lblCashTotals.setText(String.format("Total Receipts: ₹ %.2f | Total Payments: ₹ %.2f | Total Closing: ₹ %.2f",
                summary.totalReceipts, summary.totalPayments, summary.totalClosing));
    }

    @FXML
    public void handleSaveJournalVoucher() {
        Ledger debitLedger = cmbLine1Ledger.getValue();
        Ledger creditLedger = cmbLine2Ledger.getValue();

        if (debitLedger == null || creditLedger == null) {
            showAlert("Account Missing", "Please select both Debit and Credit accounts.");
            return;
        }

        String drText = txtLine1Dr.getText() != null ? txtLine1Dr.getText().trim() : "0";
        String crText = txtLine2Cr.getText() != null ? txtLine2Cr.getText().trim() : "0";

        BigDecimal drAmount;
        BigDecimal crAmount;
        try {
            drAmount = new BigDecimal(drText);
            crAmount = new BigDecimal(crText);
        } catch (NumberFormatException e) {
            showAlert("Invalid Amount", "Please enter valid monetary amounts.");
            return;
        }

        if (drAmount.compareTo(crAmount) != 0 || drAmount.compareTo(BigDecimal.ZERO) <= 0) {
            showAlert("Unbalanced Voucher", "Debit and Credit amounts must be equal and greater than ₹0.00.");
            return;
        }

        String fyId = (userSession != null && userSession.getActiveFinancialYear() != null)
                ? userSession.getActiveFinancialYear().getId()
                : "fy_2026";
        String userId = (userSession != null && userSession.getCurrentUser() != null)
                ? userSession.getCurrentUser().getId()
                : "usr_admin";
        String userName = (userSession != null) ? userSession.getUserDisplayName() : "Admin";
        String userRole = (userSession != null) ? userSession.getUserRole() : "ADMIN";

        List<AccountingService.JournalLineRequest> lines = new ArrayList<>();
        lines.add(new AccountingService.JournalLineRequest(debitLedger.getId(), drAmount, BigDecimal.ZERO));
        lines.add(new AccountingService.JournalLineRequest(creditLedger.getId(), BigDecimal.ZERO, crAmount));

        try {
            accountingService.createManualJournalVoucher(
                    cmbVoucherType.getValue(),
                    txtVoucherNarration.getText() != null ? txtVoucherNarration.getText().trim() : "Manual Journal Entry",
                    dtVoucherDate.getValue() != null ? dtVoucherDate.getValue() : LocalDate.now(),
                    fyId, lines, userId, userName, userRole
            );

            showAlert("Voucher Posted", "Journal voucher successfully posted to General Ledger.");
            txtLine1Dr.clear();
            txtLine2Cr.clear();
            txtVoucherNarration.clear();

            handleRefreshTrialBalance();
            handleRefreshCashBank();
        } catch (Exception e) {
            showAlert("Error Posting Voucher", e.getMessage());
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}

