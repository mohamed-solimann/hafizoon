# Next (engine: stage 1 shipped, stage 2 next)

Shipped v1.4.2 (release v1.0.34, versionCode 20):
- `data/Srs.kt`: per-ayah state (reps, lapses, hints, interval, nextDue), derived score, ladder
  1/2/4/7/14/30/60/120/240, make-up debt, MIN_SURVIVAL=8, `WirdBuilder` ranking, `SrsStore` JSON
  (`files/srs.json`), `WirdSeed.run()` called in MainActivity after demo seeding.
- `ui/WirdScreen.kt`: «ورد المراجعة» (hidden dots -> tap reveals + records a hint, ثبت / تعثر buttons,
  progress "الآية N من M", debt line) + `WirdCard` on HomeGlass.
- Routing: `Dest.Wird`, initial screen key `wird`, screenshots 12_wird / 13_wird_night in the workflow.

Stage 2 next (then 3, then 4):
1. Hiding modes inside WirdScreen: hide selected words, first-letter-of-word mode, متشابهات in a light
   colour with a comparison card on error. Reading mode stays free of hiding controls.
2. Audio: range repeat with a silence gap measured from the recitation's own duration; A/B local recording.
3. Error log: most-missed ayahs playable as one continuous audio list.
4. Polish the Wird screen visually (it is a single card + two buttons today).

Housekeeping: no PAT is live (last one deleted and verified 401); no cloud browser lease open.
