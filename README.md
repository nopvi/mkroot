# Mikaroot

Aplikasi Android untuk memasang rootfs Linux dari katalog Termux proot-distro
sebagai chroot dengan akses root, lalu memakainya lewat terminal bawaan.

- Package: `com.anothernop.mkroot` · minSdk 26 (Android 8.0+)
- Basis UI: FolkPatch (GPL-3.0). Token tema dan layout FolkPatch dipertahankan;
  mesin lama FolkPatch (`apd`, `folkzygisk`, `sui`, kernelpatch) diganti logika chroot.

## Fitur

- **Katalog distro proot-distro** — Debian, Ubuntu, Alpine, Arch Linux, Manjaro,
  Fedora, Void, Artix, OpenSUSE, Rocky, AlmaLinux, Chimera, Adélie, Deepin,
  Pardus, Trisquel, Oracle, Parrot, dan BlackArch. URL dan SHA-256 mengikuti
  plugin resmi proot-distro, dengan fallback ke arsip GitHub Releases lama bila
  mirror utama gagal.
- **Unduh & pasang** — progress unduhan, verifikasi SHA-256, bisa dibatalkan,
  ekstraksi sebagai root (tar xz/gzip).
- **Terminal** — sesi shell interaktif di dalam chroot
  (`su → mount → chroot → shell`), prompt asli tampil di layar, extra-keys
  (ESC/TAB/CTRL/ALT/panah/ENTER), panel geser untuk pilih chroot dan kelola
  sesi, salin-tempel, cubit untuk mengubah ukuran font.
- **Perbaikan DNS chroot** — probe DNS dari dalam chroot, tulis ulang
  `/etc/resolv.conf`, pemeriksaan sertifikat CA dan tanggal, pembersihan lock apt.
- **Tab Root & Mount** — status root (`su -c id`), status mount per distro,
  lepas mount satu distro atau semua.
- **Pengaturan** — folder instalasi (default `/data/local/mikaroot`), shell,
  bind `/sdcard` & `/data/media`, tema mengikuti sistem/AMOLED/warna dinamis,
  wallpaper aplikasi.
- **Kelola distro** — status terpasang dan ukuran, hapus rootfs, pencarian.

## Syarat

- Android 8.0+ (minSdk 26)
- Root (Magisk / APatch / KernelSU)
- Internet untuk mengunduh rootfs

## Build

```bash
# Perlu Android SDK 35; atur sdk.dir di local.properties bila perlu
./gradlew :app:assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk

./gradlew :app:testDebugUnitTest
```

## Penggunaan

1. Pasang Mikaroot dan beri akses root saat diminta.
2. Tab **Distro** → pilih distro → **Unduh & Pasang**.
3. Tab **Terminal** → buka sesi chroot, jalankan perintah Linux seperti biasa.
4. Tutup sesi untuk melepas mount distronya, atau lepas semua mount dari tab **Root**.

## Catatan

- Chroot berbagi kernel Android host — bukan VM/emulator. `systemd` tidak
  berjalan di dalam chroot.
- Rootfs proot-distro adalah rootfs Linux standar sehingga dapat dijalankan
  dengan `chroot` asli sebagai root.
- Lisensi GPL-3.0, mengikuti FolkPatch dan dependensinya (lihat `LICENSE`).

## Kredit

- [FolkPatch / APatch](https://github.com/LyraVoid/FolkPatch) — basis awal proyek ini.
- [Termux proot-distro](https://github.com/termux/proot-distro) — katalog & tarball rootfs distro.
- [Apache Commons Compress](https://commons.apache.org/proper/commons-compress/) + XZ for Java — ekstraksi tar.xz.
