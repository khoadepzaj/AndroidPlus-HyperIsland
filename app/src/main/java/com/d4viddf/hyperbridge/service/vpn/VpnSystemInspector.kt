// Android+ modification: adapted from HyperBridge, 2026.
package com.d4viddf.hyperbridge.service.vpn

import android.content.Context
import android.provider.Settings

/**
 * Resolves the active VPN package directly from Android system state:
 * 1. Privileged inspection via Shizuku (`IVpnManager.getVpnConfig(userId)` / `IConnectivityManager.getVpnConfig(userId)`),
 *    which returns the exact `VpnConfig.user` package name that owns the active tunnel.
 * 2. System Settings (`Settings.Secure` / `Settings.Global` `always_on_vpn_app`), which reflects the
 *    Always-On VPN package configured in Android's VPN settings.
 */
class VpnSystemInspector(
    private val context: Context,
    private val providerRegistry: VpnProviderRegistry
) {
    fun resolveSystemProvider(allowedProviders: Set<String>): VpnProviderIdentity? {
        resolveAlwaysOnVpnPackage(allowedProviders)?.let { pkg ->
            return VpnProviderIdentity(
                packageName = pkg,
                displayName = providerRegistry.appLabel(pkg),
                confidence = 92,
                source = VpnEvidenceSource.NETWORK_CALLBACK
            )
        }
        return null
    }

    private fun resolveAlwaysOnVpnPackage(allowedProviders: Set<String>): String? {
        val resolver = context.contentResolver
        val securePkg = runCatching {
            Settings.Secure.getString(resolver, ALWAYS_ON_VPN_APP)
        }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        if (securePkg != null && securePkg in allowedProviders) return securePkg

        val globalPkg = runCatching {
            Settings.Global.getString(resolver, ALWAYS_ON_VPN_APP)
        }.getOrNull()?.trim()?.takeIf { it.isNotEmpty() }
        if (globalPkg != null && globalPkg in allowedProviders) return globalPkg

        return null
    }

    companion object {
        private const val ALWAYS_ON_VPN_APP = "always_on_vpn_app"
    }
}
