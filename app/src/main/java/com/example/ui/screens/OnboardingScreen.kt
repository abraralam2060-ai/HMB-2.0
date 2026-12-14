package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import com.example.data.local.OrganizationEntity
import com.example.ui.components.NepaliFlagRibbonBar
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyDeep

@Composable
fun NewOrganizationScreen(
  canGoBack: Boolean,
  onBack: () -> Unit,
  onCreateOrganization: (String, String, String, String, Boolean) -> Unit
) {
  var businessName by remember { mutableStateOf("") }
  var panVatNumber by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var address by remember { mutableStateOf("") }
  var isVatRegistered by remember { mutableStateOf(true) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
  ) {
    NepaliFlagRibbonBar()
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Card(
        modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
      ) {
        Column(modifier = Modifier.padding(22.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (canGoBack) {
              IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
              }
            }
            Box(
              modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(NavyDeep),
              contentAlignment = Alignment.Center
            ) {
              Icon(Icons.Filled.Business, contentDescription = null, tint = Color.White)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
              Text(
                text = "नमस्ते · Welcome",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.error
              )
              Text(
                text = "New organization",
                style = MaterialTheme.typography.headlineSmall
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))
          Text(
            text = "Add a business with its own bills, parties, stock and reports. Everything stays offline in your local SQLite database — no account or password needed.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
          )

          Spacer(modifier = Modifier.height(18.dp))
          OutlinedTextField(
            value = businessName,
            onValueChange = { businessName = it },
            label = { Text("Business name (as registered with IRD) *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("org_name_input")
          )

          Spacer(modifier = Modifier.height(12.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
              value = panVatNumber,
              onValueChange = { input ->
                panVatNumber = input.filter { it.isDigit() }.take(9)
              },
              label = { Text("PAN / VAT number *") },
              supportingText = { Text("${panVatNumber.length}/9 digits") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("org_pan_input")
            )
            OutlinedTextField(
              value = phone,
              onValueChange = { phone = it },
              label = { Text("Phone") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("org_phone_input")
            )
          }

          Spacer(modifier = Modifier.height(12.dp))
          OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text("Address") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("org_address_input")
          )

          Spacer(modifier = Modifier.height(16.dp))
          Text("Are you registered for VAT?", style = MaterialTheme.typography.titleSmall)
          Spacer(modifier = Modifier.height(8.dp))

          Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            VatOptionCard(
              title = "Yes, VAT registered",
              subtitle = "Issue tax invoices with 13% VAT",
              selected = isVatRegistered,
              onClick = { isVatRegistered = true },
              modifier = Modifier.weight(1f).testTag("org_vat_yes")
            )
            VatOptionCard(
              title = "No, PAN only",
              subtitle = "Issue plain bills without VAT",
              selected = !isVatRegistered,
              onClick = { isVatRegistered = false },
              modifier = Modifier.weight(1f).testTag("org_vat_no")
            )
          }

          Spacer(modifier = Modifier.height(22.dp))
          Button(
            onClick = {
              onCreateOrganization(businessName, panVatNumber, phone, address, isVatRegistered)
            },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("create_organization_button"),
            shape = RoundedCornerShape(12.dp)
          ) {
            Text("Create organization", style = MaterialTheme.typography.labelLarge)
          }
        }
      }
    }
  }
}

@Composable
private fun VatOptionCard(
  title: String,
  subtitle: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier.clickable(onClick = onClick),
    shape = RoundedCornerShape(12.dp),
    color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surface,
    border = BorderStroke(
      width = if (selected) 2.dp else 1.dp,
      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
    )
  ) {
    Column(modifier = Modifier.padding(12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

@Composable
fun OrganizationSwitcherScreen(
  organizations: List<OrganizationEntity>,
  onSelectOrganization: (Long) -> Unit,
  onNewOrganization: () -> Unit
) {
  Column(
    modifier = Modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background)
      .statusBarsPadding()
      .navigationBarsPadding()
      .verticalScroll(rememberScrollState())
  ) {
    // Deep Navy Hero Brand Card
    Surface(
      color = NavyDeep,
      modifier = Modifier.fillMaxWidth()
    ) {
      Column(modifier = Modifier.padding(24.dp)) {
        Text(
          text = "Handle My Business",
          style = MaterialTheme.typography.titleLarge,
          color = Color.White,
          fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Billing you can trust,\nthe way Nepal does business.",
          style = MaterialTheme.typography.headlineMedium,
          color = Color.White
        )
        Spacer(modifier = Modifier.height(16.dp))
        FeatureLine(Icons.Filled.VerifiedUser, "IRD-compliant bills", "Sequential numbering, VAT & PAN invoices, CBMS-ready.")
        FeatureLine(Icons.Filled.WifiOff, "Works without internet", "Offline SQLite storage; sync to IRD CBMS when online.")
        FeatureLine(Icons.Filled.CalendarMonth, "Bikram Sambat first", "Dates, Shrawan–Ashadh fiscal year & Schedule 5/6 reports.")
        FeatureLine(Icons.Filled.Lock, "Your data stays with you", "Stored securely on your device with daily SQLite backups.")
      }
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Column(modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
        Text("स्वागत छ · Choose organization", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          "Each business keeps its own isolated bill numbers, parties, inventory, accounts and backups.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(14.dp))

        organizations.forEach { org ->
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 5.dp)
              .clickable { onSelectOrganization(org.id) },
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            shape = RoundedCornerShape(14.dp)
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically
            ) {
              Box(
                modifier = Modifier
                  .size(42.dp)
                  .clip(CircleShape)
                  .background(NavyContainer),
                contentAlignment = Alignment.Center
              ) {
                Text(
                  text = org.businessName.take(1).uppercase(),
                  style = MaterialTheme.typography.titleMedium,
                  color = Color.White
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(org.businessName, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "${if (org.isVatRegistered) "VAT" else "PAN"} ${org.panVatNumber} · ${org.address.ifBlank { "Nepal" }}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant
                )
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
          onClick = onNewOrganization,
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_new_org_button"),
          shape = RoundedCornerShape(12.dp)
        ) {
          Icon(Icons.Filled.Add, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text("New organization")
        }
      }
    }
  }
}

@Composable
private fun FeatureLine(icon: ImageVector, title: String, desc: String) {
  Row(modifier = Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.Top) {
    Icon(icon, contentDescription = null, tint = Color(0xFF93C5FD), modifier = Modifier.size(18.dp))
    Spacer(modifier = Modifier.width(10.dp))
    Column {
      Text(title, style = MaterialTheme.typography.labelLarge, color = Color.White)
      Text(desc, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.78f))
    }
  }
}
