## December 24 upstream 0.9.1 synchronization

Exact upstream 7dc7bf2572c9eca8f491ebc83cc37f860129a43e (0.9.1, Battery Saver sticky-flag fix) plus
the 280f323 badge refresh are merged with history intact. The fork takes
clearBatterySaverSticky, enableForSleepOnly and reapplyAfterRecovery (replacing the
fork's equivalent reapplySleepState) and keeps its durable ownership checks and
read-back policy writes. The periodic-sync helpers stay removed. Main 0.9.1.1/code
587, unchanged Helper 1.1.7.2/code 1123, fork signing pin retained. No device
verification is claimed.

## December 21 upstream 0.9.0 synchronization

Exact upstream 6b1d3687d983f44485a99ccbc5fafbdd92829d5a (0.9.0: battery history,
Home performance split, R8 release builds, Battery Saver dark-theme fix and the
SleepManagerService split into BatterySaverController, ChargingSeparationController,
SyncthingPreSleepProber and TailscaleVerifier) is merged with history intact.
Battery Saver, Charging Separation and the Syncthing probe were unchanged in the
fork, so their extracted classes are taken as is; the probe and Tailscale
verification keep the fork's per-step SleepTransitionHold wake locks through
lambdas. TailscaleVerifier carries the fork's TailscaleTransactionToken package
targets, the next-disconnect-candidate step and the owner-only CONNECT.
BasicSyncWakeRestorer and every BasicSync/Key Mapper/JamesDSP field in the new
HomeEnvironment/HomeScreen are dropped. The BATTERY_SAVER restore participant is
also pending while the battery_saver_constants ownership is held, so the disable
retry re-runs the policy restore. Behavior history starts before service recovery
(CREATE_ENABLED), as upstream orders it. Main 0.9.0.1/code 586, unchanged Helper
1.1.7.2/code 1123, fork signing pin retained. No device verification is claimed.

## November 28 upstream 0.8.1 synchronization

Exact upstream cc83e5f9fd69681bd18a9b48e4558f114d899921 (0.8.1, RAOfflineProxy
Automation API v3 plus a badge refresh) is merged into fork 51f12c5 with history
intact. Upstream touches only the RAOfflineProxy controller, connector, status
parser and policy, none of which the fork removed or refactored, so they merge
unchanged; Tailscale/TailDNS ownership, the restore registry and the Helper are
untouched. Conflicts were limited to release metadata. Main 0.8.1.1/code 585,
unchanged Helper 1.1.7.2/code 1123, fork signing pin retained. Unit tests run;
no device verification is claimed.

## November 23 design-audit corrections

Revision of TD-2/AC-3/TD-7 (see SPECIFICATION.md). The original Stage 1 owner
matching read `NetworkCapabilities.ownerUid`, which Android only populates for
the VPN owner, so SleepManager always saw no owner and, with both clients
installed, never controlled either. Replaced by verified-disconnect attribution:
`TailscaleTargetPolicy.disconnectCandidates`/`nextDisconnectCandidate`,
`TailscaleConnector.sleep` targets the first candidate, and
`SleepManagerService.tryNextTailscaleDisconnectCandidate` advances to the next
installed client only when the existing 8 x 500 ms verification ends with the
Tailscale VPN still up during a sleep transition. Wake verification now checks
for any Tailscale VPN after CONNECT to the verified owner. The ownerUid code and
the tests that fed impossible owner data were removed. Diagnostics show the
installed app label. Known limit: if the preferred client is not the owner but
the real owner disconnects late (after the first window), ownership could be
attributed to the later candidate; both windows use the unchanged
verification policy. Unit tests cover candidate ordering and display names; no
device verification is claimed. Released as Main 0.8.0.11/code 581 with
Helper 1.1.7.2/code 1123.

## November 21 maintained upstream synchronization

Authoritative maintained-upstream-sync/TD-1 through TD-9 apply. Exact upstream
74d3bf5b91828adcb7fb3fab6de3e88698957ef6 is one commit ahead of fork
9f2365ddd6d12b4227c00207a6d5ba00676487b9 and changes only
download-badge metadata. The conflict-free history merge preserves all runtime,
shared, Helper, update and signing source. Upstream stays 0.8.0/code 570; Main
0.8.0.10/code 580, unchanged Helper 1.1.7.1/code 1122. Application source is
identical to verified 0.8.0.9, so the repository's signed CI build (artifact
contracts, tests, lint and signed Main/Helper assemblies with package/signature
verification) is the source gate for this metadata-only release. No new runtime
behavior or device acceptance is claimed; Stage10/B12 and TD-10 remain open.

# TailDNS integration implementation plan

## November 20 maintained upstream synchronization

