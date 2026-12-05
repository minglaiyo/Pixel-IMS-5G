package dev.bluehouse.enablevolte
import dev.bluehouse.enablevolte.Localize

import android.app.Application
import android.os.Build.VERSION
import android.os.Build.VERSION_CODES
import android.telephony.CarrierConfigManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CheckStatus { PASS, FAIL, WARN, UNKNOWN }

/** What the user can do about a check that did not pass. */
enum class FixAction {
    NONE,
    ENABLE_VOLTE,
    ENABLE_VONR,
    SET_NR_ARCHITECTURE,
    OPEN_BANDS,
    INSTALL_MODEM_PATCH,
    RESTART_IMS,
    OPEN_EXPERT,
}

/**
 * One thing that has to be true for 5G to work, and what to do when it is not.
 *
 * The app has always been able to test each of these. What it never did was
 * put them in order and say which one is the reason.
 *
 * Copy lives in string resources because a ViewModel cannot call stringResource:
 * titleRes/detailRes/fixLabelRes are R.string ids, resolved in HomeCheck.
 * detailArgRes resolves one nested resource (the NR mode label); detailArg carries
 * runtime data (locked band list); detailText wins for runtime patch messages
 * that no resource can cover.
 */
data class ReadinessCheck(
    val id: String,
    val titleRes: Int,
    val detailRes: Int,
    val detailArgRes: Int? = null,
    val detailArg: String? = null,
    val detailText: String? = null,
    val status: CheckStatus,
    val fix: FixAction = FixAction.NONE,
    val fixLabelRes: Int? = null,
    val blocking: Boolean = true,
)

data class SetupState(
    val loading: Boolean = true,
    val busyFix: FixAction? = null,
    val checks: List<ReadinessCheck> = emptyList(),
    val carrier: String = "",
    val noteRes: Int? = null,
    val noteArg: String? = null,
    val noteArgRes: Int? = null,
    val checkedAt: Long = 0,
    val refreshing: Boolean = false,
) {
    val blocking = checks.filter { it.blocking }
    val passed = blocking.count { it.status == CheckStatus.PASS }
    val total = blocking.size
    val ready = total > 0 && passed == total

    /** The first thing standing in the way, which is the only one worth leading with. */
    val firstProblem: ReadinessCheck? = checks.firstOrNull { it.blocking && it.status == CheckStatus.FAIL }
}

/**
 * Reads setup settings and observed connection state for this SIM.
 *
 * Settings and connection evidence are separate: a missing NR link does not
 * establish that the modem or network rejected it. Fix actions address only
 * the setting each check actually observed.
 */
