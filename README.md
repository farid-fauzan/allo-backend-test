# Allo Bank Backend Test — Shared Expense Manager

REST API berbasis Spring Boot untuk mengelola pengeluaran bersama dan menghitung siapa yang berutang kepada siapa.

## Tech Stack

- Java 17
- Spring Boot 3.2.5
- Spring Data JPA + H2 (in-memory)
- Maven
- Docker (multi-stage build)

## Cara Menjalankan

### Lokal

```bash
mvn spring-boot:run
```

Aplikasi berjalan di **http://localhost:4110**

### Docker

```bash
docker build -t allo-expense .
docker run -p 4110:4110 allo-expense
```

---

## API Endpoints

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
  "totalExpenses": 400000.00,
  "serviceChargePct": 8,
  "serviceChargeAmount": 32000.00,
  "grandTotal": 432000.00,
  "settlements": [
    { "from": "Bob", "to": "Alice", "amount": 50000.00 },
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
"farid-fauzan" → lowercase → jumlah Unicode = 1208 → 1208 % 10 = 8%
```

Nilai ini dihitung secara programatik di `ServiceChargeCalculator.java`, bukan hardcoded.

---

## Perhitungan Settlement

Algoritma greedy two-pointer:
1. Hitung net balance tiap peserta: total yang dibayarkan dikurangi total yang menjadi tanggung jawabnya
2. Pisahkan peserta yang punya kredit (positif) dan debit (negatif)
3. Selesaikan utang dengan mencocokkan creditor dan debtor secara greedy untuk meminimalkan jumlah transaksi

Semua nilai moneter menggunakan `BigDecimal` dengan presisi 4 desimal dan pembulatan `HALF_UP`.

---

## Menjalankan Unit Test

```bash
mvn test
```

5 unit test mencakup:
- Split 3 orang rata
- Beberapa expense dengan net balance
- Perhitungan service charge
- Kasus tanpa expense
- Direct mapping settlement

---

## Design Decision

**Pertanyaan:** Apa keputusan desain tersulit yang kamu buat, dan trade-off apa yang kamu terima?

Keputusan terberat adalah memilih **H2 in-memory** sebagai database. Trade-off yang diterima: data hilang saat aplikasi restart. Ini dipilih karena simplisitas setup (tidak perlu migrasi atau konfigurasi eksternal), sehingga reviewer bisa langsung menjalankan aplikasi tanpa dependensi tambahan. Jika ini production, saya akan pakai PostgreSQL dengan Flyway untuk migrasi.

Keputusan lain yang sulit adalah algoritma settlement greedy vs. optimal. Saya memilih greedy dua-pointer karena hasilnya dapat diprediksi dan mudah ditest — trade-off: bukan solusi optimal untuk kasus edge tertentu, tapi jauh lebih maintainable.
