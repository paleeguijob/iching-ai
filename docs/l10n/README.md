# Localization baseline

`strings-baseline.tsv` lists every user-visible string in the app, Thai beside English (`key`, `th`, `en`).
Strings that take values are shown with fixed samples (`‹x›` for text, 1 and 3 for counts, each enum value),
so plurals and every variant can be read in one place. Line breaks are written as `\n`.

`LocalizationBaselineTest` (composeApp, host tests) fails when the app's wording no longer matches this file.

When you change wording on purpose, record the baseline again and commit it with the change, so the review
shows exactly which sentences changed in both languages:

```bash
cd frontend
RECORD_L10N=1 ./gradlew :core:strings:testAndroidHostTest --tests '*LocalizationBaselineTest*'
```

The file opens directly in Google Sheets or Excel (tab-separated) for a translator to review.
