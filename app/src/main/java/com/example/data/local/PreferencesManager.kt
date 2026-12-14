package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore by preferencesDataStore(name = "hmb_prefs")

class PreferencesManager(private val context: Context) {
  private val activeOrgKey = longPreferencesKey("active_org_id")
  private val deviceIdKey = stringPreferencesKey("device_id")
  private val lastAutoBackupDateKey = stringPreferencesKey("last_auto_backup_date")

  val activeOrgIdFlow: Flow<Long?> = context.dataStore.data.map { prefs ->
    prefs[activeOrgKey]?.takeIf { it > 0L }
  }

  suspend fun setActiveOrgId(orgId: Long?) {
    context.dataStore.edit { prefs ->
      if (orgId == null || orgId <= 0L) {
        prefs.remove(activeOrgKey)
      } else {
        prefs[activeOrgKey] = orgId
      }
    }
  }

  suspend fun getOrCreateDeviceId(): String {
    val existing = context.dataStore.data.first()[deviceIdKey]
    if (!existing.isNullOrBlank()) return existing
    val raw = UUID.randomUUID().toString().uppercase().replace("-", "").take(16)
    val formatted = "${raw.substring(0, 4)}-${raw.substring(4, 8)}-${raw.substring(8, 12)}-${raw.substring(12, 16)}"
    context.dataStore.edit { prefs -> prefs[deviceIdKey] = formatted }
    return formatted
  }

  suspend fun getLastAutoBackupDate(): String? {
    return context.dataStore.data.first()[lastAutoBackupDateKey]
  }

  suspend fun setLastAutoBackupDate(dateStr: String) {
    context.dataStore.edit { prefs -> prefs[lastAutoBackupDateKey] = dateStr }
  }
}
