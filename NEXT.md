# Next (stage 3 shipped, stage 4 next)

Shipped:
- v1.4.2 (v1.0.34): SRS engine + «ورد المراجعة» screen + home card.
- v1.5.3 (v1.0.39): hide modes (الآية / أول حرف / كلمات مختارة), mutashabihat detection, dark chip contrast.
- v1.6.0 (v1.0.40): A/B recording per ayah in the wird screen; mutashabihat now underline-only on the
  4 rarest shared words (`Similars.distinctiveShared`).
- v1.6.1 (v1.0.41): تسميع by speech recognition, ported from Masira (`audio/Tasmee.kt`), on-device first,
  `SpeechConsent` (SharedPreferences `hafizoon_speech`) with an AlertDialog before any online recognition.

Stage 4 next:
1. Error log: ayahs with the most lapses/hints, playable as one continuous audio list.
2. Settings entry for the speech-consent choice (currently asked once on first use, stored in prefs).
3. Optional: grade suggestion from the tasmee result (auto-suggest ثبت/تعثر, still his tap).

Notes:
- The emulator has no microphone, so the recognition path cannot be verified in CI screenshots; only
  the UI and the consent dialog can. Say so when reporting.
- Housekeeping: the temporary PAT (hafizoon-v150) is still live in GitHub settings; delete it and verify 401.
