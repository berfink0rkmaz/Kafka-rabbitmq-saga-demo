# Saga + Outbox Demo: Spring Boot, Kafka, RabbitMQ, PostgreSQL

Bir sipariş akışını 4 mikroservisle yönetir. Projede şunlar var:
- **Saga pattern** (choreography + telafi adımı)
- **Outbox pattern** (veritabanı ile mesaj yayınını tutarlı yapar)
- **Inbox / idempotent consumer** (aynı mesaj iki kez gelirse iki kez işlenmez)
- **Kafka** (servisler arası olaylar) ve **RabbitMQ** (e-posta görevi)
- **PostgreSQL** (her servisin kendi veritabanı)

## 1. Akış

```
Müşteri -> POST /api/orders
              |
        [order-service]  Sipariş = PENDING  (+ outbox: OrderCreated)
              |  Kafka: order-created
              v
        [inventory-service]  stok ayır
              |-- stok yok --Kafka: stock-rejected--------------> order-service: CANCELLED
              |
              |  Kafka: stock-reserved
              v
        [payment-service]  ödeme al
              |-- başarılı --Kafka: payment-completed-----------> order-service: CONFIRMED
              |
              |-- başarısız --Kafka: payment-failed--+--> order-service: CANCELLED
                                                     +--> inventory-service: stoğu GERİ BIRAK (telafi)

order-service (CONFIRMED veya CANCELLED olunca)
        |  RabbitMQ: notification.queue
        v
[notification-service]  müşteriye e-posta gönder
```

| Servis | Port | Veritabanı | Görevi |
|---|---|---|---|
| order-service | 8081 | orders_db | Sipariş alır, saga sonucunu işler |
| inventory-service | 8082 | inventory_db | Stok ayırır, gerekirse geri bırakır |
| payment-service | 8084 | payment_db | Ödeme alır |
| notification-service | 8083 | notification_db | E-posta gönderir (RabbitMQ), inbox ile duplicate korumalı |
| common | - | - | Ortak olay sınıfları + outbox/inbox kodu |
| api-gateway | 8080 | - | Tek giriş noktası, HTTP isteklerini servislere yönlendirir |

## 2. Çalıştırma

Gereksinimler: Java 17+, Maven 3.9+, Docker.

```bash
docker compose up -d                 # PostgreSQL + Kafka + RabbitMQ
mvn clean install -DskipTests        # common modülü de yerel repoya kurulur

# Ayrı terminallerde:
mvn -pl notification-service spring-boot:run
mvn -pl inventory-service spring-boot:run
mvn -pl payment-service spring-boot:run
mvn -pl order-service spring-boot:run
mvn -pl api-gateway spring-boot:run
```

RabbitMQ paneli: http://localhost:15672 (guest / guest)

## 3. Deneyelim

```bash
# 1) Başarılı sipariş -> CONFIRMED ve e-posta
curl -X POST localhost:8081/api/orders -H "Content-Type: application/json" \
  -d '{"productId":"P-100","quantity":5,"customerEmail":"ayse@example.com","amount":500}'

curl localhost:8081/api/orders       # durumu gör (CONFIRMED olmalı)
curl localhost:8082/api/stock        # P-100: 100 -> 95

# 2) Stok yetersiz -> CANCELLED ("Insufficient stock")
curl -X POST localhost:8081/api/orders -H "Content-Type: application/json" \
  -d '{"productId":"P-100","quantity":999,"customerEmail":"ayse@example.com","amount":500}'

# 3) Ödeme limiti aşıldı -> stok ayrılır, ödeme patlar, TELAFİ ile stok geri gelir -> CANCELLED
curl -X POST localhost:8081/api/orders -H "Content-Type: application/json" \
  -d '{"productId":"P-200","quantity":2,"customerEmail":"ayse@example.com","amount":5000}'
curl localhost:8082/api/stock        # P-200 hâlâ 50 (önce 48'e düştü, sonra geri döndü)
curl localhost:8084/api/payments     # FAILED kaydı

# 4) E-posta gönderilemiyor -> 3 deneme -> notification.dlq (RabbitMQ panelinden bak)
curl -X POST localhost:8081/api/orders -H "Content-Type: application/json" \
  -d '{"productId":"P-100","quantity":1,"customerEmail":"bounce@example.com","amount":100}'
```

Outbox tablosunu görmek için:
```bash
docker exec -it postgres psql -U postgres -d orders_db \
  -c "select event_type, target, published_at from outbox_event order by created_at"
```

## 4. Saga nasıl çalışıyor?

Mikroservislerde tek bir veritabanı transaction'ı birden fazla servisi kapsayamaz. Saga, bir işi **küçük yerel transaction'lar zinciri** olarak yapar. Bir adım başarısız olursa önceki adımlar **telafi** (geri alma) adımlarıyla düzeltilir.

