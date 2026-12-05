package dev.bluehouse.enablevolte
import dev.bluehouse.enablevolte.Localize

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.wifi.IWifiManager
import android.os.IBinder
import android.os.ServiceManager
import android.util.Log
import androidx.annotation.StringRes
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ipc.RootService
import rikka.shizuku.ShizukuBinderWrapper
import java.util.concurrent.TimeUnit

enum class PrivilegeMode {
    SHIZUKU,
    ROOT,
}

object PrivilegeManager {
    private const val TAG = "PrivilegeManager"
    private const val PREFS = "pixel_ims_privilege"
    private const val MODE = "mode"

    @Volatile
    private var rootBridge: IPrivilegedService? = null
    private var rootConnection: ServiceConnection? = null
    private val rootRequests = RootRequestQueue<RootConnectionResult>()

    private data class RootConnectionResult(
        val ready: Boolean,
        val error: String?,
        @StringRes val errorRes: Int? = null,
        val errorArgs: List<String> = emptyList(),
    )

    @Volatile
    var activeMode: PrivilegeMode = PrivilegeMode.SHIZUKU
        private set

    fun selectedMode(context: Context): PrivilegeMode? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(MODE, null)
            ?.let { runCatching { PrivilegeMode.valueOf(it) }.getOrNull() }

    fun activate(context: Context, mode: PrivilegeMode) {
        activeMode = mode
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(MODE, mode.name).apply()
        InterfaceCache.cache.clear()
    }

    fun clearMode(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(MODE).apply()
        disconnectRoot()
        InterfaceCache.cache.clear()
    }

    fun isRootReady(): Boolean = runCatching { rootBridge?.serviceUid == 0 }.getOrDefault(false)

    fun getRootSystemProperty(name: String): String? =
        if (activeMode == PrivilegeMode.ROOT && isRootReady()) {
            runCatching { rootBridge?.getAllowedSystemProperty(name) }.getOrNull()
        } else {
            null
        }

    fun setRootSystemProperty(name: String, value: String): Boolean =
        activeMode == PrivilegeMode.ROOT &&
            isRootReady() &&
            runCatching { rootBridge?.setAllowedSystemProperty(name, value) == true }.getOrDefault(false)

    fun getRootTelephonyDiagnostic(kind: String): String? {
        if (activeMode != PrivilegeMode.ROOT || !isRootReady()) return null
        return try {
            rootBridge?.getTelephonyDiagnosticSnapshot(kind)
        } catch (error: Throwable) {
            Log.w(TAG, "Root diagnostic '$kind' failed", error)
            rootBridge = null
            rootConnection = null
            InterfaceCache.cache.clear()
            null
        }
    }

    fun getRegionalModemPatchStatus(): RegionalModemPatchStatus =
        rootRegionalPatchCall { it.getRegionalModemPatchStatus() }

    fun installRegionalModemPatch(): RegionalModemPatchStatus =
        rootRegionalPatchCall { it.installRegionalModemPatch() }

    fun scheduleRegionalModemPatchRemoval(): RegionalModemPatchStatus =
        rootRegionalPatchCall { it.scheduleRegionalModemPatchRemoval() }

    /** [simPlmns] are MCC+MNC strings such as "41302". */
    fun getCapabilityPatchStatus(simPlmns: List<String>): CapabilityPatchStatus =
        rootCapabilityCall { it.getCapabilityPatchStatus(simPlmns.joinToString(",")) }

    fun installCapabilityPatch(mccs: List<String>, simPlmns: List<String>): CapabilityPatchStatus =
        rootCapabilityCall { it.installCapabilityPatch(mccs.joinToString(","), simPlmns.joinToString(",")) }

    fun scheduleCapabilityPatchRemoval(simPlmns: List<String>): CapabilityPatchStatus =
        rootCapabilityCall { it.scheduleCapabilityPatchRemoval(simPlmns.joinToString(",")) }

