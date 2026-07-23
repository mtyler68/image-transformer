# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-07-17

### Added

- CLI (`image-transformer`) that applies a 3×3 perspective matrix to images and MP4-family videos
- Matrix input via `-m` / `--matrix` or `-f` / `--matrix-file` (9 perspective or 6 affine values)
- Parallel tiled image transforms with `--tile-size` and safety bound `--max-pixels`
- Video transforms that re-encode frames (H.264) and preserve audio when present
- Maven packaging with platform FFmpeg natives (macOS x86_64 / arm64, Windows x86_64)
- Native app packaging via `jpackage` (`-Pdist`) and helper scripts for macOS / Windows
- GitHub Actions workflow to publish native artifacts on `v*` tags