Authoritative maintained-upstream-sync/TD-1 through TD-9 apply. Exact upstream
f410a2dd83bc459b79ece272ec71da77a294e047 is one commit ahead of fork
dd53f4b1fa31cc32670422fb7a11ced1ae372a5f and changes only
download-badge metadata. The conflict-free history merge preserves all runtime,
shared, Helper, update and signing source. Upstream stays 0.8.0/code 570; Main
0.8.0.9/code 579, unchanged Helper 1.1.7.1/code 1122. Application source is
identical to verified 0.8.0.8, so the repository's signed CI build (artifact
contracts, tests, lint and signed Main/Helper assemblies with package/signature
verification) is the source gate for this metadata-only release. No new runtime
behavior or device acceptance is claimed; Stage10/B12 and TD-10 remain open.

## November 19 maintained upstream synchronization

Authoritative maintained-upstream-sync/TD-1 through TD-9 apply. Exact upstream
65f3baebb49fb06a679f6f64318ed1616225c85c is one commit ahead of fork
7ad50018bfeca312d6937dc63869f4acf1644967 and changes only
download-badge metadata. The conflict-free history merge preserves all runtime,
shared, Helper, update and signing source. Upstream stays 0.8.0/code 570; Main
0.8.0.8/code 578, unchanged Helper 1.1.7.1/code 1122. Application source is
identical to verified 0.8.0.7, so the repository's signed CI build (artifact
contracts, tests, lint and signed Main/Helper assemblies with package/signature
verification) is the source gate for this metadata-only release. No new runtime
behavior or device acceptance is claimed; Stage10/B12 and TD-10 remain open.

## November 18 maintained upstream synchronization

Authoritative maintained-upstream-sync/TD-1 through TD-9 apply. Exact upstream
1ccfe82ae4650efce47a04a7e503a79fc8e68732 is one commit ahead of fork
a2ddf810897856e8d19f8fdad9973c3a05123495 (33 fork-only commits) and changes only
download-badge metadata. The conflict-free history merge preserves all runtime,
shared, Helper, update and signing source. Upstream stays 0.8.0/code 570; Main
0.8.0.7/code 577, unchanged Helper 1.1.7.1/code 1122. Application source is
identical to verified 0.8.0.6, so the repository's signed CI build (artifact
contracts, tests, lint and signed Main/Helper assemblies with package/signature
verification) is the source gate for this metadata-only release. No new runtime
behavior or device acceptance is claimed; Stage10/B12 and TD-10 remain open.

## November 17 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. Exact
upstreamfb2cc3a4c228bb4bea960c906d1be150cbfa555c merges without conflicts in
`7f72d0f43d063e61c79b84b4310efed989f7917a`, preserving both histories. The fork started31ahead/1behind
and now contains every upstream commit. The incoming commit changes only download-
badge metadata. No application/shared/Helper/updater/workflow/signing behavior
changes. Actual upstream remains0.8.0/code570; Main0.8.0.6/code576 and unchanged
Helper1.1.7.1/code1122 retain active-client selection, exact disconnect/restore
tokens, official Tailscale support, settings/data compatibility, paired signature
permissions, common permanent certificate and Darkaxt-only update origin.

Focused integration/updater/UI-state tests, Python release contracts, release
lint-vital and clean signed assemblies pass under readinessce38ce2d1593d1f5f6bf819915194f11,
attempt1/workflow1cb64f2845694479d7434266b5e6e702. Actual required
Gradle resource profile, native whole-tree exit and single-use daemon retirement
verify. Local APK package/version/code, pinned common signer/v2, paired permissions
and compiled integration/update markers verify. Scoped PATH selects the full
installed Python runtime for the registered gate adapter; global PATH and the
signing identity remain unchanged.

GitHub44039897676 passes signing, Helper compatibility, instrumentation, emulator
sleep/wake E2E, responsive UI and normal paired publication. Independent public
retrieval verifies all four assets, exact source/tag/normal/latest state, both APK
identities/versions/codes/common signer/v2/permissions, hashes and manifest URLs.
Prerequisite TailDNS Windows+59/Android+57 and TailD Windows+61 remain independently
verified and unchanged. No maintenance blocker or tracked deferral remains.

No physical device is installed or controlled. Original TD-10 and TailD Stage10/
B12/real rollout/rollback acceptance remain open. Previous verified releases and
canonical dirty work survive; spent private input/build/public scratch is cleaned
transactionally after its last consumer. Compact receipts:
`D:/Projects/TailD-support/maintenance/20261117`. This evidence-only closure changes
no payload and requires no additional release.

