package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Domain
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PointOfSale
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.OrganizationEntity
import com.example.ui.AppSection
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CobaltLight
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NavyContainer
import com.example.ui.theme.NavyDeep
import com.example.util.BikramSambat
import com.example.util.QrCodeGenerator

@Composable
fun NepaliFlagRibbonBar(modifier: Modifier = Modifier) {
  Canvas(
    modifier = modifier
      .fillMaxWidth()
      .height(4.dp)
  ) {
    val segWidth = 14.dp.toPx()
    var x = 0f
    var idx = 0
    while (x < size.width) {
      val color = if (idx % 2 == 0) CrimsonAccent else NavyDeep
      val path = Path().apply {
        moveTo(x, 0f)
        lineTo(x + segWidth, 0f)
        lineTo(x + segWidth - 4.dp.toPx(), size.height)
        lineTo(x - 4.dp.toPx(), size.height)
        close()
      }
      drawPath(path, color)
      x += segWidth
      idx++
    }
  }
}

@Composable
fun KpiMetricCard(
  title: String,
  value: String,
  subtitle: String,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null
) {
  Card(
    modifier = modifier
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
      ) {
        Text(
          text = title.uppercase(),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f)
        )
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(accentColor.copy(alpha = 0.12f)),
          contentAlignment = Alignment.Center
        ) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(17.dp)
          )
        }
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge.copy(
          fontFamily = MonoFontFamily,
          fontWeight = FontWeight.Bold
        ),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
      )
    }
  }
}

@Composable
fun StatusPill(
  text: String,
  backgroundColor: Color,
  contentColor: Color,
  modifier: Modifier = Modifier
) {
  Surface(
    modifier = modifier,
    color = backgroundColor,
    shape = RoundedCornerShape(6.dp)
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
      maxLines = 1
    )
  }
}

@Composable
fun BillStatusBadge(status: String, totalAmount: Double, paidAmount: Double) {
  when {
    status == "DRAFT" -> StatusPill(
      text = "Draft — not issued",
      backgroundColor = AmberContainer,
      contentColor = AmberWarning
    )
    status == "CANCELLED" -> StatusPill(
      text = "Cancelled",
      backgroundColor = CrimsonContainer,
      contentColor = CrimsonAccent
    )
    totalAmount - paidAmount > 0.01 -> StatusPill(
      text = "Due",
      backgroundColor = AmberContainer,
      contentColor = AmberWarning
    )
    else -> StatusPill(
      text = "Paid",
      backgroundColor = EmeraldContainer,
      contentColor = EmeraldSuccess
    )
  }
}

@Composable
fun BsDateInputField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String = "Date (BS)",
  modifier: Modifier = Modifier
) {
  val adPreview = remember(value) {
    val ad = BikramSambat.bsToAdIso(value)
    if (ad.isNotEmpty()) "AD $ad" else "Format: YYYY-MM-DD (e.g. 2083-08-17)"
  }
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    label = { Text(label) },
    supportingText = { Text(adPreview) },
    singleLine = true,
    modifier = modifier
  )
}

@Composable
fun QrCodePreview(payload: String, sizeDp: Int = 96, modifier: Modifier = Modifier) {
  val bitmap = remember(payload) { QrCodeGenerator.generateQrBitmap(payload, 256) }
  if (bitmap != null) {
    Image(
      bitmap = bitmap.asImageBitmap(),
      contentDescription = "IRD Invoice QR Code",
      modifier = modifier
        .size(sizeDp.dp)
        .background(Color.White, RoundedCornerShape(6.dp))
        .padding(4.dp)
    )
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  description: String,
  modifier: Modifier = Modifier
) {
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(14.dp)
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(28.dp),
      horizontalAlignment = Alignment.CenterHorizontally
    ) {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium)
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
      )
    }
  }
}