    private fun rootCapabilityCall(call: (IPrivilegedService) -> String): CapabilityPatchStatus {
        if (activeMode != PrivilegeMode.ROOT || !isRootReady()) {
            return CapabilityPatchStatus.unavailable(Localize.tr("Root mode is required to read the modem's capability table."))
        }
        return runCatching {
            CapabilityPatchStatus.fromJson(call(requireNotNull(rootBridge)))
        }.getOrElse {
            Log.w(TAG, "Capability patch operation failed", it)
            CapabilityPatchStatus.unavailable(it.message ?: Localize.tr("Root service operation failed."))
        }
    }

    /**
     * Writes a ZIP of radio logs into [output] from the root service. Root only: the vendor
     * RIL and modem log directories are not readable through Shizuku.
     */
    fun captureRadioLogs(
        output: android.os.ParcelFileDescriptor,
        redact: Boolean,
        includeModem: Boolean,
        modemSinceMs: Long = 0L,
    ): String {
        if (activeMode != PrivilegeMode.ROOT || !isRootReady()) {
            return org.json.JSONObject()
                .put("ok", false)
                .put("message", Localize.tr("Root access is required to read the RIL and modem logs."))
                .toString()
        }
        return requireNotNull(rootBridge) { Localize.tr("Root service is not connected") }
            .captureRadioLogs(output, redact, includeModem, modemSinceMs)
    }

    /** Airplane mode on for [offSeconds], then off, so the modem re-attaches. Root only. */
    fun cycleAirplaneMode(offSeconds: Int): String = rootModemLoggingCall { it.cycleAirplaneMode(offSeconds) }

    /** Shannon modem diagnostic logging state, as JSON from the root service. Root only. */
    fun getModemLoggingStatus(): String = rootModemLoggingCall { it.getModemLoggingStatus() }

    /** Asks the vendor logger to start or stop; the result reports what it actually did. Root only. */
    fun setModemLogging(enable: Boolean): String = rootModemLoggingCall { it.setModemLogging(enable) }

    private fun rootModemLoggingCall(block: (IPrivilegedService) -> String): String {
        val bridge = rootBridge
        if (activeMode != PrivilegeMode.ROOT || !isRootReady() || bridge == null) {
            return org.json.JSONObject()
                .put("ok", false)
                .put("state", "UNSUPPORTED")
                .put("message", Localize.tr("Root access is required to control modem logging."))
                .toString()
        }
        return block(bridge)
    }

    fun getRootVoWifiStatus(subscriptionId: Int): RootVoWifiStatus =
        rootVoWifiCall(subscriptionId) { it.getRootVoWifiStatus(subscriptionId) }

    fun applyRootVoWifiRepair(subscriptionId: Int): RootVoWifiStatus =
        rootVoWifiCall(subscriptionId) { it.applyRootVoWifiRepair(subscriptionId) }

    fun restoreRootVoWifiRepair(subscriptionId: Int): RootVoWifiStatus =
        rootVoWifiCall(subscriptionId) { it.restoreRootVoWifiRepair(subscriptionId) }

    fun setRootImsStatusBarMonitoring(
        enabled: Boolean,
        subscriptionIds: IntArray,
    ): Boolean =
        activeMode == PrivilegeMode.ROOT &&
            isRootReady() &&
            runCatching {
                rootBridge?.setImsStatusBarMonitoring(enabled, subscriptionIds) == true
            }.onFailure {
                Log.w(TAG, "Unable to update root IMS status-bar monitoring", it)
            }.getOrDefault(false)

    private fun rootVoWifiCall(
        subscriptionId: Int,
        call: (IPrivilegedService) -> String,
    ): RootVoWifiStatus {
        if (activeMode != PrivilegeMode.ROOT || !isRootReady()) {
            return RootVoWifiStatus.unavailable(subscriptionId, Localize.tr("Root mode is required."))
        }
        return runCatching {
            RootVoWifiStatus.fromJson(call(requireNotNull(rootBridge)))
        }.getOrElse {
            Log.w(TAG, "Root VoWiFi operation failed", it)
            RootVoWifiStatus.unavailable(subscriptionId, it.message ?: Localize.tr("Root service operation failed."))
        }
    }

    private fun rootRegionalPatchCall(call: (IPrivilegedService) -> String): RegionalModemPatchStatus {
        if (activeMode != PrivilegeMode.ROOT || !isRootReady()) {
            return RegionalModemPatchStatus.unavailable(Localize.tr("Root mode is required."))
        }
        return runCatching {
            RegionalModemPatchStatus.fromJson(call(requireNotNull(rootBridge)))
        }.getOrElse {
            Log.w(TAG, "Regional modem patch operation failed", it)
            RegionalModemPatchStatus.unavailable(it.message ?: Localize.tr("Root service operation failed."))
        }
    }

