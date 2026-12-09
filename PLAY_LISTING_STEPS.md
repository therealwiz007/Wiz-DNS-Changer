# Play Console listing steps (Production, Wiz DNS Changer 2.0.0 (3))

For a Haiku. Chrome only, Play Console. Do not change the app, the version or the screenshots. Source folder: `D:\Claude Code\Wiz-DNS-Changer\store-assets\listing\<locale>\` (branch `aso/dns-production-2.0.0`; check out or merge it first).

## Per locale

Grow > Store presence > Main store listing (default = en-US), then Manage translations > add each language below.
For each locale open the files and paste the whole content (no edits, keep line breaks):

| Play language | Folder | Name (title) <- | Short description <- | Full description <- | Release note <- |
|---|---|---|---|---|---|
| English (United States) (`en-US`) | `store-assets/listing/en-US/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| English (India) (`en-IN`) | `store-assets/listing/en-IN/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| English (United Kingdom) (`en-GB`) | `store-assets/listing/en-GB/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| English (Australia) (`en-AU`) | `store-assets/listing/en-AU/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| English (Canada) (`en-CA`) | `store-assets/listing/en-CA/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Hindi (`hi-IN`) | `store-assets/listing/hi-IN/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Spanish (Latin America) (`es-419`) | `store-assets/listing/es-419/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Spanish (Spain) (`es-ES`) | `store-assets/listing/es-ES/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Spanish (United States) (`es-US`) | `store-assets/listing/es-US/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Portuguese (Brazil) (`pt-BR`) | `store-assets/listing/pt-BR/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Portuguese (Portugal) (`pt-PT`) | `store-assets/listing/pt-PT/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Indonesian (`id`) | `store-assets/listing/id/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Arabic (`ar`) | `store-assets/listing/ar/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Russian (`ru-RU`) | `store-assets/listing/ru-RU/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Turkish (`tr-TR`) | `store-assets/listing/tr-TR/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Vietnamese (`vi`) | `store-assets/listing/vi/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| French (France) (`fr-FR`) | `store-assets/listing/fr-FR/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| French (Canada) (`fr-CA`) | `store-assets/listing/fr-CA/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| German (`de-DE`) | `store-assets/listing/de-DE/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |
| Persian (`fa`) | `store-assets/listing/fa/` | `title.txt` | `short.txt` | `full.txt` | `release_notes.txt` |

## Release note (Production release screen)

On the Production release page, Release notes: for every locale above paste the content of that locale's `release_notes.txt` (max 500 characters, already checked). Use Play's `<en-US> ... </en-US>` tag format if pasting as one block, one tag per locale code. en-US is the same text as `store-assets/listing/release-notes-2.0.0.txt`.

## Rules

- If Play shows a language as not supported in the list, skip it and report it; do not substitute another language.
- Title, short and full description are separate fields per language; do not merge them.
- Machine-translated locales (everything except en-* and hi-IN) are flagged in `store-assets/ASO_NOTES.md`; paste them as they are, a native review comes later.
- Screenshots and graphics stay as they are (the same 8 shots and feature graphic for every language).
- Check each saved field against `store-assets/listing/COUNTS.md` (title 30, short 80, full 4000, notes 500); Play will refuse an over-limit field.
- After pasting, save the listing, then submit the Production release for review. Report any rejection text.
