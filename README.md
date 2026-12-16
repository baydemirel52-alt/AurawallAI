# AuraWall AI — Kişisel Gemini Duvar Kağıdı Uygulaması (Android)

Tamamen kişisel kullanım için hazırlanmış, Gemini API entegreli, ekran çözünürlüğüne duyarlı Android duvar kağıdı stüdyosu.

## Özellikler
- **Otomatik Ekran Algılama:** Telefonun gerçek piksel boyutunu okur, görseli sündürmeden merkezden kesip (`CenterCrop`) ekrana tam oturtur.
- **Akıllı Prompt Motoru + Şaşırt Beni Modu:** Kısa Türkçe tarifleri detaylı görsel komutlarına çevirir ya da tek tuşla sıfırdan sürpriz konseptler üretir.
- **Referans Fotoğraf Desteği:** Galeriden seçtiğin bir fotoğrafın renk/tarzından ilham alabilir veya görseli seçtiğin stilde yeniden yorumlayabilir.
- **Saat & İkon Dostu Kompozisyon:** Kilit ekranı saatinin geldiği üst bölgeyi sade tutar.
- **Canlı Kilit & Ana Ekran Önizleme:** Uygulamadan önce saat ve simgelerle nasıl durduğunu tam ekran görürsün.
- **Tek Tuşla Atama + Galeriye Kayıt:** Ana Ekran, Kilit Ekranı veya İkisi Birden doğrudan uygulanır.
- **Otomatik Değiştirici (WorkManager):** İstersen günlük/saatlik yeni AI duvar kağıdı üretir, istersen favorilerinden ücretsiz döndürür.
- **Geleceğe Hazır Model Tarayıcı:** Ayarlar > "Modelleri Tara" ile Google'ın yeni çıkardığı modelleri APK derlemeden tek tıkla seçebilirsin.

## Bilgisayarsız APK Alma (GitHub Actions - 3 Dakika)
1. GitHub'da yeni bir **Private (Gizli)** repo aç.
2. Bu ZIP'in içindeki tüm dosyaları (`.github` klasörü dahil!) repoya yükle.
3. GitHub'da **Actions** sekmesine gir -> **Build AuraWall AI APK** işinin yeşil tik almasını bekle (~2-3 dakika).
4. İşin içine girip alttaki **Artifacts** bölümünden `AuraWall-AI-APK` dosyasını indir, ZIP'ten çıkar ve telefonuna kur.

## İlk Kurulum
1. [Google AI Studio](https://aistudio.google.com/apikey) üzerinden bir API anahtarı oluştur.
2. Uygulamada **Ayarlar** sekmesine girip anahtarı yapıştır.
3. **Test Et** ve **Modelleri Tara** butonlarıyla hesabında aktif olan görsel modelini seçip **Tüm Ayarları Kaydet** butonuna bas.
