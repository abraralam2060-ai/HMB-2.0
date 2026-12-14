package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.BankAccountEntity
import com.example.ui.OrgBundle
import com.example.ui.components.BsDateInputField
import com.example.ui.components.StatusPill
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CobaltPrimary
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat
import com.example.util.CurrencyUtils
import kotlin.math.abs

private enum class EntryGroup(val title: String) {
  TRANSFER("Transfer"),
  MONEY_IN("Money in"),
  MONEY_OUT("Money out")
}

private val transferOptions = listOf(
  "DEPOSIT_TO_BANK" to "Deposit cash to bank",
  "WITHDRAW_TO_CASH" to "Withdraw bank to cash",
  "BANK_TRANSFER" to "Bank to bank / load wallet"
)

private val moneyInOptions = listOf(
  "CAPITAL_INFLOW" to "Owner's capital",
  "BANK_INTEREST" to "Bank interest",
  "LOAN_IN" to "Loan / deposit back"
)

private val moneyOutOptions = listOf(
  "OWNER_DRAWING" to "Owner's drawings",
  "BANK_CHARGE" to "Bank charges",
  "LOAN_REPAID" to "Loan repaid / deposit"
)

private fun txnTypeDisplay(code: String): String =
  (transferOptions + moneyInOptions + moneyOutOptions).find { it.first == code }?.second ?: code

