# Üstek Mesai Hesaplayıcı

Android 8.0 ve üzeri için Türkçe, çevrimdışı mesai takvimi. Üyelik ve internet izni gerekmez. Profil, tatil değişiklikleri ve günlük kayıtlar cihazdaki Room veritabanında tutulur. Uygulamayı kaldırmak veya verileri temizlemek kayıtları siler.

## Telefondan APK indirme

1. Telefon tarayıcısında GitHub hesabınıza giriş yapın ve [Android APK çalıştırmalarını](https://github.com/bybakiw/UstekMesai/actions/workflows/android.yml) açın. Gerekirse tarayıcının masaüstü görünümünü kullanın.
2. İstediğiniz dalın yeşil onaylı son çalıştırmasına dokunun. **Summary** sayfasının altındaki **Artifacts** bölümünü bulun.
3. **UstekMesai-APK** dosyasını indirin. ZIP dosyasını telefonun Dosyalar uygulamasıyla açıp **app-debug.apk** dosyasını çıkarın.
4. APK'ya dokunun. Gerekirse Android ayarlarında yalnızca kullandığınız dosya yöneticisine bu kaynaktan uygulama yükleme izni verin. Kurulumdan sonra izni kapatabilirsiniz.

Paketler 30 gün saklanır. Actions her gönderimde, çekme isteğinde ve elle başlatıldığında testleri çalıştırır. Test veya derleme başarısızsa APK yüklenmez. Bunlar deneme paketleridir. Farklı çalıştırmalarda imza değişebilir. İmza uyuşmazsa mevcut uygulamayı kaldırmadan önce kayıtlarınızı ayrıca saklayın.

## Kullanım ve hesaplama

- Adınızı, aylık maaşınızı (örneğin 35000,50), başlangıç tarihini ve o haftanın vardiyasını girin. Haftalar pazartesi başlar. Geçmişe ve geleceğe doğru dönüşüm uygulanır.
- Ay oklarıyla gezinin. Güne dokunarak gerçek giriş ve çıkışı 06:05 biçiminde yazın. Aynı günü açarak güncelleyin veya silin. Günde bir kayıt tutulur. Çıkış girişten küçükse ertesi güne aittir. Tüm süre giriş gününe yazılır.
- Gündüz tabanı 08:00–16:00, gece tabanı 17:30–03:00 aralığının uzunluğudur. Gündüz cumartesi önerisi 08:00–15:00 olduğundan 1 saat eksik oluşur. Gece haftasında cumartesi tatildir. Kayıtsız günler için otomatik ücret kesilmez.
- Giriş yukarı, çıkış aşağı en yakın yarım saate yuvarlanır. Sadece çakışan mola dakikaları düşülür. Varsayılan molalar gündüz 18:00–18:30, gece 05:00–05:30, özel gün ve arefe 12:00–12:30'dur.
- Arefede 13:00 öncesi net süreden varsayılan 240 dakika düşülür. Sonrası özel mesaidir. Arefe molası sınırı geçerse kesinti ikiye ayrılır. Pazar varsayılan olarak tam özel gündür. Gün ekranında hesaplama türü değiştirilebilir.
- Normal net saatler eksikleri zaten içerir. Ücret = güncel aylık maaş / 270 × (net normal saat × 1,5 + özel saat × 2). Eksikler ikinci kez düşülmez. Tahmin vergi ve diğer bordro kesintilerini içermez.
- Tatil düzenlemesi ve ayar değişiklikleri saklanmış süreleri geriye dönük değiştirmez. Günün hesabını değiştirmek için kaydı yeniden kaydedin. Sabit tatiller her yıl, Ramazan ve Kurban Bayramları ile arefeleri 2019–2036 arasında çevrimdışı gelir (kaynak: Python holidays 0.111 Türkiye takvimi). İleri tarihleri resmî takvimle kontrol edin. Herhangi bir tarihe tatil ekleyebilir, kaldırabilir veya varsayılana dönebilirsiniz.
- Günlük hatırlatma yerel saatle 22:00 için planlanır. Android 13 ve üzerinde bildirim iznini verin. Android 12 ve üzerinde kesin alarm erişimi yoksa sistem bildirimi geciktirebilir. İzinler Ayarlar ekranından yönetilebilir.

## Geliştirme

Kotlin, Compose Material 3, ViewModel, Room/KSP ve Gradle Wrapper 8.9 kullanılır. JDK 17, Android SDK 35 ve Build Tools 34.0.0 kurun. ANDROID_HOME değişkenini veya local.properties içindeki sdk.dir yolunu ayarlayın.

```sh
./gradlew testDebugUnitTest assembleDebug
```

APK çıktısı `app/build/outputs/apk/debug/app-debug.apk`, test raporu `app/build/reports/tests/testDebugUnitTest/index.html` yolundadır.

made by bybakiw