fun sectionIcon(section: AppSection): ImageVector = when (section) {
  AppSection.POS -> Icons.Filled.PointOfSale
  AppSection.DASHBOARD -> Icons.Filled.Dashboard
  AppSection.SALES -> Icons.AutoMirrored.Filled.ReceiptLong
  AppSection.PURCHASES -> Icons.Filled.ShoppingCart
  AppSection.PARTIES -> Icons.Filled.Groups
  AppSection.INVENTORY -> Icons.Filled.Inventory2
  AppSection.CASH_BANK -> Icons.Filled.AccountBalanceWallet
  AppSection.FIXED_ASSETS -> Icons.Filled.Domain
  AppSection.EXPENSES -> Icons.Filled.Receipt
  AppSection.PAYROLL -> Icons.Filled.Badge
  AppSection.TAXES -> Icons.Filled.AccountBalance
  AppSection.REPORTS -> Icons.Filled.Assessment
  AppSection.SETTINGS -> Icons.Filled.Settings
}

@Composable
fun AppSidebarContent(
  organization: OrganizationEntity?,
  currentSection: AppSection,
  unsyncedCbmsCount: Int,
  onSelectSection: (AppSection) -> Unit,
  onSwitchOrganization: () -> Unit,
  modifier: Modifier = Modifier
) {
  Column(
    modifier = modifier
      .background(NavyDeep)
      .statusBarsPadding()
      .navigationBarsPadding()
  ) {
    NepaliFlagRibbonBar()
    Column(
      modifier = Modifier
        .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
      Text(
        text = "Handle My Business",
        style = MaterialTheme.typography.titleMedium,
        color = Color.White,
        fontWeight = FontWeight.Bold
      )
      Text(
        text = "IRD-Compliant Accounting",
        style = MaterialTheme.typography.bodySmall,
        color = Color.White.copy(alpha = 0.68f)
      )
      if (organization != null) {
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
          color = NavyContainer,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier.fillMaxWidth()
        ) {
          Column(modifier = Modifier.padding(10.dp)) {
            Text(
              text = organization.businessName,
              style = MaterialTheme.typography.titleSmall,
              color = Color.White,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
              Surface(
                color = if (organization.isVatRegistered) CobaltLight else AmberContainer,
                shape = RoundedCornerShape(4.dp)
              ) {
                Text(
                  text = if (organization.isVatRegistered) "VAT" else "PAN",
                  style = MaterialTheme.typography.labelSmall,
                  color = NavyDeep,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = organization.panVatNumber,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f)
              )
            }
          }
        }
      }
    }

    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

    Column(
      modifier = Modifier
        .weight(1f)
        .verticalScroll(rememberScrollState())
        .padding(vertical = 8.dp, horizontal = 10.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
      AppSection.entries.forEach { section ->
        val selected = section == currentSection
        Surface(
          color = if (selected) NavyContainer else Color.Transparent,
          shape = RoundedCornerShape(10.dp),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("nav_${section.name.lowercase()}")
            .clickable { onSelectSection(section) }
        ) {
          Row(
            modifier = Modifier
              .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
          ) {
            Icon(
              imageVector = sectionIcon(section),
              contentDescription = section.label,
              tint = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
              modifier = Modifier.size(19.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
              text = section.label,
              style = MaterialTheme.typography.bodyMedium,
              fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
              color = if (selected) Color.White else Color.White.copy(alpha = 0.82f)
            )
          }
        }
      }
    }

    HorizontalDivider(color = Color.White.copy(alpha = 0.10f))

    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      if (organization != null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = if (organization.cbmsEnabled && unsyncedCbmsCount > 0) Icons.Filled.Sync else Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = if (organization.cbmsEnabled && unsyncedCbmsCount > 0) Color(0xFFFBBF24) else Color(0xFF34D399),
            modifier = Modifier.size(16.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = when {
              !organization.cbmsEnabled -> "Offline SQLite · Data stays on device"
              unsyncedCbmsCount > 0 -> "$unsyncedCbmsCount bill(s) waiting for IRD CBMS"
              else -> "IRD CBMS synced"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.78f)
          )
        }
      }

      Surface(
        color = NavyContainer,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("switch_organization_button")
          .clickable(onClick = onSwitchOrganization)
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically
        ) {
          Icon(
            imageVector = Icons.Filled.SwapHoriz,
            contentDescription = "Switch organization",
            tint = Color.White,
            modifier = Modifier.size(18.dp)
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = "Switch organization",
            style = MaterialTheme.typography.labelLarge,
            color = Color.White
          )
        }
      }
    }
  }
}