@Composable
fun CashAndBankScreen(
  bundle: OrgBundle,
  onSaveBankAccount: (String, String, String, String, Double) -> Unit,
  onUpdateBankAccount: (BankAccountEntity, String, String, String, String) -> Unit,
  onRemoveBankAccount: (BankAccountEntity) -> Unit,
  onRecordTxn: (String, String, Long?, String, String, Boolean, Double, String, String) -> Unit,
  onCancelTxn: (Long, String) -> Unit
) {
  var activeEntryGroup by remember { mutableStateOf<EntryGroup?>(null) }
  var showAddAccountDialog by remember { mutableStateOf(false) }
  var showReconcileDialog by remember { mutableStateOf(false) }
  var statementAccountCode by remember { mutableStateOf<String?>(null) }
  var editingBankAccount by remember { mutableStateOf<BankAccountEntity?>(null) }
  var showDefaultCashNoteDialog by remember { mutableStateOf(false) }
  var showCancelled by remember { mutableStateOf(false) }
  var cancelTxnTargetId by remember { mutableStateOf<Long?>(null) }

  val cashInHand = remember(bundle.journalLines) {
    CurrencyUtils.round2(
      bundle.journalLines.filter { it.accountCode == "1010" }.sumOf { it.debit - it.credit }
    )
  }
  val bankBalance = remember(bundle.journalLines) {
    CurrencyUtils.round2(
      bundle.journalLines.filter { it.accountCode == "1020" }.sumOf { it.debit - it.credit }
    )
  }
  val totalCashAndBank = remember(cashInHand, bankBalance) {
    CurrencyUtils.round2(cashInHand + bankBalance)
  }

  val displayedTxns = remember(bundle.cashBankTxns, showCancelled) {
    if (showCancelled) bundle.cashBankTxns else bundle.cashBankTxns.filter { it.status == "ACTIVE" }
  }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .verticalScroll(rememberScrollState())
      .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp)
  ) {
    // Top Header matching Cash & bank screenshot
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 620.dp
      if (wide) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Cash & bank", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
              "Where your money is kept, and what each payment goes through",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { showReconcileDialog = true },
              modifier = Modifier.testTag("bank_reconciliation_btn"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text("Bank reconciliation")
            }
            OutlinedButton(
              onClick = { showAddAccountDialog = true },
              modifier = Modifier.testTag("add_bank_account_btn"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("Add account")
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("Cash & bank", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
              "Where your money is kept, and what each payment goes through",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
              onClick = { showReconcileDialog = true },
              modifier = Modifier.testTag("bank_reconciliation_btn"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Text("Bank reconciliation")
            }
            OutlinedButton(
              onClick = { showAddAccountDialog = true },
              modifier = Modifier.testTag("add_bank_account_btn"),
              shape = RoundedCornerShape(10.dp)
            ) {
              Icon(Icons.Filled.Add, contentDescription = null)
              Spacer(Modifier.width(4.dp))
              Text("Add account")
            }
          }
        }
      }
    }

    // Three Quick Action Cards: Transfer / Money in / Money out
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 680.dp
      if (wide) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
          QuickActionTile(
            title = "Transfer",
            subtitle = "Deposit cash, withdraw, bank to bank, load a wallet",
            icon = Icons.Filled.SwapHoriz,
            badgeBackground = CobaltLight,
            badgeTint = CobaltPrimary,
            testTag = "cash_bank_transfer_tile",
            onClick = { activeEntryGroup = EntryGroup.TRANSFER },
            modifier = Modifier.weight(1f)
          )
          QuickActionTile(
            title = "Money in",
            subtitle = "Owner's capital, bank interest, a loan, a deposit back",
            icon = Icons.AutoMirrored.Filled.CallReceived,
            badgeBackground = EmeraldContainer,
            badgeTint = EmeraldSuccess,
            testTag = "cash_bank_money_in_tile",
            onClick = { activeEntryGroup = EntryGroup.MONEY_IN },
            modifier = Modifier.weight(1f)
          )
          QuickActionTile(
            title = "Money out",
            subtitle = "Owner's drawings, bank charges, loan repaid, a deposit",
            icon = Icons.AutoMirrored.Filled.CallMade,
            badgeBackground = CrimsonContainer,
            badgeTint = CrimsonAccent,
            testTag = "cash_bank_money_out_tile",
            onClick = { activeEntryGroup = EntryGroup.MONEY_OUT },
            modifier = Modifier.weight(1f)
          )
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          QuickActionTile(
            title = "Transfer",
            subtitle = "Deposit cash, withdraw, bank to bank, load a wallet",
            icon = Icons.Filled.SwapHoriz,
            badgeBackground = CobaltLight,
            badgeTint = CobaltPrimary,
            testTag = "cash_bank_transfer_tile",
            onClick = { activeEntryGroup = EntryGroup.TRANSFER }
          )
          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            QuickActionTile(
              title = "Money in",
              subtitle = "Capital, interest, loan",
              icon = Icons.AutoMirrored.Filled.CallReceived,
              badgeBackground = EmeraldContainer,
              badgeTint = EmeraldSuccess,
              testTag = "cash_bank_money_in_tile",
              onClick = { activeEntryGroup = EntryGroup.MONEY_IN },
              modifier = Modifier.weight(1f)
            )
            QuickActionTile(
              title = "Money out",
              subtitle = "Drawings, charges, loan",
              icon = Icons.AutoMirrored.Filled.CallMade,
              badgeBackground = CrimsonContainer,
              badgeTint = CrimsonAccent,
              testTag = "cash_bank_money_out_tile",
              onClick = { activeEntryGroup = EntryGroup.MONEY_OUT },
              modifier = Modifier.weight(1f)
            )
          }
        }
      }
    }

    // Account Cards: Cash in Hand + Bank Account + any extra Bank/Wallet Accounts
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
      val wide = maxWidth > 680.dp
      if (wide) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            AccountSummaryTile(
              title = "Cash in Hand",
              typeSubtitle = "Cash",
              balance = cashInHand,
              usageNote = "Default for Cash",
              icon = Icons.Filled.Payments,
              onEdit = { showDefaultCashNoteDialog = true },
              onStatement = { statementAccountCode = "1010" },
              modifier = Modifier.weight(1f)
            )
            AccountSummaryTile(
              title = "Bank Account",
              typeSubtitle = "Bank account",
              balance = bankBalance,
              usageNote = "Default for Bank transfer, Cheque, eSewa, Khalti, ConnectIPS",
              icon = Icons.Filled.AccountBalance,
              onEdit = { showAddAccountDialog = true },
              onStatement = { statementAccountCode = "1020" },
              modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.weight(1f))
          }
          if (bundle.bankAccounts.isNotEmpty()) {
            bundle.bankAccounts.chunked(3).forEach { rowAccounts ->
              Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                rowAccounts.forEach { acc ->
                  val accLabel = listOf(acc.bankName, acc.accountNumber).filter { it.isNotBlank() }.joinToString(" · ")
                  LinkedAccountTile(
                    account = acc,
                    subtitle = accLabel.ifBlank { if (acc.accountType == "WALLET") "Digital wallet" else "Linked bank account" },
                    onEdit = { editingBankAccount = acc },
                    onStatement = { statementAccountCode = "1020" },
                    modifier = Modifier.weight(1f)
                  )
                }
                repeat(3 - rowAccounts.size) { Spacer(Modifier.weight(1f)) }
              }
            }
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          AccountSummaryTile(
            title = "Cash in Hand",
            typeSubtitle = "Cash",
            balance = cashInHand,
            usageNote = "Default for Cash",
            icon = Icons.Filled.Payments,
            onEdit = { showDefaultCashNoteDialog = true },
            onStatement = { statementAccountCode = "1010" }
          )
          AccountSummaryTile(
            title = "Bank Account",
            typeSubtitle = "Bank account",
            balance = bankBalance,
            usageNote = "Default for Bank transfer, Cheque, eSewa, Khalti, ConnectIPS",
            icon = Icons.Filled.AccountBalance,
            onEdit = { showAddAccountDialog = true },
            onStatement = { statementAccountCode = "1020" }
          )
          bundle.bankAccounts.forEach { acc ->
            val accLabel = listOf(acc.bankName, acc.accountNumber).filter { it.isNotBlank() }.joinToString(" · ")
            LinkedAccountTile(
              account = acc,
              subtitle = accLabel.ifBlank { if (acc.accountType == "WALLET") "Digital wallet" else "Linked bank account" },
              onEdit = { editingBankAccount = acc },
              onStatement = { statementAccountCode = "1020" }
            )
          }
        }
      }
    }

    // Total summary strip
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        "Total cash and bank: ",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
      Text(
        CurrencyUtils.formatNpr(totalCashAndBank),
        style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
      )
    }

    // Transfers and other money in / out
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          "Transfers and other money in / out",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold
        )
        TextButton(onClick = { showCancelled = !showCancelled }) {
          Text(if (showCancelled) "Hide cancelled" else "Show cancelled")
        }
      }

      if (displayedTxns.isEmpty()) {
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          shape = RoundedCornerShape(14.dp)
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
          ) {
            Text(
              "No transfers or money in / out yet",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold
            )
            Text(
              "Use Transfer, Money in, or Money out above to record cash deposits, withdrawals, owner capital, or bank charges.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant
            )
          }
        }
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          displayedTxns.forEach { txn ->
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              shape = RoundedCornerShape(12.dp)
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
              ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                  Text(
                    "CB-${txn.id} · ${txnTypeDisplay(txn.txnType)}",
                    style = MaterialTheme.typography.titleSmall
                  )
                  Text(
                    "${txn.fromAccountLabel} -> ${txn.toAccountLabel}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                  Text(
                    "${txn.dateBs}${if (txn.reference.isNotBlank()) " · Ref ${txn.reference}" else ""}${if (txn.notes.isNotBlank()) " · ${txn.notes}" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Column(horizontalAlignment = Alignment.End) {
                  Text(
                    CurrencyUtils.formatNpr(txn.amount),
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
                  )
                  if (txn.status == "CANCELLED") {
                    StatusPill("Cancelled", CrimsonContainer, CrimsonAccent)
                  } else {
                    TextButton(onClick = { cancelTxnTargetId = txn.id }) {
                      Text("Cancel", color = CrimsonAccent)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  // Entry Dialog for Transfer / Money in / Money out
  activeEntryGroup?.let { group ->
    val options = when (group) {
      EntryGroup.TRANSFER -> transferOptions
      EntryGroup.MONEY_IN -> moneyInOptions
      EntryGroup.MONEY_OUT -> moneyOutOptions
    }
    var dateBs by remember(group) { mutableStateOf(BikramSambat.todayBs().toIsoBs()) }
    var txnType by remember(group) { mutableStateOf(options.first().first) }
    var selectedBankId by remember(group) { mutableStateOf(bundle.bankAccounts.firstOrNull()?.id) }
    var counterpartyLabel by remember(group) { mutableStateOf("") }
    var useCashInsteadOfBank by remember(group) { mutableStateOf(false) }
    var amountStr by remember(group) { mutableStateOf("") }
    var reference by remember(group) { mutableStateOf("") }
    var notes by remember(group) { mutableStateOf("") }

    AlertDialog(
      onDismissRequest = { activeEntryGroup = null },
      title = { Text(group.title) },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          BsDateInputField(value = dateBs, onValueChange = { dateBs = it }, modifier = Modifier.fillMaxWidth())
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            options.forEach { (code, label) ->
              FilterChip(selected = txnType == code, onClick = { txnType = code }, label = { Text(label) })
            }
          }

          if (bundle.bankAccounts.isNotEmpty() && (!useCashInsteadOfBank || group == EntryGroup.TRANSFER || txnType == "BANK_CHARGE" || txnType == "BANK_INTEREST")) {
            Text("Bank / Wallet account", style = MaterialTheme.typography.labelMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
              bundle.bankAccounts.forEach { acc ->
                FilterChip(selected = selectedBankId == acc.id, onClick = { selectedBankId = acc.id }, label = { Text(acc.accountName) })
              }
            }
          }

          if (txnType == "CAPITAL_INFLOW" || txnType == "OWNER_DRAWING" || txnType == "LOAN_IN" || txnType == "LOAN_REPAID") {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Checkbox(checked = useCashInsteadOfBank, onCheckedChange = { useCashInsteadOfBank = it })
              Text(if (group == EntryGroup.MONEY_IN) "Receive into Cash in Hand (1010)" else "Pay from Cash in Hand (1010)")
            }
          }

          if (txnType == "BANK_TRANSFER") {
            OutlinedTextField(
              value = counterpartyLabel,
              onValueChange = { counterpartyLabel = it },
              label = { Text("Destination bank / wallet") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth()
            )
          }

          OutlinedTextField(
            value = amountStr,
            onValueChange = { amountStr = it },
            label = { Text("Amount (Rs) *") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("cash_bank_amount_input")
          )
          OutlinedTextField(
            value = reference,
            onValueChange = { reference = it },
            label = { Text("Voucher / Cheque / Ref No") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Notes") },
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val chosenBankName = bundle.bankAccounts.find { it.id == selectedBankId }?.accountName ?: "Bank Account (1020)"
            onRecordTxn(
              dateBs,
              txnType,
              selectedBankId,
              chosenBankName,
              counterpartyLabel,
              useCashInsteadOfBank,
              amountStr.toDoubleOrNull() ?: 0.0,
              reference,
              notes
            )
            activeEntryGroup = null
          },
          modifier = Modifier.testTag("save_cash_bank_txn_btn")
        ) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { activeEntryGroup = null }) { Text("Cancel") } }
    )
  }

  // Add Account Dialog
  if (showAddAccountDialog) {
    var accountName by remember { mutableStateOf("") }
    var accountType by remember { mutableStateOf("BANK") }
    var bankName by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var openingStr by remember { mutableStateOf("0") }

    AlertDialog(
      onDismissRequest = { showAddAccountDialog = false },
      title = { Text("Add bank or wallet account") },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = accountType == "BANK", onClick = { accountType = "BANK" }, label = { Text("Bank account") })
            FilterChip(selected = accountType == "WALLET", onClick = { accountType = "WALLET" }, label = { Text("Digital wallet") })
          }
          OutlinedTextField(
            value = accountName,
            onValueChange = { accountName = it },
            label = { Text("Account name *") },
            singleLine = true,
            modifier = Modifier
              .fillMaxWidth()
              .testTag("bank_account_label_input")
          )
          OutlinedTextField(
            value = bankName,
            onValueChange = { bankName = it },
            label = { Text(if (accountType == "WALLET") "Wallet provider (eSewa / Khalti)" else "Bank name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = accountNumber,
            onValueChange = { accountNumber = it },
            label = { Text(if (accountType == "WALLET") "Wallet ID" else "Account number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          OutlinedTextField(
            value = openingStr,
            onValueChange = { openingStr = it },
            label = { Text("Opening balance (Rs)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onSaveBankAccount(accountName, accountType, bankName, accountNumber, openingStr.toDoubleOrNull() ?: 0.0)
            showAddAccountDialog = false
          },
          modifier = Modifier.testTag("save_bank_account_btn")
        ) { Text("Add account") }
      },
      dismissButton = { TextButton(onClick = { showAddAccountDialog = false }) { Text("Cancel") } }
    )
  }

  // Edit Linked Account Dialog
  editingBankAccount?.let { acc ->
    var accountName by remember(acc.id) { mutableStateOf(acc.accountName) }
    var accountType by remember(acc.id) { mutableStateOf(acc.accountType) }
    var bankName by remember(acc.id) { mutableStateOf(acc.bankName) }
    var accountNumber by remember(acc.id) { mutableStateOf(acc.accountNumber) }

    AlertDialog(
      onDismissRequest = { editingBankAccount = null },
      title = { Text("Edit ${acc.accountName}") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = accountType == "BANK", onClick = { accountType = "BANK" }, label = { Text("Bank account") })
            FilterChip(selected = accountType == "WALLET", onClick = { accountType = "WALLET" }, label = { Text("Digital wallet") })
          }
          OutlinedTextField(value = accountName, onValueChange = { accountName = it }, label = { Text("Account name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = bankName, onValueChange = { bankName = it }, label = { Text("Bank / provider") }, singleLine = true, modifier = Modifier.fillMaxWidth())
          OutlinedTextField(value = accountNumber, onValueChange = { accountNumber = it }, label = { Text("Account / Wallet no.") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
      },
      confirmButton = {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          TextButton(onClick = {
            onRemoveBankAccount(acc)
            editingBankAccount = null
          }) {
            Text("Archive", color = CrimsonAccent)
          }
          Button(onClick = {
            onUpdateBankAccount(acc, accountName, accountType, bankName, accountNumber)
            editingBankAccount = null
          }) { Text("Save") }
        }
      },
      dismissButton = { TextButton(onClick = { editingBankAccount = null }) { Text("Cancel") } }
    )
  }

  // Default Cash Quick Opening Note Dialog
  if (showDefaultCashNoteDialog) {
    var openingCashStr by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showDefaultCashNoteDialog = false },
      title = { Text("Cash in Hand (1010)") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Current ledger balance: ${CurrencyUtils.formatNpr(cashInHand)}. Record an opening or capital adjustment directly into Cash in Hand.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )
          OutlinedTextField(
            value = openingCashStr,
            onValueChange = { openingCashStr = it },
            label = { Text("Add cash capital / opening (Rs)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
        }
      },
      confirmButton = {
        Button(onClick = {
          val amt = openingCashStr.toDoubleOrNull() ?: 0.0
          if (amt > 0.0) {
            onRecordTxn(
              BikramSambat.todayBs().toIsoBs(),
              "CAPITAL_INFLOW",
              null,
              "Cash in Hand (1010)",
              "",
              true,
              amt,
              "OPEN-CASH",
              "Cash opening adjustment"
            )
          }
          showDefaultCashNoteDialog = false
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showDefaultCashNoteDialog = false }) { Text("Close") } }
    )
  }

  // Bank Reconciliation Dialog
  if (showReconcileDialog) {
    var statementBalStr by remember { mutableStateOf(bankBalance.toString()) }
    val statementBal = statementBalStr.toDoubleOrNull() ?: 0.0
    val diff = CurrencyUtils.round2(statementBal - bankBalance)
    val recentBankEntries = remember(bundle.journalLines, bundle.journalEntries) {
      val entryMap = bundle.journalEntries.associateBy { it.id }
      bundle.journalLines
        .filter { it.accountCode == "1020" }
        .sortedByDescending { it.id }
        .take(10)
        .map { it to entryMap[it.journalEntryId] }
    }

    AlertDialog(
      onDismissRequest = { showReconcileDialog = false },
      title = { Text("Bank reconciliation") },
      text = {
        Column(
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.verticalScroll(rememberScrollState())
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Book balance (1020)", style = MaterialTheme.typography.bodyMedium)
            Text(CurrencyUtils.formatNpr(bankBalance), style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold))
          }
          OutlinedTextField(
            value = statementBalStr,
            onValueChange = { statementBalStr = it },
            label = { Text("Bank statement closing balance (Rs)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
          )
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Difference", style = MaterialTheme.typography.titleSmall)
            Text(
              CurrencyUtils.formatNpr(diff),
              style = MaterialTheme.typography.titleSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
              color = if (abs(diff) < 0.01) EmeraldSuccess else CrimsonAccent
            )
          }
          Text(
            if (abs(diff) < 0.01) "Book balance matches bank statement."
            else "Tip: Record missing bank charges or interest under Money out / Money in to reconcile.",
            style = MaterialTheme.typography.bodySmall,
            color = if (abs(diff) < 0.01) EmeraldSuccess else MaterialTheme.colorScheme.onSurfaceVariant
          )
          if (recentBankEntries.isNotEmpty()) {
            HorizontalDivider()
            Text("Recent 1020 Bank entries", style = MaterialTheme.typography.labelLarge)
            recentBankEntries.forEach { (line, entry) ->
              val isDr = line.debit > 0.0
              Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                  "${entry?.dateBs.orEmpty()} · ${entry?.referenceNo.orEmpty()}",
                  style = MaterialTheme.typography.bodySmall,
                  modifier = Modifier.weight(1f)
                )
                Text(
                  "${if (isDr) "+" else "-"} ${CurrencyUtils.formatNpr(if (isDr) line.debit else line.credit, false)}",
                  style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                  color = if (isDr) EmeraldSuccess else CrimsonAccent
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = { showReconcileDialog = false }) { Text("Done") }
      }
    )
  }

  // Account Statement Dialog (for 1010 Cash or 1020 Bank)
  statementAccountCode?.let { accCode ->
    val title = if (accCode == "1010") "Cash in Hand (1010) Statement" else "Bank Account (1020) Statement"
    val entryMap = remember(bundle.journalEntries) { bundle.journalEntries.associateBy { it.id } }
    val statementRows = remember(bundle.journalLines, accCode) {
      var running = 0.0
      bundle.journalLines
        .filter { it.accountCode == accCode }
        .sortedBy { it.id }
        .map { jl ->
          running = CurrencyUtils.round2(running + jl.debit - jl.credit)
          Triple(jl, entryMap[jl.journalEntryId], running)
        }
        .reversed()
    }

    AlertDialog(
      onDismissRequest = { statementAccountCode = null },
      title = { Text(title) },
      text = {
        Column(
          modifier = Modifier
            .heightIn(max = 360.dp)
            .verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
          if (statementRows.isEmpty()) {
            Text("No statement entries yet.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          } else {
            statementRows.forEach { (line, entry, bal) ->
              val isIn = line.debit > 0.0
              val amt = if (isIn) line.debit else line.credit
              Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    "${entry?.dateBs.orEmpty()} · ${entry?.referenceNo.orEmpty()}",
                    style = MaterialTheme.typography.labelMedium
                  )
                  Text(
                    "${if (isIn) "+" else "-"} ${CurrencyUtils.formatNpr(amt, false)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold),
                    color = if (isIn) EmeraldSuccess else CrimsonAccent
                  )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(
                    entry?.description.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                  )
                  Text(
                    "Bal ${CurrencyUtils.formatNpr(bal, false)}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                  )
                }
                Spacer(Modifier.height(6.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { statementAccountCode = null }) { Text("Close") }
      }
    )
  }

  cancelTxnTargetId?.let { txnId ->
    var reason by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { cancelTxnTargetId = null },
      title = { Text("Cancel Cash & Bank entry") },
      text = {
        OutlinedTextField(
          value = reason,
          onValueChange = { reason = it },
          label = { Text("Reason (mandatory) *") },
          modifier = Modifier.fillMaxWidth()
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onCancelTxn(txnId, reason)
            cancelTxnTargetId = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = CrimsonAccent)
        ) { Text("Cancel & Reverse") }
      },
      dismissButton = { TextButton(onClick = { cancelTxnTargetId = null }) { Text("Go back") } }
    )
  }
}

@Composable
private fun QuickActionTile(
  title: String,
  subtitle: String,
  icon: ImageVector,
  badgeBackground: Color,
  badgeTint: Color,
  testTag: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag(testTag)
      .clickable(onClick = onClick),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(14.dp)
  ) {
    Row(
      modifier = Modifier.padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
      Box(
        modifier = Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(10.dp))
          .background(badgeBackground),
        contentAlignment = Alignment.Center
      ) {
        Icon(icon, contentDescription = title, tint = badgeTint, modifier = Modifier.size(20.dp))
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Text(
          subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
      }
    }
  }
}

@Composable
private fun AccountSummaryTile(
  title: String,
  typeSubtitle: String,
  balance: Double,
  usageNote: String,
  icon: ImageVector,
  onEdit: () -> Unit,
  onStatement: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CobaltLight),
          contentAlignment = Alignment.Center
        ) {
          Icon(icon, contentDescription = title, tint = CobaltPrimary, modifier = Modifier.size(20.dp))
        }
        Column {
          Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(typeSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }

      Text(
        CurrencyUtils.formatNpr(balance),
        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.Bold)
      )

      Text(
        usageNote,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )

      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
          Text("Edit")
        }
        TextButton(onClick = onStatement, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
          Text("Statement")
        }
      }
    }
  }
}

@Composable
private fun LinkedAccountTile(
  account: BankAccountEntity,
  subtitle: String,
  onEdit: () -> Unit,
  onStatement: () -> Unit,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
          modifier = Modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(EmeraldContainer),
          contentAlignment = Alignment.Center
        ) {
          Icon(Icons.Filled.AccountBalance, contentDescription = account.accountName, tint = EmeraldSuccess, modifier = Modifier.size(20.dp))
        }
        Column {
          Text(account.accountName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
      Text(
        "Opening: ${CurrencyUtils.formatNpr(account.openingBalance)}",
        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = MonoFontFamily, fontWeight = FontWeight.SemiBold)
      )
      Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        TextButton(onClick = onEdit, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
          Text("Edit")
        }
        TextButton(onClick = onStatement, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
          Text("Statement")
        }
      }
    }
  }
}
