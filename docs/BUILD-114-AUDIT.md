# SMART KUTU — Audit menyeluruh (asas Build #114)

## Skop dan asas audit

- Repository: `9w2ncp-stack/Depositsgame`
- Asas: Build #114, commit `54d0cd9481f9dddaf8f9947278dc2793880513ca`
- Cabang kerja: `audit/restructure-from-build114`
- Aplikasi: Android WebView dengan satu fail utama HTML/CSS/JavaScript.
- Storan utama: `localStorage` menggunakan kunci `smart-kutu-multigroup-v1`; pilihan UI disimpan berasingan.

## Penemuan awal yang disahkan daripada kod

1. **Logik penerima silang kumpulan sudah wujud.** Pemilih penerima mengumpulkan ahli daripada kumpulan aktif; agihan menggunakan had kutipan gabungan.
2. **Rekod jadual dan serahan disimpan pada kumpulan sumber.** Rujukan penerima diselesaikan secara global melalui ID ahli. Ini perlu dikekalkan dengan jelas dalam UI dan laporan.
3. **Risiko integriti data ditemui pada pemadaman ahli.** Sebelum pembaikan, semakan pemadaman hanya melihat jadual dan bayaran kumpulan aktif. Ahli yang dirujuk sebagai penerima dalam kumpulan lain boleh dipadam dan meninggalkan rujukan silang yang rosak.
4. **Pembaikan integriti dibuat:** pemadaman ahli kini disekat jika ID ahli digunakan dalam jadual penerima, rekod serahan atau rekod kutipan di mana-mana kumpulan. Arahan aplikasi menggalakkan nyahaktif supaya sejarah kekal.
5. **Panel audit data ditambah:** halaman Laporan kini mempunyai semakan baca sahaja untuk ID kumpulan/ahli pendua, rujukan penerima/pembayaran/serahan yatim, nombor pusingan berulang, amaun tidak sah, perbezaan sasaran kumpulan dan serahan melebihi kutipan disahkan.
6. **Backup/restore:** format utama ialah versi 4; pemulihan versi 3 turut disokong. Pemulihan menggantikan data semasa selepas pengesahan pengguna.
7. **Struktur kod:** kebanyakan UI, model data, logik kewangan dan eksport berada dalam satu fail 134 KB. Ini menyukarkan ujian regresi dan meningkatkan risiko perubahan silang modul.
8. **Ujian automatik:** tiada suite ujian aplikasi yang jelas didokumenkan dalam README. Pengesahan perlu ditambah sebelum perubahan struktur besar.
9. **Metadata Android:** fail Gradle yang diperiksa menunjukkan versionCode 16 dan versionName 1.8.2 pada asas Build #114; nombor versi perlu diselaraskan hanya apabila build baharu diluluskan.

## Pelan audit dan kemasan seterusnya

### A. Model data dan integriti
- Tetapkan ID ahli global sebagai rujukan kanonik.
- Sahkan semua rujukan penerima, pembayaran dan serahan merentas kumpulan.
- Semak ID pendua, rekod yatim, amaun negatif/tidak sah dan nombor pusingan pendua.
- Pastikan arkib kekal baca sahaja dan sejarah silang kumpulan masih boleh dipaparkan.

### B. Enjin kewangan
- Uji had kutipan gabungan, jumlah agihan dan lebihan/kurangan.
- Uji bayaran separa, menunggu, disahkan dan ditolak.
- Pastikan serahan tidak melebihi kutipan disahkan gabungan.
- Elakkan pengiraan berganda apabila ahli yang sama menjadi penerima daripada beberapa kumpulan.

### C. Jadual dan penerima
- Bezakan kumpulan sumber pusingan daripada kumpulan asal penerima.
- Sediakan paparan penerima global dengan carian, penapis kumpulan dan sejarah penerimaan.
- Pastikan jadual lama tidak hilang apabila jadual baharu dijana; beri amaran dan perlindungan untuk rekod berkaitan.

### D. Backup dan pemulihan
- Uji eksport/import Build lama dan format v4.
- Sahkan rujukan silang selepas restore.
- Sediakan pemeriksaan integriti sebelum data menggantikan data semasa.
- Kekalkan keserasian JSON dan jangan ubah format tanpa migrasi ke belakang.

### E. UI/UX dan kebolehgunaan
- Susun navigasi kepada Dashboard, Kumpulan, Ahli, Pusat Penerima, Kutipan, Serahan, Laporan dan Tetapan.
- Kurangkan arahan bertindih serta jadikan istilah konsisten.
- Pastikan paparan mudah digunakan pada skrin telefon dan mod landskap.
- Semak tema gelap, bahasa, aksesibiliti dan keadaan kosong/ralat.

### F. QA dan release
- Wujudkan ujian logik kewangan, penerima silang kumpulan dan migrasi backup.
- Jalankan pemeriksaan JavaScript, Android build dan ujian manual pada telefon.
- Kekalkan Build #114 sebagai asas; hasil audit perlu melalui cabang/PR dan tidak menggantikan baseline rasmi sehingga diluluskan.

## Status semasa

- Asas Build #114 dan kejayaan workflow asal disahkan; job `build` selesai dengan `success`, termasuk semakan sintaks JavaScript dan binaan debug APK.
- Cabang audit mengandungi perlindungan pemadaman ahli silang kumpulan dan panel audit data baca sahaja.
- Audit data perlu dijalankan pada salinan data sebenar aplikasi untuk mengesahkan keputusan. Kod baharu belum disahkan melalui workflow CI pada cabang audit.
- Ujian manual pada peranti, backup/restore sebenar, dan pengesahan semua aliran kewangan masih diperlukan sebelum status boleh ditandakan lulus stabil.

**Kesimpulan:** audit teknikal awal dan pembaikan terpilih telah dibuat; audit penuh belum boleh diisytiharkan selesai sehingga CI cabang audit dan ujian penerimaan data/peranti lulus.