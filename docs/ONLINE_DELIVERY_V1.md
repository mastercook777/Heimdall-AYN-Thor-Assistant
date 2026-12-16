# Online delivery V1

Heimdall uses two HTTPS copies of `distribution/v1/`. The domestic copy is in
`heimdall-assistant/heimdall-community-profiles` on CNB. The public GitHub
source repository provides the fallback copy. The app reads the same versioned
documents from either mirror.

## Language packs

The bundled English, Simplified Chinese and Taiwan Traditional Chinese resources
provide offline defaults. The zh-TW base came from yangyws's PR #13 at
`8c15bd170205d744db66e6f91bf2d5aca922a366`. The cumulative source adds missing
plural resources, theme strings and current controller-composer wording.

For a contribution, update Android XML for the target locale and review the changed
keys against the English source. Generate immutable plain-text language snapshots
from the exact source tree for the APK versions in the compatibility range.

```sh
python scripts/build_online_delivery.py language --tag zh-TW --label '繁體中文' \
  --revision 1 --min-code 10 --max-code 10 \
  --translations assistant/src/main/res/values-zh-rTW --out staging/distribution/v1
```

The sample version range is illustrative. Read the actual version code from the
intended APK's `version.properties`. Use a fresh revision for every byte change.
Each manifest entry gives the tag, native label, revision, compatible app codes,
byte size and SHA-256. Upload the immutable `languages/<tag>/<revision>.json`
files first. Read them back anonymously on both sources, then update
`languages/catalog.json`. Two versions of the same locale can coexist when their
app-code ranges do not overlap.

The translator's editable source remains Android XML. The generator checks
missing and extra keys, duplicate names, plural forms and format parameters.
Markup and Android framework names remain in APK resources. Runtime rendering
uses the cached overlay at wired UI call sites, with bundled fallback for missing
resources or formatting failure. The active pack remains stable after a background
download and loads when the process starts again. User-initiated language
selection uses the existing global language and Settings recreation path.

## Public Alpha updates

The public Alpha checks `updates/alpha.json` asynchronously at startup and from
Settings / About Heimdall. It compares the Android version code and offers the
exact version's CNB and GitHub downloads. Browser download and Android package
installation are the first delivery path. Android checks the APK identity on
cover-install. Tester Debug has a distinct package and does not offer public
Alpha updates.

### CNB preflight

Verify the CNB publishing path and the actual APK body anonymously with an
existing immutable Alpha before preparing a new release. The update generator
follows the attachment redirects, compares the full APK from both mirrors,
and writes a local manifest only after the bytes agree with GitHub's digest.
Run it with the existing release's tag. Verify the CNB download from a mainland
connection without a proxy.

### Publish a verified release

When the owner authorizes a public release:

1. Complete the existing exact-candidate Thor acceptance and immutable GitHub
   prerelease promotion. Keep the approved version, package, signature and digest.
2. Add a versioned CNB Release under the same version tag in the CNB repository.
   Upload the already-published APK and checksum file from GitHub.
3. Generate the localized update manifest only after both public download links
   are live. Provide a JSON mapping of locale tags to plain-text notes including
   `en`.

   ```sh
   python scripts/build_online_delivery.py update --tag v0.6.0-alpha.1 \
     --notes release-notes-localized.json --out staging/distribution/v1
   ```

   Use the approved tag. The generator requires the immutable GitHub prerelease
   and confirms size and SHA-256 by independently downloading from both sources.
4. Promote `updates/alpha.json` to the two distribution paths and verify both
   anonymously. Verify cover-install from the previous public Alpha on Thor.
   Check Profile, theme and application preferences, and test the alternate
   download link.

Release tags and APK bytes remain immutable. The update manifest only advertises
an already-published version. GitHub repository writes and CNB publication follow
the owner's release authorization.
