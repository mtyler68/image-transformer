# image-transformer

CLI tool that applies a 3×3 perspective (homography) matrix to images and MP4 videos, writing a sibling file with a `-transformed` suffix.

## Requirements

- JDK 21+ (full JDK with `jpackage` if you build native installers)
- Maven Wrapper included (`./mvnw`)

## Build

```bash
./mvnw -B package
```

Runnable JAR and dependencies land under `target/`:

```bash
java -jar target/image-transformer-1.0.0.jar --help
```

## Usage

```bash
# Nine row-major perspective coefficients
image-transformer photo.png -m 1,0,0,0,1,0,0,0,1

# Six AffineTransform values (m00,m10,m01,m11,m02,m12)
image-transformer photo.png -m 1,0,0,1,10,20

# Matrix from a file (comma / whitespace separated)
image-transformer clip.mp4 -f matrix.txt

# Options
image-transformer MEDIA -m ... [--tile-size PIXELS] [--max-pixels COUNT] [-q]
```

The absolute path of the output file is printed to stdout. Progress logs go to stderr unless `-q` / `--quiet` is set.

### Matrix format

Perspective values are row-major:

```
[ x' ]   [ m00  m01  m02 ] [ x ]
[ y' ] = [ m10  m11  m12 ] [ y ]
[ w' ]   [ m20  m21  m22 ] [ 1 ]

X = x' / w' ,  Y = y' / w'
```

Six-value affine inputs are embedded as a perspective matrix for convenience.

### Supported media

| Kind   | Extensions / notes                                      |
|--------|---------------------------------------------------------|
| Images | Formats supported by ImageIO (e.g. PNG, JPEG, GIF, BMP) |
| Video  | `mp4`, `m4v`, `mov` (frame-by-frame; audio preserved)   |

Output is written next to the input as `<stem>-transformed.<ext>`.

## Native packages

OS-specific FFmpeg natives are selected automatically via Maven profiles.

### macOS

```bash
./scripts/build-macos.sh
```

Produces `dist/macos/image-transformer.app` and a `.dmg`. Run:

```bash
dist/macos/image-transformer.app/Contents/MacOS/image-transformer --help
```

### Windows

```powershell
.\scripts\build-windows.ps1
```

Requires WiX Toolset for MSI/EXE installers. Artifacts go under `dist/windows/`.

### Maven profile

```bash
./mvnw -B -Pdist package
```

Builds a `jpackage` app image for the current OS under `target/dist/`.

## CI

The [Native executables](.github/workflows/native-executables.yml) workflow builds macOS (x64 / arm64) and Windows packages on `v*` tags and `workflow_dispatch`.
