# Compiled Mouse Lite downloads

GitHub Actions populates this folder after both applications compile successfully:

- `MouseLite.exe` - unsigned Windows x64 executable.
- `MouseLite.apk` - installable debug-signed Android package.
- `MouseLite.zip` - both binaries, inside a `release/` directory.
- `SHA256SUMS.txt` - SHA-256 checksums for the three downloads.
- `BUILD-INFO.txt` - source commit and build provenance.

The same files are available on the repository's GitHub Releases page. ADB users must separately download Google's official Windows SDK Platform-Tools and extract the `platform-tools` folder beside the EXE. Bluetooth does not need ADB.

No compiled files are included in the source distribution. If main is protected, GitHub Releases may still succeed even if the final repository-folder push is denied.