    fun connectRoot(
        context: Context,
        reapplyPersistedConfig: Boolean = true,
        result: (Boolean, String?) -> Unit,
    ) {
        connectRootInternal(context, reapplyPersistedConfig) { connectionResult ->
            result(connectionResult.ready, connectionResult.error)
        }
    }

    /**
     * Same as [connectRoot], but also delivers the resource ID of a static
     * error (plus its format arguments) so the UI can show a translated
     * message; [error] keeps the raw English/exception text as a fallback.
     */
    fun connectRoot(
        context: Context,
        reapplyPersistedConfig: Boolean = true,
        result: (Boolean, String?, Int?, List<String>) -> Unit,
    ) {
        connectRootInternal(context, reapplyPersistedConfig) { connectionResult ->
            result(
                connectionResult.ready,
                connectionResult.error,
                connectionResult.errorRes,
                connectionResult.errorArgs,
            )
        }
    }

    private fun connectRootInternal(
        context: Context,
        reapplyPersistedConfig: Boolean,
        result: (RootConnectionResult) -> Unit,
    ) {
        val shouldStart = rootRequests.enqueue { connectionResult ->
            result(connectionResult)
        }
        if (!shouldStart) {
            return
        }
        if (isRootReady()) {
            completeRootConnection(context, reapplyPersistedConfig)
            return
        }
        // Verify a root shell before queuing a RootService bind. KernelSU authorizes the app
        // UID in its manager; a denied shell must not leave libsu's service bind pending.
        requestRootShell(context, reapplyPersistedConfig)
    }

    private fun requestRootShell(
        context: Context,
        reapplyPersistedConfig: Boolean,
    ) {
        Thread {
            val opened = runCatching {
                Shell.Builder.create()
                    .setContext(context.applicationContext)
                    .setTimeout(30)
                    .build(*rootShellCommand())
            }
            context.mainExecutor.execute {
                val shell = opened.getOrNull()
                if (shell?.isRoot != true) {
                    Thread { runCatching { shell?.waitAndClose(2, TimeUnit.SECONDS) } }.start()
                    Log.w(TAG, "Root shell startup failed", opened.exceptionOrNull())
                    val shellFailure = opened.exceptionOrNull()?.message ?: "su did not return UID 0"
                    finishRootConnection(
                        ready = false,
                        error = Localize.tr("Root shell could not start. Enable Superuser for Pixel IMS 5G in your root ") +
                            Localize.tr("manager and retry. ") + (opened.exceptionOrNull()?.message ?: Localize.tr("su did not return UID 0")),
                    )
                    return@execute
                }
                bindRootService(context, reapplyPersistedConfig, shell)
            }
        }.start()
    }

    private fun bindRootService(
        context: Context,
        reapplyPersistedConfig: Boolean,
        shell: Shell,
    ) {
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, service: IBinder) {
                rootBridge = IPrivilegedService.Stub.asInterface(service)
                val ready = isRootReady()
                Log.i(TAG, "Root service connected: component=$name ready=$ready")
                if (!ready) rootBridge = null
                if (ready) {
                    completeRootConnection(context, reapplyPersistedConfig)
                } else {
                    finishRootConnection(false, Localize.tr("The root service did not start as UID 0"))
                }
            }

            override fun onServiceDisconnected(name: ComponentName) {
                Log.w(TAG, "Root service disconnected: $name")
                rootBridge = null
                rootConnection = null
                InterfaceCache.cache.clear()
                finishRootConnection(false, Localize.tr("Root service disconnected before setup completed"))
            }

            override fun onNullBinding(name: ComponentName) {
                rootBridge = null
                rootConnection = null
                finishRootConnection(
                    false,
                    Localize.tr("The root shell was verified, but the root service returned no Binder. Check the root manager ") +
                        Localize.tr("profile and service startup logs."),
                )
            }

