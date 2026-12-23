# VephilimCosmetic 2.0.0-RC3 • Addon HMCCosmetics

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

## Rig RC2 • Paper Java 1.21.11

Pakai hanya satu JAR VephilimCosmetic. Cadangkan data dan matikan server sebelum menggabungkan folder plugins dari ZIP. Paket tidak menyertakan JAR dependency. Untuk demo, ItemsAdder wajib menggabungkan folder vephilim_rig. Jalankan /iazip setelah startup, distribusikan pack terbaru dan reconnect. Periksa log "HMC backpack rigs" bernilai dua ID. Tidak perlu memasang ulang ZIP GUI opsional jika sudah memakai GUI RC11.

- Demo vp_aurora_wings dan vp_tidal_tail memakai slot BACKPACK secara bergantian. Berikan izin hmccosmetics.vp_aurora_wings atau hmccosmetics.vp_tidal_tail untuk tes tanpa pembelian. Untuk toko gunakan /cosmeticadmin price vp_aurora_wings 5000 dan /cosmeticadmin price vp_tidal_tail 3500. Harga tersebut hanya contoh.
- Uji lewat /vcos dengan dua pemain. Periksa idle, sprint, lompat, terbang/gliding, ganti kosmetik, hide, wardrobe, lepas, relog dan restart. Pastikan tidak ada model ganda. Periksa posisi pada skin dan skala server yang digunakan.
- HMC 2.9.1 mengurus mount, rotasi, sesi dan daftar penonton. Addon mengirim perubahan model melalui UserBackpackManager.setItem pada 10 fps hanya untuk ID terdaftar. Saat wardrobe, HMC menampilkan model dasar statis. Backpack dengan firstperson-item tidak dianimasikan. Tidak ada rig pada slot selain BACKPACK. Rig terkompilasi menggunakan rotasi multi-sumbu Java 1.21.11. Bedrock dan client lebih lama belum diuji.
- Untuk mematikan animasi, tambahkan rig-enabled: false di addon.yml lalu /cosmeticadmin reload. RC1 memakai nilai default aktif jika kunci belum ada. Untuk menghapus demo, hapus masing-masing manifest, config rig_vp_* di HMCCosmetics dan folder contents/vephilim_rig khusus demo setelah server dimatikan. Jangan hapus model kustom lain. Buat ulang pack.

### Konversi model milik sendiri

Gunakan Python 3.10+ dengan hmc_rig.py dan bbmodel_import.py dalam folder yang sama. Dari repo jalankan:

    python tools/hmc_rig.py output --input sayap.bbmodel --name sayap --offset 0 -19 -6

Pakai ID baru yang tidak bentrok. Tanpa --input, tool membuat kedua demo. Parameter offset mengatur translasi head model. Pakai folder output kosong, periksa file sebelum digabungkan. Model memakai format Blockbench 4.5 dengan kubus dalam grup, satu PNG tertanam, bind pose tanpa rotasi, keyframe rotasi numerik linear atau catmullrom. Namai animasi idle (wajib), run, jump dan fly. Klip lain diabaikan. Tidak mendukung mesh, ekspresi, kanal posisi/scale atau model dengan rotasi bind. Tool mengolah hierarki menjadi frame resource pack sebelum instalasi. Untuk penyesuaian offset, buat ulang file dan jalankan /iazip lagi.

## RC3 • Pendaftaran kosmetik dan akses admin

Daftarkan model terlebih dahulu di ItemsAdder jika diperlukan. Buat plugins/HMCCosmetics/cosmetics/koleksi.yml dengan ID yang belum dipakai. Contoh untuk item ItemsAdder yang sudah ada:

```yaml
mahkota:
  slot: HELMET
  permission: hmccosmetics.mahkota
  item:
    material: itemsadder:vephilim:mahkota
    name: "<gold>Mahkota"
```

Ganti vephilim:mahkota dengan namespace dan ID yang terpasang. Restart server. Jika memakai reload HMC, lanjutkan dengan /cosmeticadmin reload. Buka /vcos lalu Semua kosmetik. Harga bersifat opsional. Tetapkan melalui klik kanan item sebagai admin atau /cosmeticadmin price mahkota 5000.

OP secara default atau pemain dengan vephilimcosmetic.admin bisa memakai item di GUI, toko dan preset tanpa membayar. Tombol Milikku juga memuat seluruh katalog untuk admin. Addon tidak menulis kepemilikan permanen untuk akses ini. Untuk item dengan izin unik hmccosmetics.<id> yang memenuhi aturan toko, addon memberi izin sesi agar HMC dapat memeriksa akses. Izin kustom lain hanya memperoleh akses langsung melalui GUI addon dan bisa dilepas oleh pemeriksaan HMC saat relog atau keluar dari wardrobe. Izin masuk ruang tetap mengikuti HMC. Pencabutan admin diperiksa setiap detik dan pada interaksi katalog. Hak admin juga mencakup pengaturan harga dan ruang. Jangan berikan kepada pemain biasa.
