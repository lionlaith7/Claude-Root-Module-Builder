// build-tools app-starter: privilege gateway skeleton.
// Developer: lionlaith7. See references/apps.md for the full rules.
// Features call ONLY this interface — never su/Shizuku directly.
package com.lionlaith7.appstarter

enum class Tier { NORMAL, SHIZUKU, ROOT }

sealed class TierResult<out T> {
    data class Ok<T>(val value: T) : TierResult<T>()
    data class Unavailable(val reason: String) : TierResult<Nothing>()
    data class Failed(val reason: String) : TierResult<Nothing>()
}

interface PrivilegeGateway {
    val tier: Tier
    /** Run an allowlisted privileged command; Normal returns Unavailable. */
    suspend fun exec(command: List<String>): TierResult<String>
    /** Example capability: freeze/disable another package (Shizuku+). */
    suspend fun setPackageEnabled(pkg: String, enabled: Boolean): TierResult<Unit>
}

object TierProbe {
    /** Root: probe by EXECUTION (id -> uid=0), never by su file existence —
     *  KernelSU-Next hides su from ungranted apps. */
    fun probeRoot(): Boolean = try {
        val p = ProcessBuilder("su", "-c", "id").redirectErrorStream(true).start()
        val out = p.inputStream.bufferedReader().readText()
        p.waitFor() == 0 && out.contains("uid=0")
    } catch (e: Exception) { false }

    // Shizuku: use rikka.shizuku.Shizuku.pingBinder() + checkSelfPermission();
    // register addBinderReceivedListener/addBinderDeadListener and re-probe
    // on binder arrival. Distinguish ADB (uid 2000) vs root (uid 0) backend
    // via Shizuku.getUid() and label it honestly in the UI.

    /** Resolution order: user preference (if available) -> Root -> Shizuku -> Normal. */
    fun resolve(preferred: Tier?, rootOk: Boolean, shizukuOk: Boolean): Tier =
        when {
            preferred == Tier.ROOT && rootOk -> Tier.ROOT
            preferred == Tier.SHIZUKU && shizukuOk -> Tier.SHIZUKU
            preferred == Tier.NORMAL -> Tier.NORMAL
            rootOk -> Tier.ROOT
            shizukuOk -> Tier.SHIZUKU
            else -> Tier.NORMAL
        }
}

// NormalGateway: public APIs only; privileged calls return
// TierResult.Unavailable("Needs Shizuku or root") — and must block
// child-process su escalation (no silent privilege jumps).
// ShizukuGateway: wrap system-service binders with ShizukuBinderWrapper,
// or run a Shizuku user service; call only while the binder is alive.
// RootGateway: one reused root shell (libsu pattern), allowlisted
// commands only, never shell strings built from unescaped user input.
