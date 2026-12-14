package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.local.BackupFileInfo
import com.example.data.local.OrganizationEntity
import com.example.ui.OrgBundle
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.util.BikramSambat

@Composable
fun SettingsScreen(
  bundle: OrgBundle,
  deviceId: String,
  backups: List<BackupFileInfo>,
  trialDaysLeft: Int,
  onUpdateOrganization: (OrganizationEntity, String) -> Unit,
  onSyncCbmsNow: () -> Unit,
  onCreateManualBackup: () -> Unit,
  onExportBackup: (BackupFileInfo?, Uri) -> Unit,
  onRestoreBackupFile: (BackupFileInfo) -> Unit,
  onRestoreBackupUri: (Uri) -> Unit,
  onActivateLicense: (String) -> Unit
) {
  val org = bundle.organization ?: return
  var tab by remember { mutableIntStateOf(0) }

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Text("Settings", style = MaterialTheme.typography.headlineSmall)

    TabRow(selectedTabIndex = tab) {
      Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Business") })
      Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Invoice") })
      Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("IRD CBMS") })
      Tab(selected = tab == 3, onClick = { tab = 3 }, text = { Text("Backup") })
      Tab(selected = tab == 4, onClick = { tab = 4 }, text = { Text("License") })
    }

    Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      when (tab) {
        0 -> BusinessSettingsTab(org, onUpdateOrganization)
        1 -> InvoiceDesignTab(org, onUpdateOrganization)
        2 -> CbmsSettingsTab(org, bundle, onUpdateOrganization, onSyncCbmsNow)
        3 -> BackupSettingsTab(backups, onCreateManualBackup, onExportBackup, onRestoreBackupFile, onRestoreBackupUri)
        else -> LicenseSettingsTab(org, deviceId, trialDaysLeft, onActivateLicense)
      }
    }
  }
}

@Composable
private fun BusinessSettingsTab(
  org: OrganizationEntity,
  onSave: (OrganizationEntity, String) -> Unit
) {
  var nameEn by remember(org.id) { mutableStateOf(org.businessName) }
  var nameNe by remember(org.id) { mutableStateOf(org.businessNameNepali) }
  var pan by remember(org.id) { mutableStateOf(org.panVatNumber) }
  var phone by remember(org.id) { mutableStateOf(org.phone) }
  var email by remember(org.id) { mutableStateOf(org.email) }
  var address by remember(org.id) { mutableStateOf(org.address) }
  var taxRate by remember(org.id) { mutableStateOf(org.incomeTaxRate.toString()) }
  var isVat by remember(org.id) { mutableStateOf(org.isVatRegistered) }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("These details are printed on every new bill. Past issued bills retain the details printed at that time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Business name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = nameNe, onValueChange = { nameNe = it }, label = { Text("Business name in Nepali") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = pan, onValueChange = { pan = it.filter { c -> c.isDigit() }.take(9) }, label = { Text("PAN / VAT number *") }, singleLine = true, modifier = Modifier.weight(1f))
        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.weight(1f))
      }
      OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = taxRate, onValueChange = { taxRate = it }, label = { Text("Income tax rate (%)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = isVat, onCheckedChange = { isVat = it })
        Text("Registered for VAT (Off = PAN-only, bills issued without VAT)")
      }
      Button(
        onClick = {
          onSave(
            org.copy(
              businessName = nameEn.trim(),
              businessNameNepali = nameNe.trim(),
              panVatNumber = pan.trim(),
              phone = phone.trim(),
              email = email.trim(),
              address = address.trim(),
              incomeTaxRate = taxRate.toDoubleOrNull() ?: 25.0,
              isVatRegistered = isVat
            ),
            "Updated business details"
          )
        },
        modifier = Modifier.testTag("save_business_settings_btn")
      ) { Text("Save changes") }
    }
  }
}

