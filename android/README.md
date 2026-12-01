# Concours Radar — app Android

Lit les concours dans Supabase (clé **publique**) et ouvre la publication Instagram d'origine.
Seule écriture : l'ajout d'un compte suivi, par la fonction SQL `follow_account` (validation et limites côté serveur).

## Configuration

L'app a besoin de `SUPABASE_URL` et de `SUPABASE_PUBLISHABLE_KEY`, cherchés dans cet ordre :

1. `android/local.properties` : `supabase.url=…` et `supabase.publishableKey=…` ;
2. les variables d'environnement `SUPABASE_URL` / `SUPABASE_PUBLISHABLE_KEY` (CI GitHub) ;
3. le `.env` à la racine du dépôt (seules ces deux lignes sont lues).

**Jamais la clé secrète** (`sb_secret_…`) : elle serait lisible dans l'APK. Le build refuse une clé `sb_secret_`.

## Commandes (Windows : `gradlew.bat`)

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-debug.apk
./gradlew testDebugUnitTest    # tests unitaires
./gradlew installDebug         # sur un téléphone branché (débogage USB) ou un émulateur
```

Sans Android Studio : chaque push lance le workflow **Tests**, qui publie l'APK de debug dans
*Actions → Tests → (dernier run) → Artifacts → concours-radar-debug-apk*.
Ces APK sont tous signés avec la même clé de debug (secret GitHub `DEBUG_KEYSTORE_BASE64`, copie locale
dans `%USERPROFILE%\.android\debug.keystore`, mot de passe standard `android`) : une nouvelle version
s'installe par-dessus la précédente. Installation par câble : `adb install -r app-debug.apk`.