## November 16 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. Exact
upstream7d11974a1852a833d1c54a6cac9bbca65e63c518 merges without conflicts in
`2985185bf6acbf7857a8e88a55c45066628f0a8c`, preserving both histories. The fork started29ahead/1behind
and now contains every upstream commit. The incoming commit changes only download-
badge metadata. No application/shared/Helper/updater/workflow/signing behavior
changes. Actual upstream remains0.8.0/code570; Main0.8.0.5/code575 and unchanged
Helper1.1.7.1/code1122 retain active-client selection, exact disconnect/restore
tokens, official Tailscale support, settings/data compatibility, paired signature
permissions, common permanent certificate and Darkaxt-only update origin.

Focused integration/updater/UI-state tests, Python release contracts, release
lint-vital and clean signed assemblies pass under readinessb1fc3d3c3a87ec0c87070151f7d1fefc,
attempt2/workflow14b7f2a75a149d7363c358b14971521a. Actual required
Gradle resource profile, native whole-tree exit and single-use daemon retirement
verify. Local APK package/version/code, pinned common signer/v2, paired permissions
and compiled integration/update markers verify. The original attempt failed before
Gradle launch because PATH selected an isolated embedded Python lacking the gate
adapter; the supported same-ticket correction selects full Python3.14.7 in the
scoped execution environment. Global PATH, source/tasks and signing identity stay
unchanged; original failure evidence is retained.

GitHub43841874217 passes signing, Helper compatibility, instrumentation, emulator
sleep/wake E2E, responsive UI and normal paired publication. Independent public
retrieval verifies all four assets, exact source/tag/normal/latest state, both APK
identities/versions/codes/common signer/v2/permissions, hashes and manifest URLs.
Prerequisite TailDNS Windows+58/Android+56 and TailD Windows+60 remain independently
verified and unchanged. No maintenance blocker or tracked deferral remains.

No physical device is installed or controlled. Original TD-10 and TailD Stage10/
B12/real rollout/rollback acceptance remain open. Previous verified releases and
canonical dirty work survive; spent private input/build/public scratch is cleaned
transactionally after its last consumer. Compact receipts:
`D:/Projects/TailD-support/maintenance/20261116`. This evidence-only closure changes
no payload and requires no additional release.

## November 14 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. Both exact
upstream badge commits through77cf237ffd4fc03a67f5e897247983ed339e51e6 merge without
conflicts in `505118b2680b4b189e9195de8bb47c4c33dce316`, preserving both histories. Fork started27ahead/
2behind and now has zero upstream commits missing. No runtime/shared/Helper/update/
workflow/signing source changes. Actual upstream remains0.8.0/code570; Main0.8.0.4/
code574 and unchanged Helper1.1.7.1/code1122 preserve active-client/exact restore
tokens, settings/data compatibility, paired permissions/common signer and fork origin.

Focused integration/updater/UI-state tests, Python release contracts, lint-vital
and clean signed assemblies pass under readinesse6a9a91f77c25b9529f051d0f1a540c1,
attempt1/workflow8c438a0dfa1334164bbf7d8e6ffb4fd8. Actual required Gradle profile,
whole-tree and single-use daemon exit verify. Local APK identities, versions/codes,
v2/common pinned signer, protected pairing and compiled integration markers verify.
GitHub43656369094 passes isolated signing, Helper compatibility, instrumentation,
emulator sleep/wake E2E, responsive UI and normal paired publication. Independent
public retrieval verifies all four assets, exact source/tag/normal/latest state,
both APK package/version/code/signature/permissions, hashes and update-manifest URLs.

This follows independently verified TailDNS Windows+58/Android+56 and TailD Windows+60.
Previous releases remain. No device was installed or controlled; original TD-10
and TailD Stage10/B12/real rollout acceptance remain open. Spent build/private input
and public verification scratch are transactionally cleaned after their consumers
exit. Compact receipts: `D:/Projects/TailD-support/maintenance/20261114`.
No maintenance source/release blocker or deferral remains. This evidence-only
closure changes no payload and requires no additional release.

## November 13 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. Exact
upstream650e04b8bc52ed003982bf579ac7b7c40b69e0fe (download-badge metadata only) merges
without conflicts in `e557bdb59e8bada826433e51a00ed4d39a4b1e3b`, preserving both histories.
No runtime/shared/Helper/update/signing source changes. Actual upstream remains
0.8.0/code570; Main0.8.0.3/code573, unchanged Helper1.1.7.1/code1122 preserve
package-aware VPN selection, exact restore tokens, settings/data compatibility,
signature permissions, permanent common certificate and fork-only update origin.

