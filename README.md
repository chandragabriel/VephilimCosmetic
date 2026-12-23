# VephilimCosmetic 2.0.0-RC1 • Addon HMCCosmetics

Paper 1.21.11, Java 21. Build dengan Gradle 8.14.3 dan perintah `gradle clean build`.
Branch ini mengganti mesin RC11. Kode renderer lama dipertahankan untuk pengujian regresi saja dan dikecualikan dari JAR.

## Instalasi

1. Hentikan server uji. Cadangkan folder VephilimCosmetic dan HMCCosmetics serta JAR lama. Lepaskan JAR VephilimCosmetic RC11. Jangan jalankan dua versi sekaligus.
2. Pasang HibiscusCommons 0.9.2, HMCCosmeticsRemapped 2.9.1 dan JAR addon di plugins. Pasang Vault beserta penyedia ekonomi untuk pembelian. ItemsAdder opsional untuk tampilan menu. Ekstrak ZIP GUI RC11 ke plugins/ItemsAdder jika belum ada, buat ulang pack dengan /iazip dan terima pack.
3. Isi kosmetik dan model pada HMCCosmetics. Gunakan ID unik serta izin per item. Addon membaca katalog HMC secara langsung. Model RC11, slot khusus, warna preset, saldo dan kepemilikan lama tidak dikonversi otomatis. Saldo tetap dikelola penyedia ekonomi.
4. Jalankan server. Gunakan /vcos untuk membuka menu. /cosmetic dan /cosmetics tetap milik HMC. Addon mengalihkan event menu utama HMC ke GUI Vephilim jika replace-main-menu aktif. Ubah posisi dan ikon di menus/main.yml.
5. Atur npc-location, viewer-location, leave-location, permission, distance dan default-menu yang valid di wardrobes HMCCosmetics. Hindari lokasi bawaan nol. Restart setelah mengatur HMC. Jalankan /cosmeticadmin room default jika ID ruang adalah default. Berikan izin ruang sesuai HMC kepada pemain. /vcos room atau tombol pintu akan masuk atau keluar dengan transisi HMC. Untuk membuka GUI otomatis saat masuk, aktifkan wardrobe.menu-options.enter-open-menu pada HMC.

## Toko

- /vcos shop membuka katalog berharga. /vcos cari <nama> mencari ID. Shift + klik kiri menandai favorit. Simpan maksimal lima set dengan klik kanan pada nomor set. Klik kiri memakainya. Set kosong melepas semua.
- Admin dengan vephilimcosmetic.admin bisa klik kanan item dalam katalog untuk mengisi perintah harga atau menjalankan /cosmeticadmin price beanie 5000. Nilai 0 menghapus harga tanpa mencabut hak beli. Toko awalnya kosong. /cosmeticadmin reload memuat ulang addon.yml dan GUI setelah perubahan.
- ID penjualan hanya huruf kecil, angka, tanda hubung dan garis bawah (1–64). Permission HMC harus unik, tepat hmccosmetics.<id>, tanpa izin anak. Item publik dan izin bersama tidak dijual. Pemain yang sudah punya izin bisa langsung memakai kosmetik. Uji toko memakai akun non-OP tanpa wildcard.
- Pembelian dikonfirmasi dengan klik kedua dalam 10 detik. Vault memotong saldo sekali, lalu addon menyimpan ID di hmc-purchases/<uuid>.json dan memberi izin sesi Bukkit setiap login. HMC mengurus equip, unequip, render dan penyimpanan slot aktif. Pastikan plugin permission server mendukung Bukkit attachments.
- Jika jurnal PREPARED atau WITHDRAWN tertinggal, pembelian berikutnya diblokir. Cocokkan purchase-journal/<uuid>.json dengan riwayat penyedia ekonomi dan hmc-purchases sebelum rekonsiliasi manual. Jangan menghapus jurnal atau mengulang pemotongan tanpa pemeriksaan.
- Untuk pengalihan eksplisit pembelian lama, gunakan legacy: {beanie: demo_hat} di addon.yml. Kunci adalah ID HMC, nilai adalah ID di players/<uuid>.json RC11. Periksa kepemilikan sebelum memetakan. Data lama tidak ditimpa. Preset HMC baru tersimpan di PDC pemain. Mesin emote, trail, aura, spray, pengaturan rig, admin editor dan API RC11 tidak aktif.

## Uji penerimaan sebelum produksi

Gunakan dua akun untuk mengamati backpack saat berjalan, berlari, jongkok, berputar, teleport dan relog. Bandingkan hasil dengan equip langsung dari HMC. Periksa izin ruang dan lokasi keluar, menu tanpa pack, penolakan saldo, perubahan harga, klik ganda, koneksi ulang serta item yang hilang dari katalog. Hentikan server dan pulihkan backup jika perlu rollback. Rekonsiliasi pembayaran baru sebelum memulihkan data lama.
