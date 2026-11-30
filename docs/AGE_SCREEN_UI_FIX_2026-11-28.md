# POFRA – Yaş doğrulama ekranı düzeltmeleri (28.11.2026)

## Yapılan değişiklikler
- Yaş doğrulama ekranına kaydırmalı seçim ve manuel sayı girişi modları eklendi.
- Gün, ay ve yıl alanları her iki giriş yönteminde de ayrı tutuldu.
- Yıl seçimi 1900–cihazın mevcut yılı aralığında; yıl metinleri binlik ayraç kullanmadan gösteriliyor.
- Geçersiz takvim tarihleri ve gelecekteki tarihler reddediliyor.
- Açık/koyu tema algılanarak panel, yüzey, metin, ikincil metin, kenarlık ve vurgu renkleri ayrı ayrı ayarlanıyor.
- Android TV için daha geniş alanlar, büyük metinler ve odak durumunda belirgin kenarlık eklendi. D-pad ile mod ve alan seçimi destekleniyor; manuel alanlar TV ekran klavyesiyle kullanılabilir.
- Tam doğum tarihi kalıcı olarak kaydedilmiyor; yalnızca `child` veya `adult` yaş grubu saklanıyor.
- Değişiklikler `MainActivity.kt` içindeki yaş doğrulama ekranıyla sınırlı tutuldu; diğer medya oynatma ve reklam akışları bilerek değiştirilmedi.

## Test durumu ve sınırlamalar
- XML dosyaları ayrıştırılarak kontrol edildi.
- Kaynakta iki giriş modu, tema algılama, düz yıl gösterimi ve yalnızca yaş grubu saklama kontrolleri doğrulandı.
- Android derlemesi bu ortamda tamamlanamadı: Gradle Wrapper `services.gradle.org` adresine erişmeye çalışırken DNS `UnknownHostException` hatası verdi.
- Bu nedenle bu ZIP için başarılı Gradle derlemesi, AAB üretimi veya gerçek cihaz testi iddia edilmemektedir.
- Android mobil ve özellikle Android TV'de D-pad, ekran klavyesi, odak görünürlüğü ve açık/koyu tema manuel olarak test edilmelidir.