Focused integration/updater/UI-state tests, Python release contracts, lint-vital
and clean signed assemblies pass under readinessbd9509c112e3f34cfa3d6f890cd58557,
attempt1/workflowb688cad20c997b126048ff172984ab63. Actual Gradle profile, whole-tree
exit and single-use daemon retirement verify. Local APK identities, codes,
v2/common signer, protected pairing and compiled integration markers verify.
GitHub43403224355 passes signing, Helper compatibility, instrumentation, emulator
sleep/wake E2E, responsive UI and normal publication. Four independent public
assets verify both APKs, exact source/tag, versions/codes, common pinned signer,
checksums, paired permissions and manifest URLs. Upstream has zero behind.
The first Helper matrix attempt missed framework SCREEN_ON delivery during
emulator boot contention; same-head failed jobs pass on attempt2 with unchanged
source, checks and time limits. Original failure evidence remains in the receipts.

This follows verified TailDNS Windows+57/Android+55 and TailD Windows+59.
Previous releases remain; no device installation/control or TD-10/B12 acceptance
is inferred from CI. Spent task output and scoped private signing input are cleaned
transactionally after their consumers finish. Compact verification receipts:
`D:/Projects/TailD-support/maintenance/20261113`. No source/release blocker remains.
Evidence-only closure changes no payload and requires no additional release.

## November 12 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. All3exact
upstream badge/README commits through1be00c5680d729d17b51908e427f75466712c17a merge
without conflicts inf9b8be4065a3ad67655ee142533161bb524d47dc. No runtime/shared/Helper/update/signing
source changes. Upstream remains0.8.0/code570; fork Main0.8.0.2/code572 and unchanged
Helper1.1.7.1/code1122 preserve package-aware VPN/exact restore tokens, settings,
signature permissions/common signer, stable identities and fork-only update origin.

Focused integration/updater/UI-state tests, Python artifact contracts, release
lint-vital and clean signed assemblies pass via native readiness3c09b9d2b43bd22a437dd7089292fa9b,
attempt1/workflow3dc7a9d9ee6e431b1e8fdd725ca75022. Actual required profile, whole-tree
exit and single-use daemon retirement verify; local APKs verify identities, codes,
v2/common signer/paired permissions and preserved compiled integration markers.
GitHub43183000541 passes signing, Helper compatibility, instrumentation, emulator
screen-off/on E2E, responsive UI and normal publication. Four independently retrieved
assets verify package IDs, names/codes, common signer/v2/permissions, hashes,
manifest URLs and exact source/tag. Upstream history has zero behind.

This follows independently verified TailDNS Windows+56/Android+54 and TailD Windows+58.
Previous releases remain; no device installation/control or TD-10/B12 acceptance
is inferred from CI. Scoped private signing input and spent task output are cleaned
transactionally after consumers exit. Compact receipts: `D:/Projects/TailD-support/maintenance/20261112`.
No source/release blocker remains for this maintenance. Evidence-only changes need
no additional APK payload release.

## November 11 maintained upstream synchronization

source-integration is COMPLETE; final-delivery is COMPLETE for this maintenance.
Authoritative maintained-upstream-sync/TD-1 through TD-9 are reconciled. Exact
upstream76d1f0ca689a259bdbf87ca40fe526ae1cc0190b (two commits, actual0.8.0/code570)
is merged with history intact in `76b4c17e6c5abbb6c4715a58c6c1e6fa096b1307`. Optional/off-by-default
Key Mapper4.7+ mapping-state/owned restoration and worker-based Home refresh retain
existing cadence/lifecycle. Four document/version conflicts preserve fork history,
Tailscale/TailDNS active-client/exact restore tokens, Helper/shared source, paired
signature permissions, permanent signing pin, package IDs, settings and fork origin.

Clean signed pair, focused integration/updater/UI-state policies, Python artifact
contracts and lint-vital pass through native readinessb0967b37fe02e9e5b990c181e5e0628c
attempt1/workflow543a7b5ebc24bc934665e4b61cc2f9b7. Actual resource profile, whole-tree
exit and single-use daemon retirement verify. Local APKs verify both identities,
versions/codes, v2 signatures, common pinned certificate and old/new runtime markers.
GitHub42987228718 passes signing, Helper compatibility, instrumentation, emulator
screen-off/on E2E, responsive UI and normal publication. Independent public checks
verify four assets, Main0.8.0.1/code571 and unchanged Helper1.1.7.1/code1122, common
signer/protected permissions, all hashes and exact manifest URLs/source/tag. Upstream
history has zero behind. Prior releases remain intact. No TD-10/device validation
is inferred from CI and no device was controlled or installed.

This follows verified TailDNS Windows+55/Android+53 and TailD Windows+57. Spent task
artifacts and scoped private input are transactionally cleaned; compact receipts
remain at `D:/Projects/TailD-support/maintenance/20261111`. No source/release blocker remains for this maintenance.
This evidence-only update changes no APK payload and requires no new release.

## November 10 scheduled maintenance

