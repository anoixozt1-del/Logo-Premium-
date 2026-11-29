# LMaker — Premium Kotlin Edition 1.3

Bu taslama Android üçin doly Kotlin + Jetpack Compose bilen ýazylan Logo Maker programmasydyr.

## GitHub Actions arkaly APK almak (kompýutersiz)

1. GitHub-da täze repository dörediň.
2. Şu ZIP-i telefonda açyň we içindäki ähli faýllary repository-ä ýükläň. `build.gradle.kts`, `settings.gradle.kts`, `AndroidManifest.xml`, `src/` we `.github/` kök bukjada bolmaly.
3. GitHub repository-de **Actions** bölümine giriň.
4. **Build APK** workflow-y saýlaň we **Run workflow** basyň. Täze commit push edilse hem awtomatik build bolýar.
5. Build tamamlanandan soň şol workflow run-y açyň.
6. Aşakdaky **Artifacts** bölüminden `LogoMaker-universal` faýlyny ýükläň.
7. APK-ny Android telefona gurnap bilersiňiz. Android sazlamalarynda brauzer/Files üçin “Install unknown apps” rugsady gerek bolup biler.

## Täze mümkinçilikler 1.3

- Galereýadan PNG, JPEG we WEBP suratlaryny saýlap goşmak
- Import edilen suraty programma maglumatlarynyň içinde saklamak
- Surat ölçeginiň proporsiýasyny saklamak
- PNG eksportynda suratlary görkezmek; SVG eksportynda Base64 arkaly içine ýerleşdirmek

## Tehniki maglumatlar

- Kotlin + Jetpack Compose + Material 3
- Java 17, Gradle 8.11.1, Android Gradle Plugin 8.9.1
- `minSdk 29`, `targetSdk 36`
- ABI çäklendirmesi aýryldy: ARM64, x86_64 we beýleki goldanylýan arhitekturalar üçin build mümkinçiligi
- ARM64 (`arm64-v8a`) üçin release APK
- Offline işleýär; giriş sahypasy hasap açmagy talap etmeýän welcome/start ekran görnüşinde
- Taslamalar boş ýagdaýynda-da telefonda awtomatik saklanýar
- Undo/Redo: gatlaklar we fon sazlamalary üçin 50 ädimlik taryh
- Tekst gatlagyny soňundan redaktirlemek
- PNG eksport: 1024 px, 2048 px HD we 4096 px 4K
- HEX reňk kody arkaly takyk reňk saýlamak (#RRGGBB we #AARRGGBB)
- Tekst we esasy geometrik şekiller üçin kontur (stroke) reňki hem-de galyňlygy
- Kontur sazlamalary taslama bilen bilelikde saklanýar we SVG eksportyna geçirilýär
- Galereýadan PNG/JPG/WEBP surat import etmek
- Import edilen suratlar taslamanyň içinde saklanýar we soňundan hem açylýar
- Suratlaryň proporsiýasy (aspekt gatnaşygy) saklanýar, eksportda hem üýtgemeýär
- Import edilen suratlar PNG eksportyna we SVG içine ýerleşdirilen Base64 maglumat hökmünde goşulýar
- PNG/SVG eksportynda faýl ýazmakdaky şowsuzlyklar has ygtybarly dolandyrylýar

## Üns beriň

Bu taslama debug signing bilen release APK döredýär. Play Store-a çykarmak üçin özüňiziň gizlin upload keystore-yňyz bilen aýratyn release signing sazlamaly.
