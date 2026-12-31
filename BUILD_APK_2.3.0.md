# İmaChat 2.3.0 (versionCode 22)

Bu kaynak pakette yapılan değişiklikler:
- QR giriş Cloud Function CORS izinleri `https://imachat44.github.io` için eklendi; Authorization ve Firebase App Check başlıkları izin listesine alındı.
- `exchangeWebLinkToken` Firestore transaction işleminde cihaz belgesi okuması tüm yazmalardan önceye taşındı.
- Sesli/görüntülü arama ekranlarında sistem gezinme alanından uzak durması için alt güvenli boşluk artırıldı.
- Diğer kullanıcı profilindeki “Ortak” takipçi sayısı kaldırıldı.
- Sohbet bilgileri > Medya bölümünden açılan fotoğraf/video görüntüleyicisi kapatılınca aynı sohbet bilgileri/medya sekmesine dönülmesi sağlandı.
- Android sürümü 2.3.0 / versionCode 22 olarak ayarlandı.

## APK oluşturma

Bu çalışma ortamında Android SDK/Gradle dağıtımına erişim olmadığı için APK derlemesi tamamlanamadı. Gerçek APK üretmek için:
1. Projeyi GitHub deposunun `main` dalına yükleyin.
2. Depoda Actions > “Build & Publish ImaChat APK” iş akışını açın.
3. İmzalı sürüm için `ANDROID_KEYSTORE_BASE64`, `STORE_PASSWORD` ve `KEY_PASSWORD` GitHub Secrets değerlerinin tanımlı olması gerekir.
4. İş akışı tamamlandığında Actions artifact veya GitHub Release içindeki `imachat-v2.3.0-22.apk` dosyasını alın.

Not: Normal kullanıcı adı/e-posta girişi kodunda kullanıcı adının `usernames/{username}` Firestore belgesinden e-postaya çevrilmesi zaten mevcut. `INVALID_LOGIN_CREDENTIALS` hatasının kesin nedeni hesap/Firestore verisi görülmeden kaynak kodundan güvenle belirlenemez; bu paket parola veya hesap verisini değiştirmez.