Authoritative scope: SPECIFICATION.md maintained-upstream-sync TD-1 through TD-9.
The source-integration stage is COMPLETE; integrated acceptance is verified.
This follows independently verified TailDNS Windows +54, Android +52 and TailD
Windows +56. Stage10/B12 in TailD and original TD-10 device acceptance remain open;
this scheduled maintenance does not install or control a device.

Exact upstream90419395a08f591c965e4b8c49a11b36c14835dc is merged with history intact.
Three incoming commits add the upstream GPL-3.0 license and update README/badges.
The upstream badge writer remains scoped to Baggio94/SleepManager. All application,
Helper/shared runtime, package IDs, active-VPN ownership, disconnect/restore tokens,
fork-only updater and permanent common signing pin remain unchanged. Main becomes
0.7.3.3/code570 from actual upstream0.7.3/code567; Helper remains1.1.7.1/code1122.

Source-integration acceptance passes: focused integration/updater contracts,
Python artifact/paired-permission checks, clean release lint-vital and signed
Main/Helper assemblies. Native readinessc860b42cc37b8b049e5c8f017a1810db attempt1 /
workflow28c91193dbb2ed3ff48e8cbcffa68a3d verifies whole-process exit. The actual
Gradle child verifies two workers, no parallel projects,3GiB heaps, one fail-fast
test fork and single-use daemon retirement. Kotlin uses its supported in-process
project property. Both APKs independently match expected packages, versions/codes,
permanent common signer, protected permissions and fork/client/restore markers.
All executable app/Helper/shared source remains unchanged.

Final-delivery acceptance is COMPLETE. GitHub42783487376 passes required isolated
signing/emulator/publication gates from `659179cc34505b0afc21f16df03c82d251ffcdce`. Independent public
retrieval verifies four normal/latest assets, exact source/tag, Main0.7.3.3/code570
and unchanged Helper1.1.7.1/code1122, both package IDs, common pinned certificate,
v2 signatures/protected permissions and manifest URLs/hashes. Exact upstream
history is present with zero behind. No device/TD-10 acceptance is claimed; no
remaining source or release blocker. The private task checkpoint separately
records a protected local readiness-input cleanup residual for manual resolution.
This evidence-only follow-up changes no APK payload and requires no new release.
Compact evidence: D:/Projects/TailD-support/maintenance/20261110.

## November 9 scheduled maintenance

Authoritative scope: SPECIFICATION.md maintained-upstream-sync contract TD-1
through TD-9; no new TD-10 device acceptance. This maintenance follows verified
TailDNS Windows +53, Android +51 and TailD Windows +53, within the existing family
maintenance execution. No additional product stage or device workflow is opened.

Source preparation is complete and ready for integrated validation: exact
upstream ae74e8b447401e905fa28b191eb9347fab02de54 is merged without rewriting
history. All four incoming commits affect only README/badge documentation and
its upstream-owned writer. Its job is explicitly scoped to Baggio94/SleepManager
so the fork does not acquire another scheduled write. Main becomes0.7.3.2/code569
from actual upstream0.7.3/code567. Unchanged Helper retains1.1.7.1/code1122.
Package IDs, all application/Helper/shared code, signing pin, disconnect/restore
tokens and fork-only updater source are unchanged from verified0.7.3.1.

Integrated local verification passes: focused integration/updater and Python
artifact/paired-permission tests; clean release lint-vital and both signed APK
assemblies through gate ticket58bc7a957d184fa69e7a9d8143eb5742. Effective profile
is two workers, no parallel projects,3GiB heap, one fail-fast test fork; Kotlin
2.3.21 runs in process. Wrapper/build and daemon exit are verified. Both APKs
independently match expected package/version/code, v2 signature, permanent common
certificate and protected Helper permission; compiled client/updater/token markers
are present. All app/Helper/shared executable source remains unchanged.

The bounded November9 maintenance is COMPLETE. GitHub42586298740 passes
isolated signing, full required emulator regressions and normal paired0.7.3.2
publication from `5cd209697eaf7590f2529f18234ac626cd7f0396`. Independent public retrieval verifies all
four assets, exact source/tag/normal/latest state, Main0.7.3.2/code569 and unchanged
Helper1.1.7.1/code1122, both package IDs, common permanent pinned certificate and
v2 signatures, protected Helper permissions, compiled fork/client/token markers,
and manifest URLs/hashes. Exact upstream history is incorporated with zero behind.
No remaining maintenance blocker or tracked deferral; no device installation or
control and no new TD-10 device acceptance claim. This evidence-only follow-up
changes no APK payload and requires no additional release.
Compact evidence: D:/Projects/TailD-support/maintenance/20261109/upstream.

Authorization: `already_authorized` by the request to fork SleepManager and add
support for TailDNS.

The specification in [SPECIFICATION.md](SPECIFICATION.md) is authoritative.

## October 20 upstream promotion

