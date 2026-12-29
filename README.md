# FOREXHUNT

Offline Android chart-study app focused on Price Action.

## Goal
Import chart screenshots from MetaTrader 4/5 or TradingView and produce an educational, hypothetical chart analysis. The app does not connect to brokers, place orders, or provide personalized financial recommendations.

## Planned workflow
1. Import an image from the device gallery.
2. Select the chart source (MetaTrader or TradingView) and optionally enter the symbol and timeframe.
3. Detect the chart area, candles, and price axis where possible.
4. Identify visible market structure, swing highs/lows, support/resistance, breakouts, and retests.
5. Show a clearly marked hypothetical scenario with an explanation and uncertainty notes.
6. Allow manual correction of extracted price levels when image reading is uncertain.

## Important limitations
- Screenshot analysis is approximate. Cropped axes, scaling, overlays, low resolution, and chart themes can reduce accuracy.
- If price calibration or candle detection is unreliable, the app must ask for manual input or report that it cannot analyze the image.
- Any entry/stop/target levels are for educational simulation only, not instructions to trade or guaranteed outcomes.
- The app works offline; image processing and analysis must run locally on the Android device.

## Initial technical direction
- Native Android app using Kotlin.
- Android photo picker for image import.
- On-device image processing (OpenCV or equivalent) for chart/candle detection.
- Rule-based Price Action analysis first; no RSI, MACD, or other indicators.
- Keep image parsing separate from market-structure rules so each part can be tested independently.

## Current prototype
- Android/Kotlin + Jetpack Compose interface.
- Import a chart screenshot from the device.
- Offline heuristics estimate the active image region and count red/green candle-like marks.
- The current detector is experimental and may also count indicators or chart decorations. It does not read candle OHLC values or infer actual prices.

## Build
A GitHub Actions workflow builds a debug APK on pushes to `main` and stores it as the `FOREXHUNT-debug-apk` workflow artifact. The APK is not attached to the repository itself.

## Development milestones
- [x] Android project scaffold and image import
- [x] First-pass chart-area estimation
- [x] First-pass colored candle-like mark candidates
- [ ] Manual crop and chart-area adjustment
- [ ] Candle body/wick and price-axis extraction
- [ ] Educational market-structure annotations
- [ ] Offline test images, automated tests, and accuracy checks
