# Allo Bank Backend Test — Shared Expense Manager

REST API berbasis Spring Boot untuk mengelola pengeluaran bersama dan menghitung siapa yang berutang kepada siapa.

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring Data JPA + MySQL 8.4
- Maven
- Docker (multi-stage build) + docker-compose
- springdoc-openapi (Swagger UI)

## Identitas

- **GitHub username:** `farid-fauzan`
- **Service charge:** **8%** (dihitung dari username, lihat bagian Service Charge)

---

## Cara Menjalankan

### Opsi 1 — Docker Compose (paling mudah, tanpa setup manual)

```bash
docker compose up --build
```

Perintah ini menjalankan MySQL 8.4 dan aplikasi sekaligus. Aplikasi berjalan di **http://localhost:4110**.

### Opsi 2 — Lokal dengan MySQL yang sudah terpasang

Buat database kosong (opsional, aplikasi akan membuatnya otomatis), lalu jalankan:

```bash
mvn spring-boot:run
```

Konfigurasi koneksi bisa di-override lewat environment variable:

| Variable | Default |
|---|---|
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/allo_expense?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=Asia/Jakarta&allowPublicKeyRetrieval=true` |
| `SPRING_DATASOURCE_USERNAME` | `root` |
| `SPRING_DATASOURCE_PASSWORD` | *(kosong)* |

Contoh (Windows PowerShell):
```powershell
$env:SPRING_DATASOURCE_PASSWORD = "password-mysql-kamu"
mvn spring-boot:run
```

### Opsi 3 — Docker saja

Membutuhkan MySQL yang bisa diakses dari container:

```bash
docker build -t allo-expense .
docker run -p 4110:4110 \
  -e SPRING_DATASOURCE_URL="jdbc:mysql://host.docker.internal:3306/allo_expense?useSSL=false&allowPublicKeyRetrieval=true" \
  -e SPRING_DATASOURCE_USERNAME=root \
  -e SPRING_DATASOURCE_PASSWORD=password-mysql-kamu \
  allo-expense
```

### Swagger UI

Setelah aplikasi jalan: **http://localhost:4110/swagger-ui.html**

---

## API Endpoints

Semua error mengembalikan JSON `{"error": "..."}`. Validasi input gagal mengembalikan `400` dengan `details` per field.

### 1. Buat Grup Pengeluaran

```
POST /api/groups
```

**Request:**
```json
{
  "name": "Trip Bali",
  "participants": ["Alice", "Bob", "Charlie"]
}
```

**Response (201):**
```json
{
  "id": 1,
  "name": "Trip Bali",
  "participants": [
    { "id": 1, "name": "Alice" },
    { "id": 2, "name": "Bob" },
    { "id": 3, "name": "Charlie" }
  ]
}
```

**curl:**
```bash
curl -X POST http://localhost:4110/api/groups \
  -H "Content-Type: application/json" \
  -d '{"name":"Trip Bali","participants":["Alice","Bob","Charlie"]}'
```

---

### 2. Tambah Pengeluaran

```
POST /api/groups/{groupId}/expenses
```

**Request:**
```json
{
  "description": "Makan Siang",
  "amount": 300000,
  "paidByParticipantId": 1,
  "beneficiaryParticipantIds": [1, 2, 3]
}
```

Aturan:
- `amount` harus lebih dari 0
- `paidByParticipantId` dan setiap `beneficiaryParticipantIds` harus anggota grup tersebut
- `beneficiaryParticipantIds` tidak boleh berisi `null` atau ID duplikat

**Response (201):**
```json
{
  "id": 1,
  "description": "Makan Siang",
  "amount": 300000,
  "paidBy": "Alice",
  "beneficiaries": ["Alice", "Bob", "Charlie"]
}
```

**curl:**
```bash
curl -X POST http://localhost:4110/api/groups/1/expenses \
  -H "Content-Type: application/json" \
  -d '{"description":"Makan Siang","amount":300000,"paidByParticipantId":1,"beneficiaryParticipantIds":[1,2,3]}'
```

---

### 3. Lihat Ringkasan Settlement

```
GET /api/groups/{groupId}/settlement
```

**Response (200):**
```json
{
  "groupId": 1,
  "groupName": "Trip Bali",
  "totalExpenses": 300000.00,
  "service_charge_pct": 8,
  "service_charge_amount": 24000.00,
  "grandTotal": 324000.00,
  "settlements": [
    { "from": "Bob", "to": "Alice", "amount": 100000.00 },
    { "from": "Charlie", "to": "Alice", "amount": 100000.00 }
  ]
}
```

**curl:**
```bash
curl http://localhost:4110/api/groups/1/settlement
```

---

## Service Charge

`service_charge_pct` dihitung dari GitHub username **farid-fauzan**:

```
"farid-fauzan" → lowercase → jumlah nilai ASCII = 1208 → 1208 % 10 = 8
```

`service_charge_amount` = total expense × `service_charge_pct` / 100.

Nilai ini dihitung secara programatik di `ServiceChargeCalculator.java` dari `app.github-username`, bukan hardcoded.

---

## Perhitungan Settlement

1. Hitung saldo bersih tiap peserta: total yang dibayarkan dikurangi total bagian yang menjadi tanggungannya. Setiap expense dibagi rata ke semua beneficiary.
2. Bulatkan saldo ke sen (`HALF_UP`). Selisih pembulatan dibebankan ke satu debitor, sehingga total saldo tepat nol dan pembayaran selalu cocok sampai sen.
3. Pisahkan peserta yang punya kredit (positif) dan debit (negatif), lalu cocokkan secara greedy dua-pointer.

Perhitungan internal memakai `BigDecimal` dengan presisi 4 desimal; `float` dan `double` tidak dipakai untuk nilai uang.

---

## Menjalankan Unit & Integration Test

```bash
mvn test
```

Test H2 in-memory dipakai otomatis (`src/test/resources/application.properties`), jadi tidak butuh MySQL.

Mencakup:
- `SettlementServiceTest`: split rata, net balance dari beberapa expense, service charge, tanpa expense, direct mapping
- `SettlementRoundingTest`: split yang tidak habis dibagi dan saldo tepat nol setelah pembulatan
- `ServiceChargeCalculatorTest`: nilai 8% untuk `farid-fauzan`, case-insensitive, dan contoh dari spec (`johndoe47` → 0%)
- `ApiIntegrationTest`: alur end-to-end lewat HTTP, validasi `null` dan duplikat beneficiary (400), grup tidak ditemukan (404)

---

## Design Decision

**Pertanyaan:** Apa keputusan desain tersulit yang kamu buat, dan trade-off apa yang kamu terima?

Keputusan terberat adalah soal presisi uang: saldo dihitung dengan 4 desimal, lalu dibulatkan ke sen dengan selisih pembulatan dibebankan ke satu debitor, supaya pembayaran yang muncul selalu cocok dengan total yang harus dibayar. Trade-off-nya, satu peserta menanggung selisih beberapa sen yang tidak adil secara matematis, tetapi hasilnya bisa diverifikasi sampai sen. Keputusan lain adalah database: saya pindah dari H2 ke MySQL dengan docker-compose, sehingga data tidak hilang saat restart, dengan biaya setup yang sedikit lebih berat. Algoritma settlement memakai greedy dua-pointer yang mudah dijelaskan dan ditest, tetapi tidak menjamin jumlah transaksi minimum untuk semua kasus.