Authorization: `already_authorized` by monitor-taildns-upstream-updates.
Maintained synchronization and TD-1 through TD-9 remain authoritative. No TD-10
or physical-device control/acceptance is in this maintenance scope.

- Stage 1 — Merge and verify exact upstream: **COMPLETE**. Incorporate all 44
  missing commits through 851a1bdd0f99c99fc4881447be2d041381774529 (0.7.3),
  preserving package-aware VPN transactions, settings, updater origin and pinned
  paired signer. Main becomes 0.7.3.1/code 568; unchanged Helper stays
  1.1.7.1/code 1122. Pass fork/protocol tests, clean unit tests, both release
  lint-vital gates, clean paired permanent-key release assemblies and diff review.
- Stage 2 — Publish and independently verify: **COMPLETE**. Commit/push only
  after Stage 1 passes; normal paired release must pass the established repository
  signing/emulator gates. Independently verify published source/tag/state, package
  IDs, versions/codes, common pinned signer, update URLs and every asset hash.

Merge conflicts are limited to main version metadata and release notes. Keep the
fork's existing reviewed build/publication workflows: upstream now requires its
maintainer's GitHub-verified annotated tag, while this fork's established channel
publishes exact immutable signed artifacts after its main-release emulator gates.
No existing fork check is removed: permanent APK certificate, exact source/tag,
artifact ID/hashes, paired Helper compatibility and emulator gates stay required.
Upstream workflow history is incorporated without adopting its distinct release
identity/convention or inventing a new signing credential.

Stage 1 acceptance is verified: fork artifact/protocol contracts, clean unit tests,
both release lint-vital and debug lint checks, clean paired permanently signed
release APKs and instrumentation compilation pass. Gate ticket 1527 acquired
Local\Darka.AndroidGradleBuildGate; observed workers 2/parallel false/Gradle heap
3 GB, test fork 1 with 512 MB heap; Kotlin daemon requested 3 GB. No memory failure
or native tasks. Preflight was clear; native single-use completion and post-build
daemon exit are verified. Local SDK inspection confirms both package/version/code
identities, the common pinned signer and compiled TailDNS/fork-update/Status API
markers. VPN transaction, Helper/protocol and updater source remain byte-identical
to the previously verified fork. No scope-serving refactoring need was found.
Stage 1 and Stage 2 blockers: none. Tracked deferrals: none.
Normal public v0.7.3.1 at merge 07564f628b9a3db0fe3b6d3744f9e9340ff838ef
passed all six jobs in 39376281602: signed clean build, previous-Helper
compatibility, instrumentation, real emulator sleep/wake, responsive UI and
source-bound immutable-artifact publication. Independent public downloads
verified both package IDs, Main 0.7.3.1/568 and Helper 1.1.7.1/1122, their common
pinned signer, exact source/tag, normal release state, every public asset hash,
matching update URLs and compiled TailDNS/fork-update/Status API markers.
Main SHA256: 0592cbf50fb80a1e0a7de79e1be980edac046b08caffc0e9dfbad4dfd2634432.
Helper SHA256: 5434437b59c50ca723c9bdd59fa76559319455f4677608cff0a32d49badf342f.
No local/physical device was controlled or installed; CI emulator results are
not new TD-10 acceptance. Prior releases and permanent signing material survive. The original dirty checkout
and its untracked wrapper are preserved; use only this isolated task-owned clone.
Evidence: D:/Tools/taildns-upstream-verification-20261020/.

## October 6 upstream promotion

Authorization: `already_authorized` by `monitor-taildns-upstream-updates`.
Authoritative requirements: maintained synchronization and TD-1 through TD-9
in SPECIFICATION.md; no device deployment or new TD-10 claim.

- Stage 1 — Merge and verify exact upstream: **COMPLETE**. Merge upstream
  `1118b30e3731b4b1f894fc7b0fe5116a0e744a08` (0.7.1), retain fork contracts,
  derive monotonic versions, and pass focused tests, both release lint-vital
  checks, clean paired signed assemblies and source/diff contract checks.
- Stage 2 — Publish and independently verify: **COMPLETE**. Commit/push
  verified source, pass repository release regression gates, publish normal
  paired release, and verify public APK identities, versions, signer, hashes,
  update URLs and exact source. All TD-8/TD-9 release criteria belong here.

Stage 1 evidence: clean unit tests, both lint-vital checks, signed release
assemblies and instrumentation compilation passed under Gradle gate ticket 190
(gate acquired; workers 2; parallel false; observed Gradle heap 3 GB; test fork 1
with 512 MB heap; requested Kotlin heap 3 GB). No native tasks or memory failure.
SDK 36 independently verifies Main 0.7.1.1/code 553 and unchanged Helper
1.1.2.1/code 1116, both signed by the pinned certificate. Artifact/protocol
tests and diff checks pass. Source review preserves TD-1 through TD-9, existing
settings keys and the paired Helper implementation; service conflict resolution
retains package-bound token parsing alongside upstream RAOfflineProxy control.
The existing opposite-half-day schedule fixture is preserved. No device claim.

