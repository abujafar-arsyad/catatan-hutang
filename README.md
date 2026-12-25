# Catatan Hutang

Aplikasi Android untuk mencatat hutang dan piutang keluarga dengan tenang. Setiap cicilan disambut kelopak bunga dan kalimat penyemangat, dan setiap hutang yang lunas menjadi satu bunga di halaman kenangan.

- Berbahasa Indonesia, mata uang Rupiah (`Rp1.250.000`)
- Sepenuhnya offline: tanpa akun, tanpa iklan, dan **tanpa izin internet**
- Android 8.0 (API 26) ke atas

**Unduh APK:** lihat halaman [Releases](../../releases).

## Tangkapan layar

Semua nama dan angka pada gambar ini fiktif.

| Beranda | Detail | Cicilan | Lunas |
| :---: | :---: | :---: | :---: |
| <img src="docs/beranda.png" alt="Beranda dengan sisa hutang dan ranting bunga" width="200"> | <img src="docs/detail.png" alt="Detail hutang dan riwayat cicilan" width="200"> | <img src="docs/cicil.png" alt="Kartu penyemangat setelah membayar cicilan" width="200"> | <img src="docs/lunas.png" alt="Perayaan saat hutang lunas" width="200"> |

## Fitur

- **Hutang Saya** dan **Piutang** dalam dua tab dengan total terpisah
- Cicilan bisa ditambah, diubah, atau dihapus; sisa dihitung ulang otomatis, dan penghapusan bisa diurungkan
- Jatuh tempo boleh dikosongkan
- Ucapan khusus saat mencapai 25%, 50%, 75%, dan lunas
- Pencarian, saringan status, dan urutan
- Bagikan ringkasan sebagai gambar PNG atau teks WhatsApp
- Tema Dusty Rose, Lavender, Hijau Mint, Biru Langit; terang atau gelap
- Kunci PIN, cadangan dan pemulihan data (JSON)

## Tentang data

Data hanya tersimpan di HP. Menghapus aplikasi juga menghapus datanya, jadi buat cadangan lewat **Setelan > Cadangkan Data**. PIN adalah kunci ringan untuk layar aplikasi; data dan berkas cadangan tidak dienkripsi.

## Struktur kode

```
app/src/main/
├── assets/index.html      # Seluruh aplikasi: tampilan, logika, ucapan (tanpa framework)
├── java/.../MainActivity.java  # WebView, penyimpanan berkas, bagikan, simpan ke Galeri/Download
└── res/                   # Ikon dan warna
```

`index.html` juga bisa dibuka langsung di browser untuk mencoba tampilan.

## Cara build

Butuh JDK 17+ dan Android SDK 36.

```
gradlew assembleDebug
```

Untuk APK rilis, salin `keystore.properties.example` menjadi `keystore.properties`, isi dengan kunci Anda, lalu jalankan `gradlew assembleRelease`. Jangan commit kunci tersebut.
