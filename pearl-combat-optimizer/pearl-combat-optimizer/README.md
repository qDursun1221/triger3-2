# Pearl Combat Optimizer (Fabric 1.21.11) – Şeffaflık ve Uyumluluk Notları

## Ne yapar
- **TriggerNetop / TriggerSword**: crosshair'in üzerindeki geçerli oyuncuya, saldırı bekleme süresi dolunca vurur.
- **AimAssist**: saldırı tuşu basılıyken kamerayı hedefe doğru küçük, hız sınırlı adımlarla yaklaştırır.

## Hedefleme
- Tüm modüller **yalnızca oyuncu** hedefler. Hayvan, yaratık, armor stand ve oyuncu listesinde (tab) kayıtlı olmayan NPC/sahte oyuncular hedef sayılmaz (`core/PlayerTargets`).
- **Hedef kilidi** (Hedef sekmesi veya V tuşu): açıkken AimAssist yalnızca **senin seçtiğin tek oyuncuyu** takip eder, kendi kendine hedef değiştirmez.
  Yeni hedefi sen seçersin (V tuşu = nişangahtaki oyuncu, ya da menüden yakındaki oyuncular arasında gezinme).
- Kilit şu durumlarda otomatik bırakılır: hedef ölürse hemen; menzil/görüş dışında, oyundan çıkmış ya da geçersiz kalırsa ayarlanan süre (varsayılan 1.5 sn) sonra; bağlantı kopunca.
- Kilit diske yazılmaz, yalnızca oturum boyunca bellekte tutulur.
- AimAssist ve TriggerNetop aynı anda çalışabilir: AimAssist kamerayı hizalar, ardından Trigger saldırı kontrolü yapar. İkisi birbirinin ayarını/durumunu değiştirmez.

## Modül uyumu (AimAssist + Trigger)
- Görev paylaşımı: **AimAssist hedef takibini**, **Trigger saldırı zamanlamasını** yönetir.
- Sıra: AimAssist tick başında (`START_CLIENT_TICK`) kamerayı günceller, Trigger tick sonunda (`END_CLIENT_TICK`) hizalanmış kameraya göre saldırı kararı verir.
- Her tick'te en fazla bir Trigger profili karar verir (eldeki silahı kapsayan ilk profil: Netop, sonra Sword); iki profil birbirinin zamanlamasını bozmaz.
- Hedef filtresi tek yerde (`core/PlayerTargets`): tüm modüller aynı oyuncu tanımını kullanır.
- Hedef kilidi aktifken Trigger (varsayılan: "Hedef Kilidini Takip Et" açık) yalnızca kilitli oyuncuya vurur.

## Uyumluluk tasarımı
- **Varsayılan: çok oyunculu sunucularda pasif.** Modüller yalnızca tek oyunculu dünyada çalışır.
  Bir sunucuda kullanmak için `config/pearl-combat-optimizer.json` içindeki `allowedServers` listesine adresi
  **sen** eklersin (ör. `"allowedServers": ["benim-sunucum.example"]`). Sunucunun buna izin verdiğinden emin olmak sana aittir.
- Modda **tespit atlatma, gizleme, rastgele "insansılaştırma", paket manipülasyonu, menzil aşma** özelliği yoktur.
  Menzil en fazla 2.9 blok (vanilla sınırının altında), CPS en fazla 12'dir ve her vuruş saldırı bekleme süresine bağlıdır.
- Mod, kendini gizlemez; log'a yüklendiğini yazar.

## Diske ve sisteme ne yapar
- Yazdığı tek dosya: `config/pearl-combat-optimizer.json` (bozuksa ilk kayıtta ek olarak `pearl-combat-optimizer.json.bak`). İçerik değişmediyse yazmaz.
- Ayrı thread, zamanlayıcı, ağ bağlantısı, reflection, dış kütüphane yoktur. Yalnızca Fabric'in client tick ve bağlantı-kopma olaylarına bağlanır.
- Mixin kullanmaz; oyun sınıflarını değiştirmez.

