# Anti-cheat ve Sunucu Uyumluluk Notları

> Bu not genel bilgidir; her anti-cheat farklı çalışır. Modun gerçek sunucularda test edilmediğini unutma.
> Modun **tespit atlatma, gizleme veya algılamayı kandırma** özelliği yoktur ve eklenmeyecektir.

## Anti-cheat sistemleri genel olarak neye bakar (savaş denetimleri)
- **Menzil / hitbox:** saldırının gözden hedefin kutusuna mesafesi, ping toleransıyla.
- **Saldırı yönü ve çoklu hedef:** vurulan varlığın gerçekten bakış yönünde olması, kısa sürede birden çok hedefe vurulmaması, duvar arkasına vurulmaması.
- **Tıklama düzeni:** saniyedeki tıklama sayısı ve tıklamalar arası sürenin düzenliliği.
- **Saldırı bekleme süresi:** dolmadan yapılan vuruşlar.
- **Dönüş (rotation) analizi:** bakış hareketlerinin insan girdisine uyup uymadığı.
- **Hareket / kritik tutarlılığı:** havada olma, koşma ve kritik vuruş durumlarının hareket tahminiyle uyumu.
- **Paket sırası ve geçerlilik:** vanilla istemcinin üretemeyeceği paketler.

Bu denetimler **sunucu tarafında** çalışır. Bu mod vanilla paketler üretir, ama otomatik saldırı ve nişan davranışının kendisi (tepki süresi, ritim, dönüş düzeni) analiz edilebilir. Bu yüzden izinsiz sunucuda ban riski vardır.

## Modun "hatalı saldırı / çakışma" önlemleri
- Menzil, hazır profil değeri ile oyunun gerçek **varlık etkileşim menzili** (sunucu bunu değiştirebilir) arasından küçüğüdür; asla aşılmaz.
- Saldırı yalnızca bekleme süresi dolunca; hasar sonrası dokunulmazlık penceresindeki hedefe vurulmaz.
- Duvar arkasına vurulmaz; yalnızca oyuncu listesinde kayıtlı oyunculara vurulur (hayvan/NPC/armor stand yok).
- Girişten/yeniden doğmadan sonraki ilk 1 saniye saldırı yapılmaz; GUI açıkken, kalkan/yemek kullanırken, ölüyken saldırı yapılmaz.
- Çift saldırı koruması: elle yapılan tıklamadan sonra bekleme dolmadığı için Trigger ikinci vuruşu yapmaz.
- Bir modül hata verirse kaydedilir, o modül kapatılır, oyun çökmez; bağlantı kopunca tüm durum sıfırlanır.
- Kit algılama yalnızca okur (zırh + hotbar); sunucuya hiçbir şey göndermez.

## Sunucu yazılımları (analiz; test edilmedi)
- **Paper / Spigot / Purpur / Folia:** modlu istemci vanilla gibi görünür; mod özel kanal veya plugin mesajı göndermez.
- **Velocity / BungeeCord:** proxy modlu istemciyi vanilla gibi iletir.
- **ViaVersion:** istemci 1.21.11 olduğu sürece paketler değişmez.
- Oyuncu listesinde (tab) oyuncuları gizleyen eklentilerde (vanish/NPC/minigame) o oyuncular hedef sayılmaz.

## İstemci çakışmaları
- Aynı tuşları kullanan modlar: R, G, H, V, Sağ Shift → Kontroller menüsünden değiştir.
- Başka bir saldırı/nişan modu aynı anda açıksa çift saldırı veya kamera çakışması olur; birlikte kullanma.

## Sunucu sahibi izin veriyorsa
Doğru yol, hesabın anti-cheat'te **muaf tutulmasıdır**; çoğu anti-cheat bunun için izin düğümü veya muaf listesi sunar. Modu gizlemeye çalışmak yerine sahibiyle muafiyeti ayarla.
