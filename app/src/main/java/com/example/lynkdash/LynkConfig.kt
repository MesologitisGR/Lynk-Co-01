package com.example.lynkdash

/**
 * ΟΛΕΣ οι ρυθμίσεις σύνδεσης σε ένα σημείο.
 *
 * Οι τιμές προέρχονται από τον κώδικα του TobiasLaross/Hass-Lynk-Co
 * (login_flow.py, token_manager.py, data_fetcher.py). Το API είναι ανεπίσημο
 * και μπορεί να αλλάξει χωρίς ειδοποίηση.
 *
 * Όσο το USE_DEMO = true η εφαρμογή δουλεύει με ψεύτικα δεδομένα,
 * ώστε να φτιάξεις το layout χωρίς σύνδεση.
 */
object LynkConfig {
    const val USE_DEMO = false

    // Στοιχεία του οχήματος (από τα screenshots σου: 17,6 kWh και 29,4 L = 70% -> 42 L)
    const val BATTERY_KWH = 17.6
    const val TANK_LITERS = 42.0

    // --- OAuth (Azure AD B2C, PKCE) --- από login_flow.py του Hass-Lynk-Co
    private const val B2C = "https://login.lynkco.com/lynkcoprod.onmicrosoft.com/b2c_1a_signin_mfa/"
    const val AUTHORIZE_URL = B2C + "oauth2/v2.0/authorize"
    const val TOKEN_URL = B2C + "oauth2/v2.0/token"
    const val CLIENT_ID = "c3e13a0c-8ba7-4ea5-9a21-ecd75830b9e9"
    private const val SCOPE_BASE = "https://lynkcoprod.onmicrosoft.com/mobile-app-web-api/mobile"
    // Το authorize δεν στέλνει openid, το token request το στέλνει (όπως στο original).
    const val SCOPE_AUTHORIZE = "$SCOPE_BASE.read $SCOPE_BASE.write profile offline_access"
    const val SCOPE_TOKEN = "$SCOPE_BASE.read $SCOPE_BASE.write openid profile offline_access"
    // Στέλνεται ΑΥΤΟΥΣΙΟ (με τα %2F/%3D μέσα) όπως στο original.
    const val REDIRECT_URI = "msauth://prod.lynkco.app.crisp.prod/2jmj7l5rSw0yVb%2FvlWAYkK%2FYBwk%3D"
    const val REDIRECT_PREFIX = "msauth://prod.lynkco.app.crisp.prod/"
    const val TOKEN_USER_AGENT = "LynkCo/3047 CFNetwork/1494.0.7 Darwin/23.4.0"

    // Refresh: ΔΙΑΦΟΡΕΤΙΚΟ tenant path από το authorize (όπως στο token_manager.py).
    // Στέλνει μόνο refresh_token + grant_type, χωρίς client_id/scope.
    const val REFRESH_URL =
        "https://login.lynkco.com/dc6c7c0c-5ba7-414a-a7d1-d62ca1f73d13/b2c_1a_signin_mfa/oauth2/v2.0/token"
    const val REFRESH_USER_AGENT = "LynkCo/3016 CFNetwork/1492.0.1 Darwin/23.3.0"

    // access token -> "CCC token" (αυτό χρησιμοποιεί το connected-car API)
    const val VALIDATE_SESSION_URL = "https://iam-service-prod.westeurope.cloudapp.azure.com/validate-session"
    // user_id: drivers[0].userId, με Bearer CCC token
    const val DRIVERS_URL =
        "https://delegated-driver-tls.aion.connectedcar.cloud/delegated-driver/api/delegateddriver/v1/vehicle/{vin}/drivers"

    // Provisioning API: λίστα VIN του λογαριασμού (θέλει "CCC token" + user_id)
    const val USER_LIFECYCLE_BASE =
        "https://user-lifecycle-tls.aion.connectedcar.cloud/user-lifecycle/api/provisioning/v1/users/"

    // --- Δεδομένα οχήματος (data_fetcher.py) ---
    const val VDS_BASE = "https://vehicle-data-tls.aion.connectedcar.cloud/api/v1/vds/vehicles/"
    const val ADDRESS_URL =
        "https://geospatial-locator-tls.aion.connectedcar.cloud/geospatial-locator/api/geocoding/v1/position"
}