## Hata yönetimi
- Her modül `try/catch` ile çalışır: beklenmeyen hata olursa loglanır, o modül kapatılır, oyun çökmez.
- Bozuk config'te hazır profillerle açılır, bozuk dosya yedeklenir.
- Bağlantı kopunca hedef ve zamanlayıcı durumu sıfırlanır.
- Trigger profilleri aynı tick'te çift vuruş yapmaz; AimAssist ayrı çalışır. Oyuncu fareyi hızlı oynatırsa AimAssist kısa süre durur.

## Kendin denetle
Proje kökünde şu komut hiçbir sonuç döndürmemelidir:

    grep -rnE "Thread|Executor|java.util.Timer|HttpClient|URL\(|Socket|Runtime\.|ProcessBuilder|reflect|Unsafe" src/main/java

Kaynak toplam 18 küçük Java dosyasıdır; `config/`, `core/`, `gui/` paketlerine ayrılmıştır.

Test planı ve sunucu yazılımı notları: `TESTING.md`.

## Sunucu izni (GUI)
Çok oyunculuda menünün sağ üstünde "İzin Ver / İzni Kaldır" düğmesi çıkar. Düğme yalnızca **senin tıklamanla** bağlı olduğun sunucuyu `allowedServers` listesine ekler veya listeden çıkarır. Sunucu sahibinin izni olmayan yerde kullanma.

## W-Tap (Sword profilinde varsayılan açık)
Koşarken vurduktan sonra ileri tuşunu **tam 1 tick** bırakıp geri verir (`core/WTapController`). Yalnızca Trigger bir saldırı yaptıktan sonra, oyuncu koşuyor ve W'ye fiziksel olarak basıyorken çalışır; tuşu basılı hale getirmez, yalnızca fiziksel durumuna geri eşitler. İzin verilmeyen sunucuda, bağlantı kopunca ve hata durumunda iptal edilir. Hazır profilin parçasıdır (Netop ve Sword'da açık); menüde ayrı bir seçenek olarak sunulmaz.
- Hazır örnek config: example-config/pearl-combat-optimizer.json (.minecraft/config/ içine kopyala)

## Bilgisayara hiçbir şey kurmadan derleme (GitHub Actions)
1. Bu klasörü yeni bir GitHub deposuna yükle (web arayüzünden "Upload files" yeterli; `.github` klasörü dahil).
2. Depoda **Actions** sekmesi → "build" iş akışı otomatik çalışır (veya "Run workflow").
3. Bitince çalışmanın altındaki **Artifacts → pearl-combat-optimizer-jar** dosyasını indir, içinden `pearl-combat-optimizer-1.0.0.jar` dosyasını `.minecraft/mods` klasörüne at (`-sources.jar` olmayan).

## Aim Assist düzeltmeleri (v1.1)
- **Trigger ile birlikte çalışma:** Aim, "saldırı tuşu basılı" şartının yanında "bir Trigger profili aktif" durumunu da kabul eder. Trigger kullanırken sol tıkı basılı tutman gerekmez.
- **Kamera kontrolü:** Önceki sürüm, oyuncu bir tick'te 6°'den fazla fare oynatınca Aim'i 0.5 sn kapatıyordu; hızlı PvP'de Aim fiilen sürekli kapalı kalıyordu. Artık yalnızca yardımın **ters yönünde** hareket edilen eksende susar; 20°'den büyük ani hareket (flick) yardımı 4 tick bekletir.
- **Durum sekmesi (GUI):** Aim ve Trigger'ın neden aktif olmadığını canlı gösterir (sunucu izni, eldeki silah, menzildeki/listedeki/açıdaki/görünür oyuncu sayısı, kritik şartı, bekleme, hedef).
- Aim matematiği `core/AimMath` içinde, Minecraft'tan bağımsız; `dev-tests/AimMathTest.java` ile test edilir.

## Modül düzeni (v1.2)
- Üç modül vardır: **TriggerNetop**, **TriggerSword**, **AimAssist**. Ayrı bir "normal TriggerBot" modülü yoktur.
- **Netop ve Sword hazır profildir:** menüde yalnızca Aç/Kapa vardır. CPS, menzil, bekleme, kritik, W-Tap vb. ayarlar kodda sabittir; `pearl-combat-optimizer.json` içine yazılmaz ve dosyadan okunmaz (yalnızca `enabled` saklanır).
  - Netop: netherite kılıç/balta, şarj dolunca hemen vurur (kritik için beklemez), yerde koşarken W-Tap.
  - Sword: kılıç, %95 şarj, W-Tap, CPS 8.