Stage 2 evidence: merge commit `7cf9f8e9279d01de81082924395b38ba5149e58c`
contains exact upstream ancestry. GitHub run `37424918383` passed signed build,
Helper compatibility, instrumentation, responsive UI and real emulator sleep/wake
E2E, then published normal public `v0.7.1.1`. Independent public downloads passed
stable build-manifest/source/update-URL/hash verification and SDK package,
version/code and common pinned signer checks. Main SHA-256:
`b9f63b83c83989583399569c1ec3fc07e9fd11fa451542a1eb154181c68445ac`;
Helper: `410db70510b6b93b72951efeaa942b24ce39151c703354a45b3acdc6a9be1bef`.
The tag resolves to the exact merge. No device was controlled or installed.

Remaining: none. Blockers: none identified.
Tracked deferrals: none. Historical verification below is not current evidence.

## October 3 upstream promotion record

Status: **COMPLETE**

Scope: merge upstream `12db8ed` (0.7.0), preserving TD-1 through TD-9.
Main/Helper versions: 0.7.0.1 (551) / 1.1.2.1 (1116).

Acceptance criteria:

- Complete upstream ancestry incorporated; package-aware ownership, exact restore
  tokens and legacy-token support preserved.
- Fork-only updater, settings keys, package IDs and permanent signer preserved.
- Focused unit tests, release lint-vital and clean paired signed assemblies pass
  before committing/pushing maintained main.
- Normal paired GitHub release passes required emulator regression gates and
  independent package/version/signer/hash/source/update-URL verification.

Evidence so far: artifact/protocol checks pass, including paired four-component
fork versions; clean unit tests, both release lint-vital checks and signed Main/
Helper assemblies pass. APK package IDs, versions and common pinned signer were
independently checked. Adapted instrumentation compilation and workflow syntax
checks pass. The false-wake regression now verifies retention of a TailDNS-bound
restore token. Updater preferences retain their existing file/key identities.
GitHub run 37125598826 passed signed build, instrumentation/lifecycle and the
previous-fork Helper compatibility matrix. Its combined-condition E2E fixture
expired at the next minute during activity relaunch; the production schedule
correctly rejected the expired window. Only that test fixture was widened to
opposite half-day windows; checks across every minute/midnight preserve intended
inside/outside semantics. Publication was skipped, not bypassed. Fresh release
run 37126519756 passed signed build, instrumentation/lifecycle, previous-fork
Helper compatibility, and real screen-off/screen-on E2E (including both combined
condition outcomes). Release `v0.7.0.1` publishes both APKs, `update.json` and an
exact-source/hash build manifest from commit
`21624055cddf771a784565befb857b407fd09291`. Independent downloads verified Main
0.7.0.1/code 551, Helper 1.1.2.1/code 1116, expected package IDs, common pinned
certificate `87c2f2f5d5dac021d3ee26bb6b361f722410122e2dedc465a37e5b9e0276ecec`,
all artifact hashes, fork-only URLs, tag target and normal public release state.

The emulator E2E suite intentionally skips the physical 60-second custom alarm
and absent optional third-party integrations; no new physical-device verification
is claimed or required by this no-device upstream-promotion task.
Historical device acceptance below is not new device verification.

Blockers: none identified. Tracked deferrals: none.

## Stage 1 — Package-aware control transaction

Status: **COMPLETE**

Objective: make the existing Tailscale connector select, control, and remember
the exact supported VPN package.

Requirements: TD-1, TD-2, TD-3, TD-4, TD-6.

Changes:

- Add supported-client target resolution, including active VPN owner matching.
- Encode the selected package into disconnect-verification and restore tokens.
- Carry those tokens unchanged through the existing service transaction.
- Retain legacy-token compatibility for official Tailscale.

Verification:

- Focused tests cover target selection and token parsing.
- Existing connector/service tests pass.

## Stage 2 — Visibility, diagnostics, and documentation

Status: **COMPLETE**

Objective: expose truthful TailDNS support everywhere the integration is shown.

Requirements: TD-5, TD-7.

Changes:

- Add TailDNS to Android package visibility.
- Make version/Open/diagnostics use the selected target.
- Update UI copy and public documentation.

Verification:

- Focused UI/source assertions and Android compilation pass.

## Stage 3 — Integrated verification and commit

Status: **COMPLETE**

Objective: reconcile the fork against every acceptance criterion and commit the
verified implementation.

Requirements: TD-1 through TD-7.

