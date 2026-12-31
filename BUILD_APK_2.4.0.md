# İmaChat 2.4.0 (versionCode 23)

## Uygulanan tüm değişiklikler

### UI / davranış
1. Fotoğraf "yükleniyor" yazısı kaldırıldı
2. Gönderiyi hikayeye ekleme kaldırıldı
3. Profil "Fotoğraf" sekmesi kaldırıldı
4. Sohbet mesaj boyutu küçültüldü
5. Engellenen kullanıcıda "Engellediniz" (sohbet + profil)
6. Birden fazla yönetici (yap / çıkar)
7. Herkesi çıkar ve grubu kapat
8. Kamera sonrası 90° döndürme
9. Grup bilgisi tam ekran Dialog + Geri tuşu
10. Durum müzik sticker sadece seçiliyken sürüklenir (metin engellemesi azaltıldı)
11. Yatay çekimde ImageCapture targetRotation

### Hesap / backend
12. Silinen hesap grace period **7 gün**
13. Cloud Function: `purgeExpiredClosedAccounts` (her 24 saatte)
14. Hesap geçişinde önceki hesabın credential kaydı güçlendirildi

### Planlı mesaj
15. `ScheduledMessageHelper` + AlarmManager + bildirim
16. Gönder butonuna **uzun bas** → planla dialog (15dk / 1s / 3s / 24s)
17. Boot sonrası alarm yeniden planlama
18. Manifest receiver kaydı

## Dosya listesi (yama)
- version.properties
- BUILD_APK_2.4.0.md
- AndroidManifest.xml
- functions/index.js
- core/model/Models.kt
- core/util/PhotoAlbumComponents yolu ui/...
- core/util/ScheduledMessageHelper.kt (YENİ)
- core/util/ImaChatNotificationHelper.kt
- core/notifications/BootCompletedReceiver.kt
- features/auth/AccountClosureLifecycle.kt, AuthRepository.kt
- features/chat/* (Detail, Repository, ViewModel, CameraCrop, InAppCamera)
- features/profile/*
- features/status/StatusComposerComponents.kt
- navigation/AppNavigation.kt

## APK
GitHub Actions ile imachat-v2.4.0-23.apk üretin.
