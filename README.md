# Wear Sleep Alarm

Wear OS alarm that rings after a set amount of actual sleep, and stays silent if you wake up earlier.

- Detects sleep with Health Services, no manual start
- Pauses while you are awake at night, starts over after 2 hours awake
- Sleep time from 30 minutes to 12 hours

Made for the Galaxy Watch9. Needs Wear OS 5 or newer and a watch that reports sleep to Health Services.

## Install

Connect the watch over adb, then run:

```
./gradlew installDebug
```

Open **Smart Alarm** on the watch, set the sleep time and tap **Turn on**.