            override fun onBindingDied(name: ComponentName) {
                Log.w(TAG, "Root service binding died: $name")
                rootBridge = null
                rootConnection = null
                InterfaceCache.cache.clear()
                finishRootConnection(false, Localize.tr("Root service binding died before setup completed"))
            }
        }
        rootConnection = connection
        runCatching {
            val intent = Intent(context, PrivilegedService::class.java)
            // Execute the launch task on the verified shell; RootService.bind() would create
            // another main shell using libsu's direct Runtime.exec("su") path.
            val task = RootService.bindOrTask(intent, context.mainExecutor, connection)
            Thread {
                try {
                    if (task != null) shell.execTask(task)
                } catch (error: Exception) {
                    Log.w(TAG, "Root service launch failed", error)
                    context.mainExecutor.execute {
                        runCatching { RootService.unbind(connection) }
                        finishRootConnection(
                            false,
                            "Root service launch failed: ${error.message}",
                            R.string.root_service_launch_failed,
                            listOf(error.message.orEmpty()),
                        )
                    }
                } finally {
                    runCatching { shell.waitAndClose(2, TimeUnit.SECONDS) }
                }
            }.start()
        }.onFailure {
            Thread { runCatching { shell.waitAndClose(2, TimeUnit.SECONDS) } }.start()
            Log.w(TAG, "Unable to bind root service", it)
            rootConnection = null
            finishRootConnection(false, it.message ?: Localize.tr("Unable to request root access"))
        }
    }

    private fun completeRootConnection(
        context: Context,
        reapplyPersistedConfig: Boolean,
    ) {
        if (!reapplyPersistedConfig) {
            finishRootConnection(true, null)
            return
        }
        Thread {
            val reapplied = runCatching {
                RootCarrierConfigPersistence.reapplyAll(context.applicationContext)
            }.onFailure {
                Log.w(TAG, "Unable to reapply the saved Root CarrierConfig profile", it)
            }.getOrDefault(false)
            context.mainExecutor.execute {
                finishRootConnection(
                    true,
                    if (reapplied) null else Localize.tr("The saved Root SIM profile could not be fully reapplied"),
                )
            }
        }.start()
    }

    private fun finishRootConnection(
        ready: Boolean,
        error: String?,
        @StringRes errorRes: Int? = null,
        errorArgs: List<String> = emptyList(),
    ) {
        if (!ready) {
            rootBridge = null
            rootConnection = null
            InterfaceCache.cache.clear()
        }
        val connectionResult = RootConnectionResult(ready, error, errorRes, errorArgs)
        rootRequests.complete(connectionResult).forEach { callback -> callback(connectionResult) }
    }

    fun disconnectRoot() {
        rootConnection?.let { runCatching { RootService.unbind(it) } }
        rootConnection = null
        rootBridge = null
        finishRootConnection(false, Localize.tr("Root service was disconnected"))
    }

    fun getPrivilegedWifiState(): Int =
        when (activeMode) {
            PrivilegeMode.ROOT ->
                requireNotNull(rootBridge) { Localize.tr("Root service is not connected") }.wifiEnabledState
            PrivilegeMode.SHIZUKU ->
                shizukuWifiService().wifiEnabledState
        }

    fun setPrivilegedWifiEnabled(enabled: Boolean): Boolean =
        when (activeMode) {
            PrivilegeMode.ROOT ->
                requireNotNull(rootBridge) { Localize.tr("Root service is not connected") }.setWifiEnabled(enabled)
            PrivilegeMode.SHIZUKU ->
                shizukuWifiService().setWifiEnabled("com.android.shell", enabled)
        }

    private fun shizukuWifiService(): IWifiManager {
        val directBinder = ServiceManager.getService(Context.WIFI_SERVICE)
            ?: error(Localize.tr("Wi-Fi service is unavailable"))
        return IWifiManager.Stub.asInterface(ShizukuBinderWrapper(directBinder))
    }

    fun wrapService(name: String, directBinder: IBinder): IBinder =
        when (activeMode) {
            PrivilegeMode.ROOT ->
                rootBridge?.getSystemService(name)
                    ?: error(Localize.tr("Root service is not connected"))
            PrivilegeMode.SHIZUKU -> ShizukuBinderWrapper(directBinder)
        }
}
