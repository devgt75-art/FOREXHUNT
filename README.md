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
- Offline heuristics estimate the active image region and find red/green candle-like candidates.
- A first-pass educational structure engine flags possible local swing highs/lows and counts rough horizontal clusters.
- The selected screenshot is shown with a visual overlay: approximate chart-area boundary and candidate pivot markers.
- Large screenshots are downscaled on-device before pixel analysis to reduce memory use; gallery URI read permission is retained when supported.
- Results are image coordinates only; the engine does not read OHLC values, calibrate the price axis, or infer market prices.
- The detector is experimental and may mistake indicators, grid decorations, or other colored objects for candles.

## Build
A GitHub Actions workflow builds a debug APK on pushes to `main` and stores it as the `FOREXHUNT-debug-apk` workflow artifact. The APK is not attached to the repository itself.

## Development milestones
- [x] Android project scaffold and image import
- [x] First-pass chart-area estimation
- [x] First-pass colored candle-like mark candidates
- [ ] Manual crop and chart-area adjustment
- [ ] Candle body/wick and price-axis extraction
- [x] First-pass educational swing-point observations (image coordinates only)
- [x] Visual overlay of detected points (manual correction remains pending)
- [ ] Educational market-structure annotations
- [x] Initial automated unit tests for swing-point rules\n- [ ] Offline reference-image dataset and accuracy benchmarking
