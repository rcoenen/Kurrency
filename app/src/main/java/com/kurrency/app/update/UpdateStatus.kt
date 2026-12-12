package com.kurrency.app.update

/** Outcome of one check against the latest published GitHub release. */
sealed class UpdateStatus {
    /** [version] is newer than the installed app version and can be offered. */
    data class Available(
        val version: String,
        val url: String
    ) : UpdateStatus()

    /** Installed version is equal to or ahead of `/releases/latest`. */
    data class Current(
        val installed: String
    ) : UpdateStatus()

    /** The check failed; main screen stays silent and Settings can show [reason]. */
    data class Unknown(
        val reason: String
    ) : UpdateStatus()
}