Burada **choreography** kullanıldı: merkezi bir yönetici yok, her servis bir olay dinler, kendi işini yapar ve yeni bir olay yayınlar.

- Adım 1: order-service siparişi `PENDING` kaydeder.
- Adım 2: inventory-service stok ayırır. Telafisi: stoğu geri bırakmak (`onPaymentFailed`).
- Adım 3: payment-service ödemeyi alır. Başarısızsa `PaymentFailed` yayınlar.
- Sonuç: order-service siparişi `CONFIRMED` ya da `CANCELLED` yapar.

"Stok yok" ve "ödeme limiti aşıldı" gibi **iş hataları** exception değil, olaydır (`StockRejected`, `PaymentFailed`). "Veritabanı düştü" gibi **teknik hatalar** ise exception'dır, retry ve DLT ile yönetilir.

### Zaman aşımı (timeout)
Bir sipariş belirli süre `PENDING` kalırsa (ör. payment-service kapalıysa), `PendingOrderTimeoutJob` onu iptal eder, `order-timed-out` olayını yayınlar ve inventory-service ayırdığı stoğu geri bırakır (telafi). Süre `order.timeout.minutes` ayarından değişir.

## 5. Outbox nasıl çalışıyor?

Sorun: "veritabanına yaz + Kafka'ya gönder" iki ayrı işlemdir. Arada çökersek sipariş var ama mesaj yok (ya da tersi) olur.

Çözüm (`common/outbox`):
1. İş kodu, kaydı ve mesajı **aynı DB transaction'ında** yazar: `orders` tablosu + `outbox_event` tablosu. (`OutboxService`, transaction yoksa hata verir.)
2. `OutboxRelay` her saniye `outbox_event` tablosundaki gönderilmemiş satırları okur, Kafka/RabbitMQ'ya yollar, broker onayı gelince `published_at` doldurur.
3. Servis çökse bile mesaj tabloda durur, ayağa kalkınca gönderilir.

Garanti **at-least-once**'tır: nadiren aynı mesaj iki kez gidebilir. Bu yüzden consumer'lar idempotenttir (aşağıda).

## 6. Inbox / idempotent consumer

Her consumer şunu yapar, hepsi **tek transaction'da**:
1. `inbox.markIfNew(eventId)`: bu olayı daha önce işledim mi? Evet ise atla.
2. İşini yap.
3. Varsa yeni olayı outbox'a yaz.

İş yarıda patlarsa transaction geri alınır, "işlendi" kaydı da silinir. Mesaj tekrar gelince baştan düzgün işlenir.

`notification-service` de aynı inbox'ı kullanır (RabbitMQ'dan gelen mesajlar için). Aynı e-posta komutu iki kez gelirse ikincisi atlanır.

## 7. Nerede neden Kafka, nerede neden RabbitMQ?

| Mesaj | Broker | Neden |
|---|---|---|
| order-created, stock-reserved, stock-rejected, payment-completed, payment-failed | **Kafka** | Bunlar "bir şey oldu" bilgisidir (olay). Aşağıdaki nedenler |
| E-posta gönderme isteği | **RabbitMQ** | Bu bir "şunu yap" işidir (görev). Aşağıdaki nedenler |

**Saga olayları neden Kafka?**
- **Aynı olayı birden fazla servis dinleyebilir.** `payment-failed` olayını hem order-service (siparişi iptal et) hem inventory-service (stoğu geri bırak) alır. Kafka'da her servis kendi consumer group'u ile olayın kendi kopyasını okur, birbirini etkilemez.
- **Olaylar silinmez.** Mesajlar belirli bir süre Kafka'da saklanır. Yarın yeni bir servis eklersen (ör. "günlük satış raporu servisi") geçmiş siparişleri baştan okuyabilir.
- **Sıra:** Kafka, aynı topic içinde aynı key'e sahip mesajların sırasını korur. Key `orderId` olduğu için aynı siparişin mesajları aynı partition'a gider. (Bu demoda her olay ayrı topic'tedir ve adımlar birbirini tetikler, yani sıra zaten kendiliğinden korunur. Sıra, aynı topic'e aynı siparişle ilgili birden çok olay yazıldığında asıl önem kazanır.)
- Saga zaten bir "olay akışı"dır; Kafka'nın olay günlüğü modeli buna doğal olarak uyar.

**E-posta neden RabbitMQ?**
- Bu bir **iş kuyruğudur**: tek bir işçi e-postayı gönderir, iş bitince mesaj kuyruktan silinir. Kimse geçmişi yeniden okumak istemez.
- **Mesaj bazında hata yönetimi** RabbitMQ'da hazırdır: retry, DLQ, TTL ayarlarla kurulur (aşağıda anlatıldı).
- Kafka'da tek bozuk mesaj bir partition'ı bekletebilir. Bunu çözmek için retry topic'leri gibi ek düzenek gerekir.

