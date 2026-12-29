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

## Development milestones
- [ ] Android project scaffold and image import
- [ ] Chart-area detection and crop/zoom tools
- [ ] Candle and price-axis extraction
- [ ] Price Action structure detection
- [ ] Educational scenario and chart annotations
- [ ] Offline test images and accuracy checks
