# Shadowveil

Shadowveil is an Android action-platformer project. This repository contains the Android source, game assets, manifest, and build/simulation scripts.

## Project structure

- `src/` — Java source code.
- `app/assets/` — game backgrounds, sprites, traps, and other visual assets.
- `res/` — Android resources.
- `AndroidManifest.xml` — Android application manifest.
- `build.sh` — project build script.
- `mk.py` — build/helper script.
- `sim/` and `sim.sh` — simulation/test files and runner.

## Build

This source archive includes a project-specific `build.sh` script. Review its requirements and run it from the repository root in an environment with the required Android build tools installed:

```bash
chmod +x build.sh sim.sh
./build.sh
```

The exact output and toolchain requirements are defined by the script.

## Security note

Signing keystores and private signing credentials should not be committed to source control. The source archive's `key.jks` was intentionally excluded from this repository-ready copy. Keep signing credentials backed up securely and outside Git.
