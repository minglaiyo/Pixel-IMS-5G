package dev.bluehouse.enablevolte
import dev.bluehouse.enablevolte.Localize

import androidx.annotation.StringRes

enum class ChangelogTone {
    FEATURE,
    IMPROVEMENT,
    FIX,
    IMPORTANT,
}

data class ChangelogItem(
    @StringRes val titleRes: Int,
    @StringRes val detailRes: Int,
    val tone: ChangelogTone,
    // Runtime-only fallback: fromReleaseNotes() parses release notes at runtime,
    // which cannot map to a string resource. Catalog items leave these null.
    val titleText: String? = null,
    val detailText: String? = null,
)

data class InstalledChangelog(
    val version: String,
    val items: List<ChangelogItem>,
)

object ReleaseChangelogCatalog {
    fun forVersion(version: String): InstalledChangelog? =
        when (version.removePrefix("v")) {
            "2.3" ->
                InstalledChangelog(
                    version = "2.3",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("Fix 5G on this device"),
                            detail = Localize.tr("One button on Home first checks whether this phone tells the tower it has 5G bands, then turns on VoLTE, VoNR, the LTE+ icon, LTE+ and 5G NSA + SA and installs only the modem patches this phone needs."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Pixel 10 Pro XL 5G fixed"),
                            detail = Localize.tr("The Pixel 10 hid its 5G bands from Sri Lankan networks because the modem's capability table had no entry for them. The new 5G band patch adds the country to a 5G profile. Field-tested on Dialog n78: 5G NSA with B1 + B3 + B41 + n78, up to 535 Mbps."),
                            tone = ChangelogTone.IMPORTANT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Manual patches"),
                            detail = Localize.tr("Install the original carrier database fix, the new 5G band patch, or both, and remove either one. Both are systemless and need a reboot."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Clear Glass design"),
                            detail = Localize.tr("A new iOS-style look across the app: Inter type, system colours, inset grouped lists and native-feeling controls."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Pixel 10 one-button field run"),
                            detail = Localize.tr("Field Test can run a 5-minute 5G test on a Pixel 10 with modem logs, speed tests and signal samples, saved to one ZIP."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Thank you, and fund this project"),
                            detail = "Special thanks to Sanjana Perera of S & R Technologies and Cellular for lending his Pixel 10 Pro XL. A Fund this project section with LankaQR is in About.",
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                    ),
                )
            "2.2.9" ->
                InstalledChangelog(
                    version = "2.2.9",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("Clearer radio log summary"),
                            detail = Localize.tr("The 5G and EN-DC timeline now lists only real changes: NR advertised and EN-DC available per SIM with the serving channel, 5G state transitions and status-bar 5G changes. Ordinary registration lines no longer appear as false events."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Last boot and capability log timing"),
                            detail = Localize.tr("The capture shows when the phone last booted and marks each modem capability log as at, since or before the last boot, so a capability written during startup is easy to spot."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Pixel 10 Pro XL 5G is still under investigation"),
                            detail = Localize.tr("This release improves the diagnostic capture; it does not fix the Pixel 10 Pro XL staying on LTE where other phones get 5G."),
                            tone = ChangelogTone.IMPORTANT,
                        ),
                    ),
                )
            "2.2.8" ->
                InstalledChangelog(
                    version = "2.2.8",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("Radio log capture in Field Test"),
                            detail = Localize.tr("A new root-only option saves the vendor RIL logs (sit-ril), the modem's capability logs, the radio log buffer and telephony state to a ZIP in Downloads, with a Share button. It is read-only and never changes a setting."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("See why 5G was not added"),
                            detail = Localize.tr("The capture shows the modem's EN-DC capability events with their cause codes and decodes each capability log into the LTE and 5G band combinations the phone offered the network."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Identifiers redacted by default"),
                            detail = Localize.tr("IMSI, ICCID, IMEI, phone numbers and IP addresses are masked before anything leaves the app. Binary RIL files that cannot be redacted are skipped while redaction is on."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Pixel 10 Pro XL 5G is still under investigation"),
                            detail = Localize.tr("This release adds the tool to diagnose it; it does not fix the Pixel 10 Pro XL staying on LTE where other phones get 5G."),
                            tone = ChangelogTone.IMPORTANT,
                        ),
                    ),
                )
            "2.2.7" ->
                InstalledChangelog(
                    version = "2.2.7",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("Liquid Glass redesign"),
                            detail = Localize.tr("A completely new Home and Network design with translucent glass panels, clear typography and plain-language explanations, in light and dark."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Live carrier aggregation, in plain sight"),
                            detail = Localize.tr("Network shows every current LTE CA carrier with its own band, channel, PCI, bandwidth and signal readings. Totals follow the carriers reported in each sample, so 3 to 2 to 1 carriers update immediately; Android's retained summary is labelled separately."),
                            tone = ChangelogTone.FEATURE,
                        ),
                        ChangelogItem(
                            title = "5G anchor and NR status that tells the truth",
                            detail = Localize.tr("Separates the LTE anchor, an active 5G carrier and nearby cells. When the network advertises 5G but the modem reports EN-DC unavailable, the monitor says 5G advertised, LTE only, instead of implying a 5G connection."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Clean carrier names"),
                            detail = Localize.tr("Fixes the raw Android service-state text and the numeric 413-02 title; carriers show as Dialog, SLT-MOBITEL and so on."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Home focused on setup"),
                            detail = Localize.tr("Home now holds access, enabled settings and modem compatibility. Live connection, signal and CA readings live on Network."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("More Tensor Pixels for the modem patch"),
                            detail = Localize.tr("Adds Pixel 8a, Pixel 9a, Pixel 10 and Pixel 10a to the validated device list. The installer still validates each phone's own modem database first."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Pixel 10 Pro XL 5G is still under investigation"),
                            detail = Localize.tr("The modem patch is active and the phone advertises n78 capability, but some Pixel 10 Pro XL users still stay on LTE where other phones get 5G. This release does not fix that yet."),
                            tone = ChangelogTone.IMPORTANT,
                        ),
                    ),
                )
            "2.2.6" ->
                InstalledChangelog(
                    version = "2.2.6",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("KernelSU and Magisk root compatibility"),
                            detail = Localize.tr("Includes the working 2.2.5 root startup, queued permission requests and Binder identity fixes. KernelSU mounts only cfg.db at boot without a metamodule; Magisk keeps its existing module path."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Verified mount and firmware revalidation"),
                            detail = Localize.tr("Preserves read-only single-file mounting, hash and SELinux checks, rollback on failure, and clear active or stale patch status after firmware updates."),
                            tone = ChangelogTone.IMPROVEMENT,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Accurate field-test callback status"),
                            detail = Localize.tr("Includes the 2.2.1 fix distinguishing failed callback registration from successful registration with no events. Timed polling remains the primary evidence when callbacks are unavailable."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Precise field-test evidence warnings"),
                            detail = Localize.tr("Includes the 2.2.1 fix separating missing serving cells, conflicting CellInfo and unmatched device-global physical channels, without treating another SIM's evidence as selected-SIM proof."),
                            tone = ChangelogTone.FIX,
                        ),
                    ),
                )
            "2.2.5" ->
                InstalledChangelog(
                    version = "2.2.5",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("KernelSU works without a metamodule"),
                                detail = Localize.tr("The regional modem patch now mounts only cfg.db at boot through KernelSU's native module support. No directory overlay or mounting metamodule is required."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Verified read-only single-file mount"),
                                detail = Localize.tr("The boot script verifies the source and target, remounts the bind read-only, records its status, and rolls back instead of leaving a partial mount when validation fails."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Clearer patch state after firmware updates"),
                                detail = Localize.tr("Setup now distinguishes an active patch from a staged or stale module and offers Revalidate when the modem database must be rebuilt for the current firmware."),
                                tone = ChangelogTone.FIX,
                            ),
                        ),
                )
            "2.2.1" ->
                InstalledChangelog(
                    version = "2.2.1",
                    items = listOf(
                        ChangelogItem(
                            title = Localize.tr("Accurate field-test callback status"),
                            detail = Localize.tr("A failed callback registration is no longer described as successful. Timed polling remains the primary evidence when callbacks are unavailable."),
                            tone = ChangelogTone.FIX,
                        ),
                        ChangelogItem(
                            title = Localize.tr("Clearer evidence warnings"),
                            detail = Localize.tr("Reports distinguish missing serving-cell observations, conflicting CellInfo, and unmatched device-global physical channels. An unrelated physical-channel snapshot no longer implies a CellInfo conflict."),
                            tone = ChangelogTone.FIX,
                        ),
                    ),
                )
            "2.2.0" ->
                InstalledChangelog(
                    version = "2.2.0",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Liquid glass, light and dark"),
                                detail = Localize.tr("Panels are now translucent glass over a lit background, with a specular rim and highlight. The floating tab bar has a glass lens that slides between tabs. A new button in the top bar switches between System, Light and Dark."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("The modem patch leads Home for root users"),
                                detail = Localize.tr("As soon as root is granted, the 5G regional modem patch is the first card on Setup, with its prerequisites checked and one install button. Once active it shrinks to a single line."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("KernelSU and APatch"),
                                detail = Localize.tr("The regional modem patch now installs with KernelSU (with a mounting metamodule such as mountify) and APatch, not only Magisk."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Reapply after reboot (Shizuku)"),
                                detail = Localize.tr("An opt-in switch on SIM Config saves your changes and reapplies them once Shizuku is running after a reboot."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("No more crash when applying a setting on Android 17"),
                                detail = Localize.tr("Android 17 QPR2 changed a system call the app made after every change, which crashed the app even though the setting had applied. That call is now handled safely."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Settings no longer report 'did not accept' by mistake"),
                                detail = Localize.tr("The app checked the result before Android had finished applying it. It now waits for the change to land."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Modem patch installs on Android 15 builds that refused it"),
                                detail = Localize.tr("The installer failed with 'Unable to find app for caller' when opening the modem database as root. Failures are now shown on the card instead of doing nothing."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("NSA 5G counts as connected"),
                                detail = Localize.tr("Setup no longer reports 5G as failing while the phone is on NSA 5G."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("The modem patch always asks first"),
                                detail = Localize.tr("Every install, from any screen, now goes through the confirmation dialog."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "2.1.0" ->
                InstalledChangelog(
                    version = "2.1.0",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("The app opens on the answer"),
                                detail = Localize.tr("A new Setup screen tells you whether 5G is working on this SIM and, if it is not, which single thing is blocking it. No more hunting through twenty switches to find the one that matters."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("One-tap fixes"),
                                detail = Localize.tr("Each failing check carries the action that addresses it: enable VoLTE, set NR to NSA and SA, enable VoNR, apply the Magisk modem patch, restart IMS, or open band selection."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Checks run in order"),
                                detail = "There is no point telling you the modem refused EN-DC if VoLTE was never switched on. The last two checks are outcomes rather than settings — whether an NR cell is actually registered, and whether IMS registered.",
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("The panels are visible now"),
                                detail = "2.0 shipped the glass panels far too faint to see. The design was ported from a web prototype that had a background blur behind every panel, which Android cannot do — so the panels now carry the contrast themselves.",
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Nothing was removed"),
                                detail = Localize.tr("Every individual carrier config switch is one tap away under Expert settings, and the previous overview screen is still there."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "2.0.0" ->
                InstalledChangelog(
                    version = "2.0.0",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Live network monitor"),
                                detail = Localize.tr("A new Network tab samples the radio every three seconds instead of taking one reading when you open a page. Serving cell, LTE anchor on NSA, and every neighbour cell in view, sorted by strength."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Signal history"),
                                detail = Localize.tr("A rolling plot of the last ninety samples with min, mean and max. A dropout has a shape - a cliff is a handover, a slow slide is you walking away from the cell."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Cell log"),
                                detail = Localize.tr("Handovers, band changes, NR leg up and down, service loss and sudden signal drops, each timestamped. Only real transitions are recorded, not every sample."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Full parameter grid"),
                                detail = Localize.tr("PCI, EARFCN and NR-ARFCN, TAC, cell ID, RSRQ, SINR, CSI-RSRP, CSI-SINR, RSSI, CQI, bandwidth and timing advance, all on one screen."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Rebuilt interface"),
                                detail = Localize.tr("A new design: a lit navy ground with frosted panels, an animated swept-arc gauge for the headline reading, and Chakra Petch and JetBrains Mono shipping with the app so measurements are set in a real fixed-width face."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Nothing was removed"),
                                detail = Localize.tr("The attach trace, physical channels, registry event log and CarrierConfig diff are all still there, now one tap away under Deep diagnostics on the Network tab."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "1.0.9" ->
                InstalledChangelog(
                    version = "1.0.9",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("A completely new look"),
                                detail = Localize.tr("The violet and cyan glass theme is gone. The app now uses a neutral instrument palette: grey structure, one blue accent, and colour reserved for signal state so a green reading actually means something."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Readings are monospaced"),
                                detail = Localize.tr("Band numbers, NRARFCN, PCI, signal measurements, and the event log now use a fixed-width face, so digits stay in their columns instead of shifting sideways as a live reading updates."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Organised, not cluttered"),
                                detail = Localize.tr("Settings rows no longer each float in their own card. Related controls are grouped into panels with dividers, so SIM Config reads as four decisions rather than twenty loose switches."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Navigation bar redesigned"),
                                detail = Localize.tr("The floating rounded pill is now a flush bar with a hairline above it, and the bouncing icon animation is gone."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Better light mode"),
                                detail = Localize.tr("Signal colours are tuned separately for light and dark instead of sharing one value, so nothing is washed out on a white background."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Pages open faster"),
                                detail = Localize.tr("The entrance animation on every page header has been removed. It delayed the first reading by about four tenths of a second each time you opened a page."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                        ),
                )
            "1.0.8" ->
                InstalledChangelog(
                    version = "1.0.8",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Switches tell the truth"),
                                detail = Localize.tr("Every SIM Config switch now waits for the device to confirm the change and reads the value back. A setting the modem refuses reports why instead of quietly showing itself as on."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("No more freezing on toggle"),
                                detail = Localize.tr("Applying a setting no longer runs on the interface thread, so the app stays responsive and cannot hang while a root or Shizuku write is in progress."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Settings survive rotation"),
                                detail = Localize.tr("Rotating the phone or switching between light and dark no longer discards the SIM Config page or interrupts a change that is still being applied."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Tidier SIM Config page"),
                                detail = Localize.tr("Controls are grouped into Network, Calling, and Status bar sections instead of one long list, and each one shows when it is applying."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Faster page load"),
                                detail = Localize.tr("The page reads the carrier configuration once rather than around thirty times, and no longer scans every configuration field it never used."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Please re-check your settings"),
                                detail = Localize.tr("Every SIM Config control was rewritten in this release. Open SIM Config once after updating and confirm your VoLTE, VoNR, and band choices still read correctly."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "1.0.7" ->
                InstalledChangelog(
                    version = "1.0.7",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Much smaller download"),
                                detail = Localize.tr("Code shrinking is now enabled and fourteen unused libraries have been removed, cutting the release package from about 54 MB to roughly 3 MB."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("No feature changes"),
                                detail = Localize.tr("This release is internal housekeeping only. Root and Shizuku behaviour, band selection, the modem patch, and field test are all unchanged."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Automated build checks"),
                                detail = Localize.tr("Every change is now compiled and unit tested automatically before release, so build regressions are caught earlier."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                        ),
                )
            "1.0.6" ->
                InstalledChangelog(
                    version = "1.0.6",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Small bug fixes"),
                                detail = Localize.tr("Root SIM Config choices now stay together instead of later VoNR, VoWiFi, or enhanced-data-icon changes replacing earlier choices."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Persistent Root profiles"),
                                detail = Localize.tr("The app saves one complete profile per SIM and restores it after reboot, user unlock, app update, or Root service reconnect."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Safe reset behavior"),
                                detail = Localize.tr("Restore Google defaults also removes the saved Root profile. Shizuku controls remain session-only and may reset after reboot."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "1.0.5" ->
                InstalledChangelog(
                    version = "1.0.5",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("VoLTE Fix"),
                                detail = Localize.tr("Root mode can now show a live boxed VoLTE badge in Android’s right-side status area while IMS is registered over LTE or NR. The icon disappears when cellular IMS disconnects."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Live VoWiFi indicator"),
                                detail = Localize.tr("A separate right-side VoWiFi icon appears only when IMS is genuinely registered through IWLAN. These indicators do not create an ongoing notification."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Root VoWiFi repair"),
                                detail = Localize.tr("A reversible per-SIM repair opens the Android WFC gates, selects Wi-Fi preferred, restarts IMS, and reports carrier ePDG, profile, DNS, or authentication blockers honestly."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Deeper IMS reports"),
                                detail = Localize.tr("Field reports now include the effective VoWiFi setting, IMS registration transport, IWLAN state, Wi-Fi state, and sanitized recent failure evidence."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Small update"),
                                detail = Localize.tr("This release focuses on VoLTE and VoWiFi visibility and diagnostics. It does not change the regional 5G modem patch or bypass carrier IMS provisioning."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "1.0.4r" ->
                InstalledChangelog(
                    version = "1.0.4 rev",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("How to enable 5G"),
                                detail = Localize.tr("The in-app guide now starts with dedicated, step-by-step Root and Shizuku 5G setup paths using the exact controls users need."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Root setup made explicit"),
                                detail = Localize.tr("The guide covers Root Force, the Magisk regional modem compatibility patch, the required reboot, NSA-first testing, and firmware-update recovery."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Clear Shizuku workflow"),
                                detail = Localize.tr("Shizuku users get a separate Automatic-bands, Force NSA, Easy Mode, regional-profile, Monitor, and Field Test sequence."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Regional limit remains honest"),
                                detail = Localize.tr("Shizuku can open Android-side gates but cannot replace Tensor cfg.db. A modem-policy rejection can still require the Root/Magisk patch."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            "1.0.4" ->
                InstalledChangelog(
                    version = "1.0.4",
                    items =
                        listOf(
                            ChangelogItem(
                                title = Localize.tr("Beautiful post-update changelogs"),
                                detail = Localize.tr("OTA updates now open a versioned liquid-glass What’s New screen. It preserves GitHub release notes across Android’s installer and can be reopened from About."),
                                tone = ChangelogTone.FEATURE,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Premium interface redesign"),
                                detail = Localize.tr("A calmer hierarchy, semantic status colors, refined typography, compact expert controls, glass surfaces and restrained motion now scale cleanly across Pixel displays."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Perfectly aligned navigation"),
                                detail = Localize.tr("The bottom bar is now custom-built with equal cells, fixed centered icon slots and stable label baselines. The app header also carries the by Nirmala signature."),
                                tone = ChangelogTone.FIX,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Safer mobile-only diagnostics"),
                                detail = Localize.tr("Monitor and Field Test temporarily disable Wi-Fi, fail closed if isolation cannot be confirmed, and restore the previous Wi-Fi state when the session ends."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Deeper field reports"),
                                detail = Localize.tr("Reports now identify the OS build, operational PLMN, evidence source, NR and EN-DC flag semantics, IMS/callback coverage, readable policy gates and sanitized root modem deltas."),
                                tone = ChangelogTone.IMPROVEMENT,
                            ),
                            ChangelogItem(
                                title = Localize.tr("Honest Shizuku guidance"),
                                detail = Localize.tr("Every Pixel using Shizuku receives the regional 5G limitation notice on stock Pixel OS and supported alternative Pixel operating systems."),
                                tone = ChangelogTone.IMPORTANT,
                            ),
                        ),
                )
            else -> null
        }

    fun fromReleaseNotes(
        version: String,
        notes: String,
    ): InstalledChangelog? {
        val items =
            notes
                .lineSequence()
                .map(String::trim)
                .filter { it.startsWith("- ") || it.startsWith("* ") }
                .map { it.drop(2).trim() }
                .filter(String::isNotBlank)
                .map { line ->
                    val titleMatch = Regex("^\\*\\*(.+?)\\*\\*[:—-]?\\s*(.*)$").find(line)
                    val title = titleMatch?.groupValues?.get(1)?.trim()?.trimEnd(':', '—', '-')
                        ?: line.substringBefore(":").trim().take(72)
                    val detail = titleMatch?.groupValues?.get(2)?.trim().orEmpty()
                        .ifBlank {
                            line.substringAfter(":", missingDelimiterValue = line).trim()
                        }
                    ChangelogItem(
                        titleRes = 0,
                        detailRes = 0,
                        tone = toneFor("$title $detail"),
                        titleText = title,
                        detailText = detail.takeIf { it != title }.orEmpty(),
                    )
                }
                .take(10)
                .toList()
        return items.takeIf(List<*>::isNotEmpty)?.let {
            InstalledChangelog(version.removePrefix("v"), it)
        }
    }

    private fun toneFor(value: String): ChangelogTone {
        val normalized = value.lowercase()
        return when {
            listOf("warning", "important", "root", "shizuku", "safety").any(normalized::contains) ->
                ChangelogTone.IMPORTANT
            listOf("fix", "crash", "restore", "correct").any(normalized::contains) ->
                ChangelogTone.FIX
            listOf("improve", "redesign", "refine", "report").any(normalized::contains) ->
                ChangelogTone.IMPROVEMENT
            else -> ChangelogTone.FEATURE
        }
    }
}
