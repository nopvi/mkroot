# Mikaroot

Android chroot installer for Termux proot-distro rootfs images.
Package: `com.anothernop.mkroot` · minSdk 26 (Android 8.0+)

## Diagram

```
[Distros]  download -> SHA-256 verify -> extract (root) -> /data/local/mikaroot/<id>
[Terminal] su -> mount -> chroot -> shell
[Root]     su -c id -> root / mount status
[Settings] install folder / shell / bind /sdcard + /data/media / theme / wallpaper
[Tools]    Fix DNS -> probe in chroot -> /etc/resolv.conf

session:   open -> su -> mount -> chroot -> shell -> close (last session unmounts)
```

## Distros

Debian · Ubuntu · Alpine · Arch Linux · Manjaro · Fedora · Void · Artix ·
OpenSUSE · Rocky · AlmaLinux · Chimera · Adélie · Deepin · Pardus · Trisquel ·
Oracle · Parrot · BlackArch

URL + SHA-256: termux/proot-distro plugin. Fallback: old GitHub Releases archives.

## Requirements

- Android 8.0+ (minSdk 26)
- Root — Magisk / APatch / KernelSU
- Internet — rootfs download

## Build

```bash
# Android SDK 35. Set sdk.dir in local.properties if needed.
./gradlew :app:assembleDebug
# app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest
```

## Use

1. Install Mikaroot. Grant root.
2. Distros -> pick -> Download & Install.
3. Terminal -> open session -> run Linux commands.
4. Close session, or Root -> Unmount all.

## Notes

- Chroot shares the host kernel. Not a VM. `systemd` does not run in chroot.
- proot-distro rootfs = standard Linux rootfs, runnable under real `chroot` as root.
- GPL-3.0 (`LICENSE`). UI/theme based on FolkPatch.

## Credits

- [FolkPatch / APatch](https://github.com/LyraVoid/FolkPatch)
- [Termux proot-distro](https://github.com/termux/proot-distro)
- [Apache Commons Compress](https://commons.apache.org/proper/commons-compress/) + XZ for Java