@Composable
private fun InvoiceDesignTab(
  org: OrganizationEntity,
  onSave: (OrganizationEntity, String) -> Unit
) {
  var layoutStyle by remember(org.id) { mutableStateOf(org.invoiceLayoutStyle) }
  var mainColor by remember(org.id) { mutableStateOf(org.invoiceMainColorHex) }
  var accentColor by remember(org.id) { mutableStateOf(org.invoiceAccentColorHex) }
  var footerNote by remember(org.id) { mutableStateOf(org.invoiceFooterNote) }

  val layouts = listOf("Classic Grid", "Classic Striped", "Classic Ruled", "Classic Clean", "Classic Solid", "Mirror Grid", "Mirror Striped", "Mirror Clean")
  val colorSwatches = listOf("#1E3A5F", "#0E2956", "#1749A6", "#0E8F63", "#7C2D12", "#881337", "#1E293B", "#4C1D95")

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text("Choose a layout, colours and footer line. IRD-required fields are always printed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text("Layout templates", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        layouts.forEach { l ->
          FilterChip(selected = layoutStyle == l, onClick = { layoutStyle = l }, label = { Text(l) })
        }
      }
      Text("Main colour", style = MaterialTheme.typography.titleSmall)
      Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        colorSwatches.forEach { hex ->
          val parsed = Color(android.graphics.Color.parseColor(hex))
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(parsed)
              .border(if (mainColor == hex) 3.dp else 1.dp, if (mainColor == hex) MaterialTheme.colorScheme.primary else Color.LightGray, CircleShape)
              .clickable { mainColor = hex }
          )
        }
      }
      OutlinedTextField(value = footerNote, onValueChange = { footerNote = it }, label = { Text("Invoice footer line") }, singleLine = true, modifier = Modifier.fillMaxWidth())

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
          onSave(org.copy(invoiceLayoutStyle = layoutStyle, invoiceMainColorHex = mainColor, invoiceAccentColorHex = accentColor, invoiceFooterNote = footerNote), "Updated invoice design ($layoutStyle)")
        }) { Text("Save design") }
        OutlinedButton(onClick = {
          layoutStyle = "Classic Grid"; mainColor = "#1E3A5F"; accentColor = "#64748B"; footerNote = "Thank you for your business."
        }) { Text("Reset to default") }
      }
    }
  }
}

@Composable
private fun CbmsSettingsTab(
  org: OrganizationEntity,
  bundle: OrgBundle,
  onSave: (OrganizationEntity, String) -> Unit,
  onSyncNow: () -> Unit
) {
  var enabled by remember(org.id) { mutableStateOf(org.cbmsEnabled) }
  var username by remember(org.id) { mutableStateOf(org.cbmsUsername) }
  var password by remember(org.id) { mutableStateOf(org.cbmsPassword) }
  var serverUrl by remember(org.id) { mutableStateOf(org.cbmsServerUrl) }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("Businesses required by IRD to use CBMS enter their IRD credentials here. Bills are sent in real-time or queued offline.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = enabled, onCheckedChange = { enabled = it })
        Text("Send bills to IRD CBMS")
      }
      OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("CBMS username") }, singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("CBMS password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
      OutlinedTextField(value = serverUrl, onValueChange = { serverUrl = it }, label = { Text("CBMS server address") }, singleLine = true, modifier = Modifier.fillMaxWidth())

      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {
          onSave(org.copy(cbmsEnabled = enabled, cbmsUsername = username.trim(), cbmsPassword = password, cbmsServerUrl = serverUrl.trim()), "Updated IRD CBMS configuration")
        }) { Text("Save") }
        OutlinedButton(onClick = onSyncNow) {
          Icon(Icons.Filled.Sync, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Sync now")
        }
      }
    }
  }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Sync status", style = MaterialTheme.typography.titleMedium)
      if (bundle.cbmsLogs.isEmpty()) {
        Text(if (enabled) "No submissions yet." else "CBMS submission is turned off.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      } else {
        bundle.cbmsLogs.take(15).forEach { log ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text("${log.billNumber} (${log.submissionType})", style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily))
              Text(log.responseMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            StatusPill(
              text = log.status,
              backgroundColor = when (log.status) {
                "SYNCED" -> EmeraldContainer
                "QUEUED" -> AmberContainer
                else -> CrimsonContainer
              },
              contentColor = when (log.status) {
                "SYNCED" -> EmeraldSuccess
                "QUEUED" -> AmberWarning
                else -> CrimsonAccent
              }
            )
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }
    }
  }
}

