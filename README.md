# Chess (VoxelNova)

Chess for Android with the [Stockfish](https://stockfishchess.org) engine.

- Kotlin, Jetpack Compose, Material 3; compileSdk 37.1, targetSdk 37, minSdk 29
- Own move generator for the board (tested with perft), Stockfish 19 for the computer opponent and hints
- Stockfish is compiled from source with the Android NDK in GitHub Actions (`scripts/build-stockfish.sh`)
  and runs as a separate process over the UCI protocol
- Every push to `main` builds a signed release `.aab` (Google Play) and `.apk` files, and publishes them in **Releases**

## License

This app includes Stockfish and is therefore distributed under the
[GNU General Public License v3](LICENSE). Stockfish is © the Stockfish developers.
