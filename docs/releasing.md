# Release procedure

1. Choose the next patch version and increment the Android versionCode in `app/src/main/AndroidManifest.xml`. Keep the package name and signing key stable. Update [CHANGELOG.md](../CHANGELOG.md).
2. Review the diff, run `./check.sh` and `./build.sh` in a clean checkout, then test on representative devices. Check first launch and upgrades separately.
3. For an official APK use a trusted checkout on the maintainer's machine. Set `FOX_SIGNING_DIR` to an external private directory holding the existing `remote.p12` and a password file named `pass`. Keep an encrypted backup outside the repository. Never provide these files to a pull request or run unreviewed changes with access to release keys.
4. Run `./build.sh --release`. Check the signer fingerprint against the previous release, then run `sha256sum FoxRemote.apk > FoxRemote.apk.sha256`. A development build cannot replace a release signed with a different key.
5. Tag the reviewed commit using the visible version with a v prefix. Create a GitHub Release from that tag. Attach the APK and checksum, summarize model-specific limitations and list the hardware tested. Do not commit the binaries.

The CI workflow builds with an isolated development key. It never signs or publishes official releases.
