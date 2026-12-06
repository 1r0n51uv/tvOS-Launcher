# Fork notes

This is a fork of [techgenius1/tvOS-Launcher](https://github.com/techgenius1/tvOS-Launcher). The dojo's
`keeper` agent (see `1r0n51uv/ron1n-dojo`, FLOW-013) reads this file every time upstream publishes a
release, merges it here and opens a PR from `sync/vX`. Keep it current: it is what the agent knows
about what we changed.

## What we changed

The list for people is the "Questo fork" section of `README.md`; for the agent, in short:

- **Home**: Sources card (`Sources.java`: list saved in the "sources" prefs, edited in Settings →
  `sources_mgr`; built-in images in `assets/sources/`; `SourcePlayerActivity` plays HDMI through TvView on
  Fire OS, where Amazon's player needs a signature permission), seasonal theme (`Themes.java`, hooked in
  `MainActivity` and in Settings → Look). In `HomeDashboard.java` the fork's code is the Sources block, the
  widget registry (`DEFAULT_WIDGET_IDS`), the football lists and the country lists: keep the diff that small.
- **Removed on purpose**: Prayer Times and Cricket widgets (left out of `DEFAULT_WIDGET_IDS` and of
  Settings; upstream's code for them stays, unreachable, to keep syncs simple), non-European leagues and
  teams, news/releases countries outside the West. If upstream changes those, keep them removed.
- **Languages: English and Italian only.** Delete every other `res/values-xx` upstream adds and keep
  `I18n.LANGUAGE_CODES = { LANG_EN, LANG_IT }`.
- **Football**: European competitions only (`LEAGUES`, `POPULAR_TEAMS` and the "all" codes in
  `fetchFootballMatches`), Napoli as default favourite.
- **Strings**: since 2.3.0 upstream keeps its texts in `res/values/strings.xml` (+ `values-it`) read with
  `I18n.resourceString(c, R.string.x)`; take those from upstream. The fork's own texts don't go in
  strings.xml: they stay in the code in English through `I18n.s(c, "English", null)` / `I18n.t(c, key)`
  (and `tr(...)` in `SettingsActivity`), with the Italian in `I18nIt.java` (`it("English", "Italiano");`)
  and t() keys' English in `I18nIt.EN`. That keeps syncs free of strings.xml conflicts.
- **Fire TV Home fix** (`PowerService`): `isStockHomeWindow` lets Fire OS Settings
  (`com.amazon.tv.launcher/.ui.MainSettingsActivity`) through, `sendStockHomeBack` waits 500 ms only when a
  Settings trampoline window came just before. `Inputs.open` sends passthrough inputs to
  `SourcePlayerActivity` on Fire OS and prefers the live TV app for the tuner.
- **Updates point at the fork**: `AppUpdater.GITHUB_API_LATEST` and `GITHUB_FALLBACK_APK` use
  `1r0n51uv/tvOS-Launcher`. Never take upstream's value here.
- **Fork automation**: `.github/workflows/` (`ci.yml`, `release.yml`, `fork-sync.yml`),
  `.github/scripts/fork-sync.sh`, `CHANGELOG.md` (ours, Italian), this file.

## Rules for a sync

1. Branch `sync/v<upstream version>` from `main`, then merge the upstream **tag** (`git merge v<X>`),
   never a squash: the history must keep upstream's commits.
2. On a conflict, keep upstream's code and re-apply our changes above on top; the README's "Questo fork"
   section stays at the top.
3. Every string upstream added or changed in the UI that has no Italian yet gets an `it(...)` line in
   `I18nIt.java`, translated (the app falls back to English for the rest, but we want none left).
4. **Version**: the higher of upstream's and ours; if ours is higher or equal, ours +1 patch. Set it as the
   default in `build.sh`: `--version-code "${VERSION_CODE:-N}" --version-name "${VERSION_NAME:-X.Y.Z}"`,
   with N = X*10000 + Y*100 + Z (2.2.6 -> 20206). The release workflow passes the same values.
5. **Changelog**: a `## [<version>]` section in `CHANGELOG.md`, in Italian: what upstream brought, short.
   The release fails without it.
6. Anything beyond `I18nIt.java` lines, the `build.sh` version line and `CHANGELOG.md` makes the PR
   "not clean": it waits for the owner (`needs-review`). That is the normal case here.
7. Never push to `main`, never merge: `fork-sync.yml` decides, with fixed rules, after the CI is green.
8. Signing: releases are signed with the key in the `TVOS_KEYSTORE_B64` secret (the `debug.keystore` the
   installed app was built with, alias `debug`). Never change it: Android refuses updates signed with
   another key.