@Composable
private fun BackupSettingsTab(
  backups: List<BackupFileInfo>,
  onCreateManualBackup: () -> Unit,
  onExportBackup: (BackupFileInfo?, Uri) -> Unit,
  onRestoreBackupFile: (BackupFileInfo) -> Unit,
  onRestoreBackupUri: (Uri) -> Unit
) {
  var pendingExportInfo by remember { mutableStateOf<BackupFileInfo?>(null) }

  val exportLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.CreateDocument("application/octet-stream")
  ) { uri: Uri? ->
    if (uri != null) onExportBackup(pendingExportInfo, uri)
    pendingExportInfo = null
  }

  val restoreLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.OpenDocument()
  ) { uri: Uri? ->
    if (uri != null) onRestoreBackupUri(uri)
  }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text("Backups (SQLite Database)", style = MaterialTheme.typography.titleMedium)
      Text("An automatic backup is taken daily on first launch (last 30 kept). Export a copy at the end of every fiscal year (Ashadh) to external media.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        Button(onClick = onCreateManualBackup, modifier = Modifier.testTag("backup_now_btn")) {
          Icon(Icons.Filled.Backup, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Back up now")
        }
        OutlinedButton(onClick = {
          pendingExportInfo = null
          exportLauncher.launch("handle_my_business_backup.db")
        }) {
          Icon(Icons.Filled.Download, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Export .db file")
        }
        OutlinedButton(onClick = { restoreLauncher.launch(arrayOf("*/*")) }) {
          Icon(Icons.Filled.Restore, contentDescription = null)
          Spacer(Modifier.width(4.dp))
          Text("Restore from file...")
        }
      }
    }
  }

  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text("Saved backups (${backups.size})", style = MaterialTheme.typography.titleMedium)
      if (backups.isEmpty()) {
        Text("No saved backup files yet.", style = MaterialTheme.typography.bodySmall)
      } else {
        backups.forEach { b ->
          Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
              Text(BikramSambat.formatDateTime(b.modifiedMillis), style = MaterialTheme.typography.labelLarge)
              Text("${b.fileName} · ${String.format("%.2f MB", b.sizeBytes / (1024.0 * 1024.0))}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = {
              pendingExportInfo = b
              exportLauncher.launch(b.fileName)
            }) { Text("Download") }
            TextButton(onClick = { onRestoreBackupFile(b) }) { Text("Restore", color = CrimsonAccent) }
          }
          HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
      }
    }
  }
}

@Composable
private fun LicenseSettingsTab(
  org: OrganizationEntity,
  deviceId: String,
  trialDaysLeft: Int,
  onActivate: (String) -> Unit
) {
  var licenseInput by remember { mutableStateOf(org.licenseKey) }
  Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = if (org.isLicenseActivated) EmeraldSuccess else AmberWarning)
        Spacer(Modifier.width(8.dp))
        Text("Handle My Business", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.width(8.dp))
        StatusPill(
          text = if (org.isLicenseActivated) "Licensed" else if (trialDaysLeft > 0) "Free trial: $trialDaysLeft days left" else "Trial ended (read-only)",
          backgroundColor = if (org.isLicenseActivated) EmeraldContainer else AmberContainer,
          contentColor = if (org.isLicenseActivated) EmeraldSuccess else AmberWarning
        )
      }
      Text("This device's ID is $deviceId. Existing bills, reports and backups always remain readable even if a trial lapses.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      OutlinedTextField(
        value = licenseInput,
        onValueChange = { licenseInput = it },
        label = { Text("License key") },
        placeholder = { Text("IRDB-XXXX-XXXX-XXXX-XXXX") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth()
      )
      Button(onClick = { onActivate(licenseInput) }, enabled = !org.isLicenseActivated) {
        Icon(Icons.Filled.Key, contentDescription = null)
        Spacer(Modifier.width(6.dp))
        Text(if (org.isLicenseActivated) "Activated" else "Activate")
      }
    }
  }
}
