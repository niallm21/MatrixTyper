# MatrixTyper

A lightweight, distraction-free Matrix-style writing app built with Tauri.

MatrixTyper keeps the idle writing surface deliberately minimal: black screen, phosphor text, no persistent tool clutter. Menus and search are summoned only when needed.

## Features

- Minimal fullscreen writing surface
- Matrix phosphor themes and adjustable glow
- Plain text (`.txt`), Markdown (`.md`) and encrypted `.mtx` saves
- Draft recovery and optional autosave
- Keyboard-native headings with `# `, `## `, `Ctrl+1`, `Ctrl+2`, and `Ctrl+0`
- Matrix divider with `--- `
- Summoned search with `Ctrl+F`
- Matrix rain easter egg
- Plain-text paste sanitization so external site styling cannot leak into the editor

## Supported platforms

- Windows 10/11
- Linux (X11 and Wayland, via WebKitGTK)

## Development

### Prerequisites

All platforms need [Node.js](https://nodejs.org) and a [Rust toolchain](https://rustup.rs).

**Windows** additionally needs the Microsoft C++ Build Tools and the WebView2 runtime (preinstalled on Windows 11).

**Linux** additionally needs the system WebKitGTK/GTK development packages:

```sh
# Debian / Ubuntu
sudo apt install libwebkit2gtk-4.1-dev libgtk-3-dev build-essential curl wget file libssl-dev librsvg2-dev

# Fedora
sudo dnf install webkit2gtk4.1-devel gtk3-devel openssl-devel curl wget file librsvg2-devel
sudo dnf group install "c-development"

# Arch
sudo pacman -S webkit2gtk-4.1 gtk3 base-devel curl wget file openssl librsvg
```

### Run and check

```sh
npm install
npm run dev
```

```sh
npm test
```

## Build

```sh
npm run build
```

Installers/bundles are written to `src-tauri/target/release/bundle/`:

- **Windows:** MSI and NSIS installers
- **Linux:** `.deb`, `.rpm`, and a portable `.AppImage` (the AppImage is the Linux equivalent of the standalone `.exe` — make it executable with `chmod +x` and run it directly)

End users on Linux only need the regular runtime libraries (`webkit2gtk-4.1`, `gtk3`), which the `.deb`/`.rpm` packages declare as dependencies and virtually every desktop distribution already ships.

### Setting MatrixTyper as the default text/Markdown app on Linux

The packaged `.desktop` entry declares `text/plain` and `text/markdown`, so after installing the `.deb`/`.rpm` you can make MatrixTyper the default handler with:

```sh
xdg-mime default MatrixTyper.desktop text/plain text/markdown
```

(or pick MatrixTyper under "Open With → Set as default" in your file manager).

The current tested Windows standalone build is `MatrixTyper-Standalone-V16.exe`, kept locally as a build artifact rather than committed to source control.
