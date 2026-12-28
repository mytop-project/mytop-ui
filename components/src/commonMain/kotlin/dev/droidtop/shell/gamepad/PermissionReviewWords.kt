package dev.droidtop.shell.gamepad

/** The review card uses the host language, not fixed renderer text. */
internal data class PermissionReviewWords(val choose: String, val effective: String, val state: String) {
    companion object {
        fun english(choice: String, effective: String) = PermissionReviewWords(
            "Choose", "Effective: $effective", "Current choice: $choice. Effective: $effective",
        )
    }
}
