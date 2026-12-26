# Releasing the SleepManager fork

A procedure, not a log: status belongs in issues and history in the release notes.

## Rules

- The version is the upstream version plus the next fork number (`0.9.1.1`). Never raise the upstream
  part. Version codes only go up. Raise the Helper only when the Helper changes.
- Keep the signing identity in [SIGNING.md](SIGNING.md), both package IDs, the fork's update origin,
  the signature-protected Helper contract, and the Tailscale / TailDNS behaviour in
  [SPECIFICATION.md](SPECIFICATION.md).
- BasicSync, Key Mapper, JamesDSP and BasicSync's periodic sync were removed from the fork on purpose.
  Keep them out when merging upstream. Syncthing-Fork stays.
- Do not release a change that only touches the download badge or documentation.
- Changed behaviour is audited before release. Never force-push. CI is not device validation.

## Merge upstream

1. Compare the full upstream range, not only its newest commit: a badge commit often sits on top of a
   real release.
2. Merge with history in an isolated clone. Create the branch before merging and check that the result
   has two parents (`git log -1 --format=%P`).
3. Run the unit tests, debug lint, both debug builds and the `androidTest` compile. Release tasks,
   `lintVitalRelease` included, need the signing key that only GitHub has. The repository has no Gradle
   wrapper; use the Gradle version pinned in the workflows.
4. The local build does not run instrumentation tests. Search `androidTest` for any interface text or
   count that you changed.

## Release

1. Update `gradle.properties` (version and code), `RELEASE_NOTES.md` (it becomes the release body) and
   `CHANGELOG.md`.
2. Get the audit, then fast-forward main to a commit whose message starts with `Release `. That runs
   the signed build, the regression jobs (responsive UI, instrumentation, end to end, Helper
   compatibility) and publishing, which creates the tag. It takes about 15 minutes.
3. Verify the downloads: a normal release that is the latest, the tag at the release commit, exactly
   the two APKs, `update.json` and `build-manifest.json`, matching digests, package IDs, versions, the
   pinned signer, and the URLs and hashes in `update.json`.

A documentation-only commit can carry `[skip ci]` so that it starts no build.

## Traps

- Never declare the same permission in both APKs. The first one installed owns it, and uninstalling
  that one takes the permission away from the other.
- `helper-compatibility` can fail because the emulator is still booting. Read logcat in the
  `helper-compatibility-report` artifact: `radioBackend=NONE` during boot is that flake, while a
  request without a reply is a real failure. Rerunning the failed jobs also runs publishing.
