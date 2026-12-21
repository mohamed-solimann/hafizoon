# Next (engine work in progress)

Done this cycle: `data/Srs.kt` - per-ayah confidence state (reps, lapses, open hints, interval, next due),
derived score 0..100, ladder 1/2/4/7/14/30/60/120/240, make-up debt (missed days carried, never reset),
minimum-survival floor of 8 ayahs/day, `WirdBuilder.build()` ranked word, and `SrsStore` JSON persistence
(`files/srs.json`). Compiles; not yet wired to UI.

Next run, in order:
1. Wire `SrsStore` into `Hafiz` (create once in MainActivity, pass down like `quran`), seed states from
   plan portions / memorized sets / review items.
2. «ورد اليوم» screen: ayah-by-ayah review, hide whole ayah -> tap to reveal (counts as a hint via
   `recordHint`), buttons «ثبّت» / «تعثر» calling `record(surah, ayah, remembered)`, progress + debt line.
3. Home card + Review tab entry showing today's word: due count, debt, capped notice.
4. Stage 2 hiding modes inside the word screen: hide selected words, first-letter-of-word mode,
   متشابهات highlighted with a comparison card on error. Reading mode stays free of hiding controls.
5. Stage 3 audio: range repeat with silence gap = recitation duration, A/B recording.
6. Stage 4: error log (most-missed ayahs) playable as one continuous audio list.

## Housekeeping owed
- Temporary GitHub PAT used for this cycle is still alive and must be deleted (GitHub settings > tokens),
  then verified 401.
- Cloud browser lease `L-qnxsa5gmlkiviyirindso5la76roeoic` (config-h) is still open; report its github.com
  outcome and release it.
