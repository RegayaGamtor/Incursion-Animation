# Incursion: The Last Light (v0.1, Fabric, Minecraft Java 26.2)

STATUS: kode sumber. BELUM pernah di-build atau dijalankan di Minecraft.
Sudah diuji hanya dengan API tiruan (cek kompilasi Java dan simulasi geometri).

## Build jadi .jar (butuh internet)
Cara A (Windows):
1. Pasang JDK 25 (misalnya Eclipse Temurin 25).
2. Ekstrak zip, klik dua kali BUILD.bat. Build pertama mengunduh banyak file.
3. Hasil: build/libs/incursion-0.1.0.jar

Cara B (tanpa pasang Java): unggah isi folder ini ke repo GitHub
(termasuk folder tersembunyi .github), buka tab Actions, unduh "Artifacts".

Kalau gagal, salin tulisan error-nya (mulai dari baris "error:") dan kirim.

## Pasang
Fabric Loader 0.19.3 atau lebih baru untuk 26.2 + Fabric API 26.2.
Taruh Fabric API dan incursion jar di folder mods.

## Pakai
Tekan I (bisa diganti di Controls). Tekan I lagi untuk menghentikan.
Disarankan: world superflat, render distance 12 atau lebih, shader Iris dimatikan.
Mulai dari PREVIEW ANIMATION (2x lebih cepat, tanpa suara), lalu START.

## Skin dan suara
Bawaan: Lightbone = karakter utama, skin kedua = perempuan, plus 5 rekamanmu.
Ganti: seret PNG 64x64 / WAV / OGG ke jendela game saat menu terbuka.
Pilih dulu target PNG (MC/Cewek) atau slot audio. Model Slim/Classic dideteksi otomatis.

## Pengaturan lanjutan
config/incursion/incursion.properties: durasi tiap adegan (scene.1-7),
offset suara dalam detik (offset.api dst.), volume per file (vol.api dst.).

## Waktu (detik, durasi 1x)
1 menghela_nafas | 10 api | 18 air | 28 sialan | 53 aaaaa | 72 cut to black

## Belum ada di v0.1
Sinkronisasi multiplayer, preview skin 3D, pengaturan sensitivitas/kehalusan kamera
dan resolusi, detail per elemen terpisah, awan badai, meteor, distorsi panas,
depth of field, cahaya volumetrik asli, desain menu khusus.

## Kredit aset
Tekstur Bumi/awan: contoh three.js (github.com/mrdoob/three.js), berbasis citra NASA.
Cek lisensinya sebelum membagikan mod ke publik. Efek suara sfx_*: dibuat sintetis.
