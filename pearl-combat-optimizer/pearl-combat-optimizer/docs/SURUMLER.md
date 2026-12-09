# Sürümler ve doğrulama

| Bileşen | Önceki | Güncel | Durum |
|---|---|---|---|
| Minecraft | 1.21.11 | 1.21.11 | Değişmedi (hedef sürüm) |
| Java | 21 | 21 | Minecraft 1.21.11 için Java 21+ gerekir; derleme hedefi, CI ve `fabric.mod.json` 21 |
| Fabric Loader | 0.18.4 | **0.19.5** | Maven'de mevcut; 1.21.11 modları 0.19.5+ ile yayımlanıyor |
| Fabric API | 0.141.1+1.21.11 | **0.141.6+1.21.11** | 1.21.11 için en güncel yayın (Modrinth) |
| Yarn eşlemeleri | 1.21.11+build.4 | **1.21.11+build.6** | Maven'de mevcut. Yarn bu sürümden sonra güncellenmez |
| Fabric Loom | `fabric-loom` 1.14-SNAPSHOT | **`net.fabricmc.fabric-loom-remap` 1.16-SNAPSHOT** | Fabric dokümanı, 1.21.11 gibi obfuscated sürümler için `-remap` eklentisini önerir; eski kimlik yalnızca uyumluluk içindir |
| Gradle | 9.2.1 | **9.4.1** | Loom 1.16 en az Gradle 9.4 ister |

## Notlar
- Yarn, 1.21.11'den sonra kullanılmayacak (26.1 ve sonrası eşlemesizdir). Bu mod 1.21.11 hedeflediği için Yarn'da kalır; ileride 26.x'e geçilirse Mojang eşlemelerine taşınması gerekir.
- `fabric.mod.json` bağımlılıkları değişmedi: `minecraft ~1.21.11`, `java >=21`, `fabricloader >=0.18.0`, `fabric-api *`.
- Derleme öncesi kontrol: `bash scripts/check-versions.sh` (ağ gerekir; `--dry` yalnızca adresleri listeler). GitHub Actions bunu derlemeden önce otomatik çalıştırır.
- Bu kontrol sürümlerin var olduğunu ve dosyalar arasında tutarlı olduğunu doğrular. Kodun bu sürümlerle derlenip çalıştığını doğrulamaz; bunu yalnızca gerçek derleme gösterir.
