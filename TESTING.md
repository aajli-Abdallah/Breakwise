# Manual test pass (v1.9.0)

Do this once per release candidate, on the real phone. Tick what passes, note what fails.

## Setup and alarms
- [ ] Fresh install: Setup card lists missing items; each Fix button opens the right system page.
- [ ] Start session: ongoing notification appears with countdown and "Started at".
- [ ] Set movement interval to 15 min (Settings): a break alert arrives on time, screen off and locked.
- [ ] Alert vibrates; full-screen alert shows on a locked phone; heads-up shows when in use.
- [ ] Ignore an alert: urgent repeat after 2 min and 4 min; next break marks it MISSED.
- [ ] Reboot during a session: alarm still fires; ongoing notification returns.
- [ ] Force-stop the app during a session, then open it: timers re-arm.

## Breaks
- [ ] Break screen: Start, 60 s countdown, vibration at the end, Done.
- [ ] Snooze twice, then Snooze disappears (screen and notification).
- [ ] Skip, Done and Snooze from the notification actions.
- [ ] Eye break (20 s) appears between movement breaks; a movement break resets the eye timer.
- [ ] Long break (5 min) with the interval set to 60 min; it resets the other timers.
- [ ] Long-day alert (set 6 h, the minimum): after 6 h of one session a "Long day" notification and a long break appear. To test sooner, set the phone clock forward 6 h with a session running.
- [ ] "This hurts" on a knee exercise: area flagged, next breaks avoid it, flag shown in Settings > Exercises.
- [ ] Custom exercise: add, edit, disable, delete + Undo; it appears in rotation.

## Session control
- [ ] Pause from Home, notification, widget and tile; Resume keeps the remaining time.
- [ ] Stop session asks for confirmation; both notifications disappear.
- [ ] Quiet hours: an alarm inside the window is delayed to its end.

## Stats, backup, migration
- [ ] Stats screen: numbers plausible after a few breaks; charts draw.
- [ ] Update from v1.6.0 or earlier keeps old sessions (migration 1 to 2).
- [ ] Share backup, import it with Merge: everything "unchanged".
- [ ] Import with Replace (no session running): data matches; settings applied.
- [ ] Open the backup file from WhatsApp or Files: import preview appears.
- [ ] Corrupt file (rename a .txt to .json): clear error message.
- [ ] Reminder card appears after the delay; disappears after sharing.

## Home and system
- [ ] Widget: add it, Start/Pause/Resume from it; countdown ticks.
- [ ] Quick Settings tile: start, pause, resume.
- [ ] Water counter +1 / -1; resets the next day.
- [ ] Language and theme switches apply (language restarts the screen).
- [ ] Rotate the phone during a break: countdown keeps going.
