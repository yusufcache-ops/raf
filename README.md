# Raf

Android dosya yöneticisi (com.lexi.raf). Kotlin + Jetpack Compose.

Her `main` push'unda GitHub Actions imzalı APK derler ve `build-<numara>` etiketiyle sürüm olarak yayınlar. Uygulama güncellemeleri bu sürümlerden kendisi indirip kurar. Yeni sürümün notları `WHATSNEW.md` dosyasından alınır.

Gerekli secret'lar: `RAF_KEYSTORE_B64`, `RAF_KEYSTORE_PASSWORD`, `RAF_KEY_ALIAS`, `RAF_KEY_PASSWORD`.
