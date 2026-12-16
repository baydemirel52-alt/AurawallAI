# AuraWall AI v2.0 — Ücretsiz Hibrit (Gemini + Cloudflare Flux) Duvar Kağıdı Stüdyosu

Kredi kartı bağlamadan çalışan, Gemini beyinli + Cloudflare Workers AI (Flux / SDXL) çizim motorlu Android duvar kağıdı uygulaması.

## v2.0 Yenilikleri
- **Ücretsiz Cloudflare Workers AI Motoru:** `@cf/black-forest-labs/flux-1-schnell`, `@cf/bytedance/stable-diffusion-xl-lightning` ve `@cf/stabilityai/stable-diffusion-xl-base-1.0` hazır destekli (günde 10.000 ücretsiz Neuron, kart gerekmez).
- **Hibrit Mimari:** Fikir üretimi, Türkçe→İngilizce sanat yönetmeni prompt geliştirme ve referans fotoğraf analizi ücretsiz **Gemini (`gemini-3.5-flash-lite`)** ile; görsel çizimi **Cloudflare Flux** ile yapılır.
- **Kare→Dikey Akıllı Kadrajlama:** Flux 1 Schnell kare (1:1) ürettiği için Gemini'ye ana objeyi tam orta dikey şeritte tutma talimatı verilir; uzun telefon ekranına kırpılırken detay kaybı önlenir.
- **Bağlantı Testi:** Ayarlar'dan hem Cloudflare hem Gemini bağlantısını tek tuşla sıfır maliyetle test edebilirsin.

## Kurulum
1. GitHub repondaki eski dosyaların üstüne bu ZIP'teki tüm dosyaları yükle (`.github/workflows/build-apk.yml` dahil).
2. **Actions** sekmesinden `AuraWall-AI-v2.0-APK` dosyasını indirip telefonundaki mevcut uygulamanın üstüne kur (koleksiyonun ve Gemini anahtarın korunur).
3. `dash.cloudflare.com` üzerinden ücretsiz hesap aç → **AI → Workers AI → Use REST API** ekranından **Account ID** ve **API Token** al.
4. Uygulamada **Ayarlar** sekmesine yapıştır, **Cloudflare Bağlantısını Test Et** ve **Tüm Ayarları Kaydet** butonlarına bas.