**Dürüst not:** Bu projede iki broker kullanmak **öğrenme amaçlı**dır. Gerçek projede çoğu zaman tek broker (genelde sadece Kafka) yeterlidir. İki broker işletmek ekstra yük getirir. Bunu ancak RabbitMQ'nun kolaylığına gerçekten ihtiyacın varsa yap.

## 8. Terimler (basit anlatımla)

**Event (olay) / Command (komut):** Event, olmuş bir şeyin haberidir: "Sipariş oluşturuldu". Kimin ne yapacağı yayıncıyı ilgilendirmez. Command ise birine verilen emirdir: "Bu kişiye e-posta gönder".

**Consumer group (Kafka):** Bir topic'i dinleyen servis grubu. Her grup mesajların tam kopyasını alır. Grubun içinde birden fazla kopya (instance) varsa mesajları aralarında paylaşırlar. Örnek: `payment-failed` mesajını `order-service` grubu ve `inventory-service` grubu ayrı ayrı alır.

**Partition ve key (Kafka):** Topic, paralel işlemek için parçalara (partition) bölünür. Aynı key'e sahip mesajlar hep aynı partition'a gider, böylece aralarındaki sıra bozulmaz.

**Retry:** Hata olursa işlemi birkaç kez tekrar denemek. Geçici sorunlar (ağ kesildi gibi) bu şekilde düzelir.

**DLQ / DLT (Dead Letter Queue / Topic):** "Ölü mektup kutusu". Retry'lara rağmen işlenemeyen mesaj çöpe atılmaz, bu özel kuyruğa konur. Böylece ana akış tıkanmaz ve bozuk mesajı sonra inceleyebilirsin. RabbitMQ'da adı DLQ (`notification.dlq`), Kafka'da DLT'dir (`order-created.DLT`).

**TTL (Time To Live):** Mesajın "son kullanma tarihi". Bu projede bildirim kuyruğunda 5 dakikadan uzun bekleyen mesaj bayatlamış sayılır ve DLQ'ya atılır. Mantık: 3 gün sonra "siparişiniz onaylandı" e-postası göndermek anlamsızdır. Denemek için `Messaging.NOTIFICATION_TTL_MS` değerini 10000 yap, notification-service'i kapat, sipariş ver ve 10 sn bekle. Mesaj DLQ'ya düşer.

**Idempotent (tekrar edilebilir) işlem:** Aynı işlemi 1 kez de yapsan 10 kez de yapsan sonuç aynıdır. Asansör düğmesine 5 kez basınca asansör 5 kez gelmez. Mesajlaşmada aynı mesaj iki kez gelebildiği için (ağ sorunu, yeniden gönderim) consumer'lar bunu bilmelidir, yoksa stok iki kez düşer.

**Publisher confirm:** Gönderici, broker'dan "mesajı aldım ve kaydettim" onayını bekler. Onay gelmeden outbox kaydı "gönderildi" işaretlenmez.

**At-least-once:** "En az bir kez" teslim. Mesaj kaybolmaz ama bazen iki kez gelebilir. Bunun ilacı idempotent consumer'dır.

## 9. Bilinen sadeleştirmeler

- **Hibernate ddl-auto=update** kullanılıyor. Gerçek projede Flyway/Liquibase ile şema yönetilmeli. Outbox için `published_at IS NULL` filtreli bir index eklenmeli.
- **Ortak `common` modülü:** Olay sözleşmeleri ve outbox kodu paylaşılıyor, öğrenmesi kolay olsun diye. Gerçek projelerde sözleşmeler genelde JSON Schema/Avro ve Schema Registry ile yönetilir.
- **E-posta gönderimi transaction dışıdır.** Servis e-postayı gönderdikten sonra ama veritabanı commit'inden önce çökerse, mesaj yeniden işlenir ve e-posta iki kez gidebilir (çok dar bir aralık). Kesin çözüm, e-posta sağlayıcısına `eventId`'yi "idempotency key" olarak göndermektir. Bu demoda sağlayıcı yok.
- **Outbox relay tek thread, polling:** Yeterince hızlıdır, basittir. Çok yüksek hacimde Debezium (CDC) tercih edilir.
- **Exchange/queue'lar iki serviste de tanımlı:** Kuyruk yokken gönderilen mesaj sessizce kaybolur. Bunu önlemek için yayıncı da topolojiyi tanımlar.
- Testler yok. Sıradaki adım: Testcontainers ile Kafka/RabbitMQ/PostgreSQL entegrasyon testleri.
- **Zaman aşımında bilinen açıklar:** Ödeme alınmış ama `payment-completed` işlenemediyse sipariş iptal olur ve müşteriye **iade** yapılması gerekir (iade adımı yok). İnventory 10 dakikadan uzun kapalı kalırsa, iptal edilmiş siparişin stoğunu sonradan ayırabilir.
