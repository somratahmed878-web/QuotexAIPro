# Quotex AI PRO — Android prototype

## What this revision does
- Android Studio project for Android 6.0+ (minSdk 23), suitable as a starting point for a vivo Y16.
- Requests 60 one-minute candles from OTCharts `venue=quotex`.
- Requires the user's OTCharts API key and an exact symbol such as `EURUSD_otc`.
- Validates candle OHLC values, missing-bar metadata, and 60-second timestamp continuity.
- Runs a conservative EMA/RSI/candle-body heuristic. It shows CALL, PUT, or WAIT.
- The score shown is indicator confluence, **not** a probability or measured win rate.
- The app does not request or store the Quotex password, does not place trades, and does not claim 80% accuracy.

## Important provider constraints
Quotex does not publish an official developer API. OTCharts is an independent third-party data service, not affiliated with Quotex. Check its current terms, account limits, and symbol catalogue before use. A free account may be limited to a small number of requests and may not include live streaming. This prototype fetches a snapshot, not continuous tick updates.

## Build APK
1. Install Android Studio on a computer.
2. Open this project folder and allow Gradle sync.
3. Install the SDK/platform tools Android Studio requests.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. Android Studio usually writes the debug APK to `app/build/outputs/apk/debug/app-debug.apk`.

No signed release APK has been built or tested in this chat. Do not install APKs from unknown sources.


## Symbol catalogue
The app now loads `/v1/symbols?venue=quotex` and lets the user choose only a pair returned by the provider for that key. The API key is held in the screen's memory only; it is not written to disk by this prototype. The app then requests a 60-bar snapshot from `/v1/candles`.
