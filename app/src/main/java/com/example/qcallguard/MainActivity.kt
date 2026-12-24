package com.example.qcallguard

import android.Manifest
import android.app.role.RoleManager
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import com.example.qcallguard.ai.FeatureExtractor
import com.example.qcallguard.data.AppState
import com.example.qcallguard.data.CallRecord
import com.example.qcallguard.data.LocalStore
import com.example.qcallguard.ui.CallGuardScreen

class MainActivity : ComponentActivity() {

    private lateinit var store: LocalStore
    private var appState by mutableStateOf(AppState())
    private var hasContactsPermission by mutableStateOf(false)
    private var hasScreeningRole by mutableStateOf(false)

    private val contactsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasContactsPermission = granted
        if (granted && !hasScreeningRole) {
            requestCallScreeningRole()
        }
    }

    private val roleLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        refreshPermissions()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = LocalStore(this)
        appState = store.load()
        refreshPermissions()

        setContent {
            MaterialTheme {
                CallGuardScreen(
                    state = appState,
                    hasContactsPermission = hasContactsPermission,
                    hasScreeningRole = hasScreeningRole,
                    onRequestPermissions = {
                        if (!hasContactsPermission) {
                            contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                        } else if (!hasScreeningRole) {
                            requestCallScreeningRole()
                        }
                    },
                    onToggleAi = { enabled ->
                        val updated = appState.copy(aiEnabled = enabled)
                        appState = updated
                        store.save(updated)
                    },
                    onThresholdChange = { threshold ->
                        val updated = appState.copy(blockThreshold = threshold)
                        appState = updated
                        store.save(updated)
                    },
                    onLabelRecord = { record, isSpam ->
                        handleUserFeedback(record, isSpam)
                    },
                    onClearHistory = {
                        val updated = appState.copy(records = emptyList())
                        appState = updated
                        store.save(updated)
                    },
                    onAddWhitelist = { raw ->
                        val num = FeatureExtractor.normalizeNumber(raw)
                        if (num.isNotBlank()) {
                            val updated = appState.copy(
                                whitelist = appState.whitelist + num,
                                blacklist = appState.blacklist - num
                            )
                            appState = updated
                            store.save(updated)
                        }
                    },
                    onRemoveWhitelist = { num ->
                        val updated = appState.copy(whitelist = appState.whitelist - num)
                        appState = updated
                        store.save(updated)
                    },
                    onAddBlacklist = { raw ->
                        val num = FeatureExtractor.normalizeNumber(raw)
                        if (num.isNotBlank()) {
                            val updated = appState.copy(
                                blacklist = appState.blacklist + num,
                                whitelist = appState.whitelist - num
                            )
                            appState = updated
                            store.save(updated)
                        }
                    },
                    onRemoveBlacklist = { num ->
                        val updated = appState.copy(blacklist = appState.blacklist - num)
                        appState = updated
                        store.save(updated)
                    }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        appState = store.load()
        refreshPermissions()
    }

    private fun refreshPermissions() {
        hasContactsPermission = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED

        val roleManager = getSystemService(RoleManager::class.java)
        hasScreeningRole = roleManager?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
    }

    private fun requestCallScreeningRole() {
        val roleManager = getSystemService(RoleManager::class.java) ?: return
        if (roleManager.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)
        ) {
            val intent = roleManager.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
            roleLauncher.launch(intent)
        }
    }

    private fun handleUserFeedback(record: CallRecord, isSpam: Boolean) {
        val label = if (isSpam) "spam" else "safe"
        val updatedRecords = appState.records.map { item ->
            if (item.id == record.id) item.copy(userLabel = label) else item
        }
        val num = FeatureExtractor.normalizeNumber(record.number)
        val updatedWhitelist = if (!isSpam && num.isNotBlank()) appState.whitelist + num else appState.whitelist
        val updatedBlacklist = if (isSpam && num.isNotBlank()) appState.blacklist + num else appState.blacklist

        val updated = appState.copy(
            records = updatedRecords,
            whitelist = if (isSpam) updatedWhitelist - num else updatedWhitelist,
            blacklist = if (!isSpam) updatedBlacklist - num else updatedBlacklist
        )
        appState = updated
        store.save(updated)
    }
}
