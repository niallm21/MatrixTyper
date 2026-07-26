# Cube Solver (Android)

An Android app that solves a real Rubik's cube:

1. **Scan** – point the camera at each of the 6 faces (the app walks you
   through the order and how to turn the cube between shots). Sticker
   colours are detected automatically; tap any sticker to correct a
   misread before confirming.
2. **Solve** – the scanned cube is solved with the min2phase
   implementation of Kociemba's two-phase algorithm (solutions are
   typically ~20 moves).
3. **Follow** – a 3D model of *your* cube animates every move with
   plain-English instructions ("Turn the RIGHT face (red centre) a
   quarter turn clockwise"). Step forward/back at your own pace or press
   Play. Drag the model to look around it.

There is also a **Demo** button on the home screen that generates a random
cube and plays through its solution, so you can try the 3D walkthrough
without scanning anything.

## Building

No Gradle or Android Studio required — the app is plain framework Java
(no androidx), packaged with the classic command-line tools:

```bash
sudo apt install aapt dalvik-exchange zipalign apksigner   # Debian/Ubuntu
./build.sh                                                 # -> build/app-debug.apk
```

`build.sh` downloads the API 34 `android.jar` platform stubs on first run
and generates a debug signing keystore under `.tools/`.

Install on a phone by copying `build/app-debug.apk` over and opening it
(you may need to allow "install unknown apps"). Requires Android 7.0+.

## Testing

`test/LogicTest.java` runs on a desktop JVM and verifies, over many random
cubes, that the scan-order plumbing, the solver, and the exact integer
rotation math used by the 3D renderer all agree — applying the generated
solution to the scanned state always yields a solved cube:

```bash
javac -nowarn -cp .tools/android.jar -d build/test \
    $(find src test -name '*.java' ! -name 'CubeRenderer.java' \
      ! -name 'ScanActivity.java' ! -name 'MainActivity.java' ! -name 'SolveActivity.java')
java -cp build/test LogicTest 100
```

## Code layout

| Path | What |
| --- | --- |
| `src/com/niallm/cubesolver/ScanActivity.java` | camera2 preview, 3×3 grid overlay, colour detection + tap-to-fix, 6-face guided flow |
| `src/com/niallm/cubesolver/SolveActivity.java` | 3D walkthrough screen (Next/Back/Play) |
| `src/com/niallm/cubesolver/CubeRenderer.java` | OpenGL ES 2.0 cube renderer + turn animation |
| `src/com/niallm/cubesolver/TurnMath.java` | shared integer rotation math (renderer + tests) |
| `src/com/niallm/cubesolver/FaceletMap.java` | facelet index ↔ 3D cubie mapping |
| `src/com/niallm/cubesolver/SolverUtil.java` | scan → facelet string → min2phase glue, friendly errors |
| `src/cs/min2phase/` | vendored min2phase solver |

## Licence note

`src/cs/min2phase/` is [min2phase](https://github.com/cs0x7f/min2phase)
by Shuang Chen, licensed under **GPL-3.0**; distributing builds of this app
means the app as a whole is GPL-3.0.