Verification:

- Run focused tests and the release assembly from a clean source state.
- Confirm manifest visibility and compiled broadcast targets.
- Reconcile AC-1 through AC-7 with blockers and deferrals both equal to zero.

## Reconciliation ledger

| Requirement | Stage | State | Evidence / remaining work |
| --- | --- | --- | --- |
| TD-1 | 1 | satisfied | Official and TailDNS packages are modeled as supported targets; focused tests pass. |
| TD-2 | 1 | satisfied | Active owner is preferred, sole-installed fallback is bounded, and ambiguous ownership is rejected. |
| TD-3 | 1 | satisfied | Package-bearing disconnect and restore tokens round-trip the exact client. |
| TD-4 | 1 | satisfied | The existing verify-before-restore service transaction remains in force. |
| TD-5 | 2 | satisfied | TailDNS is package-visible; shared selection drives version, diagnostics, and Open. |
| TD-6 | 1 | satisfied | Legacy official-client tokens are accepted by focused tests. |
| TD-7 | 2 | satisfied | UI, diagnostics, README, and changelog describe Tailscale / TailDNS support. |
| TD-8 | 4 | satisfied | Main and Helper share the pinned permanent fork certificate; the four signing inputs are configured as GitHub secrets. |
| TD-9 | 4 | satisfied | The updater accepts only `Darkaxt/SleepManager`; release `v0.6.0.1` publishes both signed APKs and a hash-matching `update.json`. |
| TD-10 | 4 | satisfied | Thor retained its preferences across the signer transition; admin, foreground service, Helper permission, and TailDNS controls were verified live. |

Blockers: none.

Tracked deferrals: none.

## Stage 3 reconciliation

| Acceptance criterion | State | Evidence |
| --- | --- | --- |
| AC-1 | satisfied | Official package remains supported, legacy tokens resolve to it, and package/action tests pass. |
| AC-2 | satisfied | TailDNS package, action, and exact-target token tests pass through the shared production policy used by the connector. |
| AC-3 | satisfied | Active-owner selection tests cover both installed clients and reject ambiguous ownership. |
| AC-4 | satisfied | Selection returns no target without a Tailscale-addressed VPN; the connector therefore records no transaction. |
| AC-5 | satisfied | Focused token tests accept legacy tokens and reject malformed/unknown targets. |
| AC-6 | satisfied | TailDNS appears in the compiled manifest; selected-package logic drives availability, version, diagnostics, and Open. |
| AC-7 | satisfied | Fresh clean unit tests, release compilation, release lint-vital analysis, APK assembly, and `git diff --check` pass. |

Stage 3 blockers: zero.

Stage 3 tracked deferrals: zero.

## Stage 4 — Signed fork release and Thor replacement

Status: **COMPLETE**

Objective: turn the verified source change into a recoverable, updateable Thor
deployment while retaining all SleepManager state.

Requirements: TD-8, TD-9, TD-10.

Changes and deployment transaction:

- Establish and pin one permanent fork signing identity for both APKs.
- Point the built-in updater and public links at `Darkaxt/SleepManager`.
- Publish a fork-subversion release containing both APKs and `update.json`.
- Capture the currently installed upstream APKs, data, versions, certificate,
  preferences, admin state, and service state.
- Remove active admin, uninstall both packages with retained data, install the
  fork-signed pair, and restore admin/service state.
- Roll back with the captured official APKs and data if any required check fails.

Verification:

- Tests and clean signed release build pass.
- Published artifacts independently match package IDs, versions, checksums, and
  the pinned common signer.
- Thor preserves preferences and passes package, signer, admin, service,
  Helper-permission, and TailDNS control-state checks.

## Stage 4 reconciliation

| Acceptance criterion | State | Evidence |
| --- | --- | --- |
| AC-8 | satisfied | Clean signed builds and the GitHub release both identify `com.med.sleepmanager` 0.6.0.1 and `com.med.sleepmanager.helper` 1.1.0.1 with certificate SHA-256 `87c2f2f5d5dac021d3ee26bb6b361f722410122e2dedc465a37e5b9e0276ecec`. |
| AC-9 | satisfied | The live `update.json` points only to `Darkaxt/SleepManager`, its hashes match the published assets, and focused tests reject upstream and lookalike origins. |
| AC-10 | satisfied | Thor preserved all selected pre-deployment preferences, enabled TailDNS management, reactivated the device admin and foreground service, exchanged a protected Helper broadcast, and kept TailDNS alive through disconnect/connect controls. |

Stage 4 blockers: zero. The initially installed TailDNS 1.103.312+7 cold-start crash was resolved by the same-signer in-place update to the already-published 1.103.312+18 build before repeating the control verification.

Stage 4 tracked deferrals: zero.
