package com.example.lynkdash

/** Ελληνικές ετικέτες για τιμές καταστάσεων του API. Ό,τι δεν αναγνωρίζεται μένει όπως είναι. */
object Translate {
    // Επιβεβαιωμένες τιμές (από τα sensors του Hass-Lynk-Co)
    private val exact = mapOf(
        "CHARGER_CONNECTION_UNSPECIFIED" to "Άγνωστο",
        "CHARGER_CONNECTION_DISCONNECTED" to "Αποσυνδεδεμένο",
        "CHARGER_CONNECTION_CONNECTED_WITHOUT_POWER" to "Συνδεδεμένο (χωρίς ρεύμα)",
        "CHARGER_CONNECTION_POWER_AVAILABLE_BUT_NOT_ACTIVATED" to "Ρεύμα διαθέσιμο, ανενεργό",
        "CHARGER_CONNECTION_CONNECTED_WITH_POWER" to "Συνδεδεμένο",
        "CHARGER_CONNECTION_INIT" to "Εκκίνηση",
        "CHARGER_CONNECTION_FAULT" to "Βλάβη",
        "CHARGER_STATE_UNSPECIFIED" to "Άγνωστο",
        "CHARGER_STATE_IDLE" to "Αδράνεια",
        "CHARGER_STATE_PRE_STRT" to "Προετοιμασία",
        "CHARGER_STATE_CHARGN" to "Φορτίζει",
        "CHARGER_STATE_ALRM" to "Συναγερμός",
        "CHARGER_STATE_SRV" to "Service",
        "CHARGER_STATE_DIAG" to "Διαγνωστικά",
        "CHARGER_STATE_BOOT" to "Εκκίνηση συστήματος",
        "CHARGER_STATE_RSTRT" to "Επανεκκίνηση",
    )

    // Γενικές λέξεις· εφαρμόζονται στην τελευταία λέξη τιμών τύπου ENGINE_OFF, DOOR_LOCKED κλπ.
    // Βέλτιση εκτίμηση, δεν έχουν επιβεβαιωθεί στο δικό σου αυτοκίνητο.
    private val words = mapOf(
        "LOCKED" to "Κλειδωμένο", "UNLOCKED" to "Ξεκλείδωτο",
        "OPEN" to "Ανοιχτό", "OPENED" to "Ανοιχτό", "CLOSED" to "Κλειστό",
        "ON" to "Ενεργό", "OFF" to "Σβηστό",
        "TRUE" to "Ναι", "FALSE" to "Όχι",
        "RUNNING" to "Σε λειτουργία", "STOPPED" to "Σταματημένο",
        "ACTIVE" to "Ενεργό", "INACTIVE" to "Ανενεργό",
        "UNKNOWN" to "Άγνωστο", "UNSPECIFIED" to "Άγνωστο",
    )

    fun value(raw: String): String {
        val key = raw.trim().uppercase()
        exact[key]?.let { return it }
        words[key]?.let { return it }
        if ('_' in key) words[key.substringAfterLast('_')]?.let { return it }
        return raw
    }
}
