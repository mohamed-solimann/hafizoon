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


## After v1.8.0 (v1.0.44)
- Done: احفظ زيادة screen (`ui/ExtraMemorizeScreen.kt`, Dest.Extra, screenshots 21/22), أعد الورد, settings
  «التسميع بالنت» (`AppSettings.speechOnline` + `SpeechConsent`), error log (v1.7.0).
- Fixed: the online fallback reused the cached on-device recognizer; it now destroys it and builds a
  network recognizer before retrying (`audio/Tasmee.kt`).
- Open: verify the online recognition path on the user's S23 Ultra (no mic in CI). If the result is wrong,
  suspect alignment tolerance and the Arabic offline pack first.
- Housekeeping: delete the temporary PAT (hafizoon-v170) in GitHub settings and verify 401.

## After v1.9.0 (build 48)
- Stage 4 «سجل الأخطاء» finished as a real audio list: the row now shows the ayah text, not just the
  reference; the playlist has pause/resume, jump-to-ayah by tapping a row, «من الأول» and «إيقاف»,
  pre-loads the next ayah while the current one plays, leaves a 0.7s gap, auto-scrolls to the playing
  row only when it is off screen, and says so honestly after 3 failed downloads instead of hanging.
- `audio/Audio.kt`: Player gained pause/resume, and a failed ayah now ends the item (it used to stall
  any chain waiting for an onEnd that never came).
- Home (glass) has a «سجل الأخطاء» card under the wird card with the count of weak ayahs; the wird
  header chip still works.
- Demo mode seeds a believable error log (`Demo.seedErrors`) so screenshots show a real list.
- Stage 4 item 3 (auto-suggest ثبت/تعثر from the tasmee result) is deliberately NOT done: tasmee is
  still unverified on his phone, and changing its behaviour before he tries it would confuse the test.
- versionName 1.9.0 / versionCode 15.
