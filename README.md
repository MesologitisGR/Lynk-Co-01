# LynkDash — Android (Kotlin + Jetpack Compose)

Live dashboard για Lynk & Co 01 (MY2022) με ρυθμιζόμενο layout.

## Άνοιγμα
1. Android Studio (Koala ή νεότερο) → Open → φάκελος LynkDash → Sync.
2. Run σε κινητό/emulator. Ξεκινά σε DEMO mode (ψεύτικα δεδομένα).

## Δημιουργία APK
- Android Studio: Build → Build Bundle(s) / APK(s) → Build APK(s). Το αρχείο βγαίνει στο
  `app/build/outputs/apk/debug/app-debug.apk` (το "locate" στο μήνυμα κάτω δεξιά το ανοίγει).
- Ή στο GitHub (χωρίς Android Studio): ανέβασε τον φάκελο σε ιδιωτικό repo· το
  `.github/workflows/build.yml` φτιάχνει το APK στο tab Actions → τελευταίο run → Artifacts.
- Στο κινητό: άνοιξε το APK και επίτρεψε "εγκατάσταση από άγνωστες πηγές" όταν ζητηθεί.

## Σύνδεση με το αυτοκίνητο
Το API είναι ανεπίσημο. Η αλυσίδα login είναι ήδη στημένη (από το Hass-Lynk-Co):
WebView login (B2C + MFA) → access/refresh token → `validate-session` → CCC token → user_id.
- Γράψε το VIN στην οθόνη login ΠΡΙΝ πατήσεις login (χρειάζεται για το user_id).
- Δεδομένα: `vehicle-data-tls.aion.connectedcar.cloud/.../{vin}/data/record` και `/data/shadow`,
  συν διεύθυνση από `geospatial-locator`. Όλα τα endpoints είναι στο `LynkConfig.kt`.
- Για να δεις πραγματικά δεδομένα βάλε `USE_DEMO = false` στο `LynkConfig.kt`.
- TLS: ο original κώδικας απενεργοποιεί τον έλεγχο πιστοποιητικού για τα hosts
  *.connectedcar.cloud. Εδώ ο έλεγχος μένει ΕΝΕΡΓΟΣ. Αν δεις SSLHandshakeException,
  αποφάσισε συνειδητά αν θα το χαλαρώσεις (ρίσκο: υποκλοπή tokens σε μη έμπιστο δίκτυο).
- Η Lynk επιτρέπει μία συσκευή τη φορά: το login εδώ μπορεί να αποσυνδέσει την επίσημη εφαρμογή.
- Το refresh token λήγει περίπου κάθε 90 ημέρες· τότε χρειάζεται νέο login.

## Οθόνες
Κάτω μπάρα με 5 καρτέλες: Αρχική, Όχημα (τα δικά σου πλακίδια + ✏️), Φόρτιση (σκοτεινή),
Χάρτης (διεύθυνση + άνοιγμα στους Χάρτες της συσκευής), Κατάσταση (σέρβις, υγρά, ελαστικά, λαμπτήρες, πόρτες).
Σταθερές οχήματος στο LynkConfig.kt: BATTERY_KWH = 17.6, TANK_LITERS = 42.

## Φωτογραφία αυτοκινήτου
Στην Αρχική πάτα πάνω στο αυτοκίνητο και διάλεξε φωτογραφία από τη συλλογή
(καλύτερα render/εικόνα με διάφανο φόντο PNG, π.χ. screenshot από την επίσημη εφαρμογή κομμένο γύρω-γύρω).
Εναλλακτικά βάλε αρχείο `app/src/main/assets/car.png` πριν το build.

## Παραμετροποίηση
- Μέσα στην εφαρμογή: ✏️ → σειρά, εμφάνιση/απόκρυψη πλακιδίων, 1–3 στήλες.
- Μενού ⋮ → "Ωμά δεδομένα API": δείχνει όλα τα πεδία που επιστρέφει το API.
- Νέο πλακίδιο: πρόσθεσε γραμμή στο `Tiles.all` (VehicleData.kt) με το path του πεδίου.
- Εμφάνιση πλακιδίου: το `Card` στη συνάρτηση `Dashboard` (MainActivity.kt).