- Her profilin kendi zamanlayıcısı ve W-Tap durumu vardır; birbirinin ayarını veya durumunu değiştirmezler. Aynı kılıç iki profile de uyuyorsa tick başına tek profil karar verir (önce Netop).
- **AimAssist** menüde ayarlanabilir kalır; Netop/Sword ile aynı anda açılabilir.

## Otomatik kit algılama (v1.3)
- Mod kiti kendisi algılar (`core/KitDetector`, yalnızca okur): **Netherite OP** = en az 3 netherite zırh + hotbar'da netherite kılıç/balta; **Sword** = hotbar'da kılıç. Config yüklemek gerekmez.
- Profiller kite göre kendiliğinden seçilir: NETOP kitinde yalnızca **TriggerNetop**, SWORD kitinde yalnızca **TriggerSword** devrede olur. Böylece ikisi aynı anda sahiplenmez ve birbirinden bağımsızdır.
- Envanter 10 tick'te bir okunur; kit değişimi iki ardışık okumayla (~1 sn) onaylanır, anlık envanter değişimleri yok sayılır. Kit değişince (bir Trigger açıksa) ekranda kısa mesaj çıkar.
- Menüde Netop/Sword için yalnızca Aç/Kapa vardır ve algılanan kit gösterilir. Her düğme basışında ayarlar otomatik kaydedilir; ayrıca bağlantı kopunca ve oyun kapanırken de kaydedilir.
- Gereksiz saldırı önlemleri: menzil oyunun gerçek etkileşim menzilini aşmaz, hasar sonrası dokunulmazlıktaki hedefe ve giriş sonrası ilk 1 sn vurulmaz. Ayrıntı: `docs/UYUMLULUK.md`.

## TriggerNetop düzeltmeleri (v1.4) – TriggerSword'a dokunulmadı
Eski TriggerNetop'un yavaş ve tutarsız olmasının nedenleri bulundu ve yeni, Netop'a özel dosyalarda (`TriggerNetopModule`, `NetopTargets`, `SprintTapSequence`) düzeltildi:
- **Fazladan 1 tick bekleme:** saldırı şarjı `+0.0` tick ile ölçülüyordu, oyunun hasar hesabı `+0.5` kullanır. Kılıçta her vuruşta 50 ms boşa bekleniyordu (650 → 600 ms). Artık vanilla ile aynı ölçülür.
- **Kritik için bekleme kaldırıldı:** eski profil yalnızca düşerken vurabiliyordu. Artık şarj dolunca hemen vurur; o an düşüyorsan vuruş kendiliğinden kritik olur.
- **Tutarsız zamanlama:** duvar saatine bağlı CPS zamanlayıcısı kaldırıldı; zamanlama yalnızca tick tabanlı saldırı şarjına bağlı (aralık her seferinde aynı).
- **W-Tap:** koşma durumu saldırıdan ÖNCE okunur (eski kod saldırıdan sonra okuyordu); yalnızca yerdeyken, koşarken ve W basılıyken çalışır; tam 1 tick bırakır, sonra tuşu geri verip koşuyu yeniden başlatır (sprint tuşu basılı olmasa da).
- **Hedef algılama:** nişangahtaki ilk varlık hedeftir (arada yaratık varsa arkadaki oyuncuya vurulmaz); duvar kontrolü mesafe karşılaştırır (duvara yaslı hedef artık yanlışlıkla engellenmez); yaratıcı moddaki oyuncular atlanır.
- Gereksiz saldırı önlemleri: dokunulmazlık penceresindeki hedefe vurulmaz, iki saldırı arası en az 3 tick.
- Testler: `dev-tests/NetopTimingTest.java`.

## Sürümler (v1.5)
Minecraft 1.21.11 · Java 21 · Fabric Loader 0.19.5 · Fabric API 0.141.6+1.21.11 · Yarn 1.21.11+build.6 · Loom 1.16 (`fabric-loom-remap`) · Gradle 9.4.1. Ayrıntı: `docs/SURUMLER.md`. Derleme öncesi kontrol: `bash scripts/check-versions.sh`.
