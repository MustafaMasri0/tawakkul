# Adhan from an exact alarm, on the alarm stream

Each adhan is an exact alarm that starts a short foreground service, which plays the sound as alarm audio. Since Android 17, an app like ours that plays sound in the background without this is muted.

The alarm stream ignores the phone's silent switch, so the app checks silent, vibrate and Do Not Disturb itself and stays quiet unless the person turned on "Play on silent" for that prayer.

Exact alarms use `SCHEDULE_EXACT_ALARM`, which the person allows in system settings. Google Play names only alarm, timer and calendar apps for `USE_EXACT_ALARM`, the permission that needs no asking. Without it the app still schedules inexact alarms and shows a notification, which may come late and without the adhan.

## Considered Options

- The adhan as a notification channel's sound: no service, but no stop from a volume key and no volume of its own, and one developer found Samsung phones on Android 17 dropping it.
- `USE_EXACT_ALARM`: one question fewer, but Google Play could refuse the app.