class SetupViewModel(
    application: Application,
    private val subId: Int,
) : AndroidViewModel(application) {
    private val moder = SubscriptionModer(application, subId)
    private val carrierModer = CarrierModer(application)

    private val _state = kotlinx.coroutines.flow.MutableStateFlow(SetupState())
    val state: kotlinx.coroutines.flow.StateFlow<SetupState> = _state

    private var checkJob: Job? = null

    init {
        refresh()
    }

    fun refresh() {
        // A newer refresh supersedes an older one rather than racing it to the state.
        checkJob?.cancel()
        checkJob = viewModelScope.launch {
            _state.value = _state.value.copy(loading = _state.value.checks.isEmpty(), refreshing = true)
            val result = withContext(Dispatchers.IO) { runChecks() }
            _state.value = _state.value.copy(loading = false, checks = result.first, carrier = result.second,
                checkedAt = System.currentTimeMillis(), busyFix = null, refreshing = false)
        }
    }

    fun applyFix(action: FixAction) {
        if (action == FixAction.NONE || _state.value.busyFix != null) return
        _state.value = _state.value.copy(busyFix = action)
        viewModelScope.launch {
            val (noteRes, noteArg, noteArgRes) = withContext(Dispatchers.IO) {
                runCatching {
                    when (action) {
                        FixAction.ENABLE_VOLTE -> {
                            moder.updateCarrierConfig(CarrierConfigManager.KEY_CARRIER_VOLTE_AVAILABLE_BOOL, true)
                            moder.restartIMSRegistration()
                            Localize.tr("VoLTE switched on. IMS is re-registering.")
                        }
                        FixAction.ENABLE_VONR -> {
                            moder.updateCarrierConfig(CarrierConfigManager.KEY_VONR_ENABLED_BOOL, true)
                            moder.updateCarrierConfig(CarrierConfigManager.KEY_VONR_SETTING_VISIBILITY_BOOL, true)
                            moder.restartIMSRegistration()
                            Localize.tr("VoNR switched on.")
                        }
                        FixAction.SET_NR_ARCHITECTURE -> {
                            moder.updateCarrierConfig(
                                CarrierConfigManager.KEY_CARRIER_NR_AVAILABILITIES_INT_ARRAY,
                                intArrayOf(
                                    CarrierConfigManager.CARRIER_NR_AVAILABILITY_NSA,
                                    CarrierConfigManager.CARRIER_NR_AVAILABILITY_SA,
                                ),
                            )
                            Localize.tr("NR set to NSA and SA.")
                        }
                        // The modem patch is never applied from here: it goes through
                        // RegionalPatchViewModel and its confirmation dialog.
                        FixAction.RESTART_IMS -> {
                            moder.restartIMSRegistration()
                            Localize.tr("IMS registration restarted.")
                        }
                        else -> Triple<Int?, String?, Int?>(null, null, null)
                    }
                }.getOrElse {
                    Triple(R.string.setup_fix_failed, it.message,
                        if (it.message == null) R.string.setup_fix_failed_fallback else null)
                }
            }
            _state.value = _state.value.copy(noteRes = noteRes, noteArg = noteArg, noteArgRes = noteArgRes)
            refresh()
        }
    }

    fun dismissNote() {
        _state.value = _state.value.copy(noteRes = null, noteArg = null, noteArgRes = null)
    }

    private fun runChecks(): Pair<List<ReadinessCheck>, String> {
        val out = mutableListOf<ReadinessCheck>()
        val carrier = runCatching { moder.carrierName }.getOrNull().orEmpty()
        val rootMode = PrivilegeManager.activeMode == PrivilegeMode.ROOT

        val privileged = runCatching {
            ReadinessRules.hasAccess(
                rootMode = rootMode,
                rootReady = rootMode && PrivilegeManager.isRootReady(),
                // Only asked in Shizuku mode: the check can raise a permission prompt.
                shizukuGranted = !rootMode && checkShizukuPermission(0) == ShizukuStatus.GRANTED,
            )
        }.getOrDefault(false)

        out += ReadinessCheck(
            id = "privilege",
            title = if (rootMode) Localize.tr("Root access") else Localize.tr("Shizuku access"),
            detail = if (privileged) {
                if (rootMode) Localize.tr("Root service connected") else Localize.tr("Shizuku permission granted")
            } else {
                Localize.tr("Not connected. Nothing below can be read or changed without it.")
            },
            status = if (privileged) CheckStatus.PASS else CheckStatus.FAIL,
        )
        if (!privileged) return out to carrier

        val supportsIms = runCatching { carrierModer.deviceSupportsIMS }.getOrDefault(false)
        out += ReadinessCheck(
            id = "ims",
            title = Localize.tr("Device supports IMS"),
            detail = if (supportsIms) Localize.tr("Reported by the platform") else Localize.tr("This device does not report IMS support"),
            status = if (supportsIms) CheckStatus.PASS else CheckStatus.FAIL,
        )

        val volte = runCatching { moder.isVoLteConfigEnabled }.getOrDefault(false)
        out += ReadinessCheck(
            id = "volte",
            title = Localize.tr("VoLTE enabled"),
            detail = if (volte) Localize.tr("Carrier configuration allows LTE calling. IMS registration is checked separately.") else Localize.tr("Carrier configuration disables LTE calling."),
            status = if (volte) CheckStatus.PASS else CheckStatus.FAIL,
            fix = if (volte) FixAction.NONE else FixAction.ENABLE_VOLTE,
            fixLabel = if (volte) null else Localize.tr("Enable VoLTE"),
        )

        val nrIndex = runCatching { moder.nrAvailabilityIndex }.getOrDefault(0)
        val nrLabel = when (nrIndex) {
            1 -> "NSA"
            2 -> "SA"
            3 -> Localize.tr("NSA and SA")
            else -> "off"
        }
        out += ReadinessCheck(
            id = "nr_mode",
            title = "5G mode",
            detail = if (nrIndex == 0) Localize.tr("NR is switched off in carrier config") else "Set to $nrLabel",
            status = if (nrIndex == 0) CheckStatus.FAIL else CheckStatus.PASS,
            fix = if (nrIndex == 0) FixAction.SET_NR_ARCHITECTURE else FixAction.NONE,
            fixLabel = if (nrIndex == 0) Localize.tr("Set NSA + SA") else null,
        )

        val bands = runCatching { moder.getBandSelection() }.getOrNull()
        val nrLocked = bands?.nrBands?.isNotEmpty() == true
        out += ReadinessCheck(
            id = "bands",
            title = Localize.tr("Band selection"),
            detail = when {
                bands == null -> Localize.tr("Could not read the current selection")
                !nrLocked -> "No NR lock — the modem may use any band it is given"
                else -> "Locked to ${bands.nrBands.joinToString(", ") { "n$it" }}"
            },
            detailArg = if (nrLocked) bands?.nrBands?.joinToString(", ") { "n$it" } else null,
            status = when {
                bands == null -> CheckStatus.UNKNOWN
                else -> CheckStatus.PASS
            },
            fix = FixAction.OPEN_BANDS,
            fixLabel = Localize.tr("Choose bands"),
            blocking = false,
        )

        if (VERSION.SDK_INT >= VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val vonr = runCatching { moder.isVoNrConfigEnabled }.getOrDefault(false)
            out += ReadinessCheck(
                id = "vonr",
                title = Localize.tr("VoNR setting"),
                detail = if (vonr) Localize.tr("Carrier configuration allows voice over 5G; registration is checked separately.") else "Optional — only matters for voice on standalone 5G",
                status = if (vonr) CheckStatus.PASS else CheckStatus.WARN,
                fix = if (vonr) FixAction.NONE else FixAction.ENABLE_VONR,
                fixLabel = if (vonr) null else Localize.tr("Enable VoNR"),
                blocking = false,
            )
        }

        if (rootMode) {
            val patch = runCatching { PrivilegeManager.getRegionalModemPatchStatus() }.getOrNull()
            // Runtime patch.message survives only via detailText: no resource can cover it.
            val patchDetailText = patch?.takeIf {
                it.supported && it.installed && !it.active && !it.rebootRequired && !it.removalPending
            }?.message?.takeIf { it.isNotBlank() }
            out += ReadinessCheck(
                id = "patch",
                title = Localize.tr("Modem region patch"),
                detail = when {
                    patch == null -> Localize.tr("Could not read the patch state")
                    !patch.supported -> Localize.tr("Not applicable to this device")
                    patch.removalPending -> "Removal is pending — reboot to finish"
                    patch.installed && patch.rebootRequired -> Localize.tr("Installed. Reboot for the modem to load it")
                    patch.installed && patch.active -> Localize.tr("Patched carrier database mounted")
                    patch.installed -> patch.message.ifBlank { Localize.tr("Installed but inactive") }
                    !patch.magiskAvailable -> Localize.tr("No Magisk, KernelSU or APatch was found, so the systemless patch cannot be installed")
                    !patch.sourceAvailable -> Localize.tr("This firmware's modem database could not be read, so there is nothing to patch")
                    else -> Localize.tr("Not installed. This optional compatibility patch changes the modem carrier mapping; it does not guarantee 5G attachment.")
                },
                detailText = patchDetailText,
                status = ReadinessRules.patchStatus(patch),
                fix = if (patch != null && ReadinessRules.canInstallPatch(patch)) FixAction.INSTALL_MODEM_PATCH else FixAction.NONE,
                fixLabel = if (patch != null && ReadinessRules.canInstallPatch(patch)) Localize.tr("Apply patch") else null,
            )
        } else {
            out += ReadinessCheck(
                id = "patch",
                title = Localize.tr("Modem region patch"),
                detail = Localize.tr("Installing this compatibility patch requires root. Shizuku can read and adjust supported Android settings."),
                status = CheckStatus.WARN,
                blocking = false,
            )
        }

        return out to carrier
    }

    companion object {
        fun factory(
            application: Application,
            subId: Int,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = SetupViewModel(application, subId) as T
            }
    }
}
