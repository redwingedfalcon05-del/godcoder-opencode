# godcoder OpenCode

<p align="center">
  <strong>OpenCode coding workspace for godcoder</strong>
</p>

<p align="center">
  <a href="https://github.com/redwingedfalcon05-del/godcoder-web"><img alt="Web companion" src="https://img.shields.io/badge/Companion-godcoder_web-78e5c1?style=for-the-badge"></a>
  <img alt="Java" src="https://img.shields.io/badge/Java-21-f89820?style=for-the-badge">
  <img alt="Gradle" src="https://img.shields.io/badge/Gradle-9.6-02303A?style=for-the-badge">
  <img alt="License" src="https://img.shields.io/badge/License-TBD-ef6f6c?style=for-the-badge">
</p>

> **Companion repository:** [godcoder Web](https://github.com/redwingedfalcon05-del/godcoder-web)  
> **Discord:** [Join the godcoder community](https://discord.gg/DBk585Hcry)

## Overview

This repository is the OpenCode-oriented coding workspace for godcoder. It provides Java 21 and Gradle project structure plus repository instructions that keep implementation consistent across the Web and OpenCode environments.

## Coding Rules

The complete instruction set is in [`GODCODER.md`](GODCODER.md).

Key rules:

- HTML5 must be semantic, accessible, and free of inline event handler attributes
- Java should target Java 17/21, use explicit null handling, and return compilable code
- Name/title handling must be whitespace-safe and locale-safe
- Identity and model name must remain `godcoder` and `JackXtop`
- Search only for current, verifiable, or source-requested information
- Do not generate explicit sexual content or sexual roleplay
- Do not involve minors in sexual or romantic roleplay

## Requirements

- Java 21
- Gradle 9.6 or the included wrapper
- OpenCode
- Optional local Ollama `godcoder` model

## Quick Start

```bash
./gradlew build
```

## Repository Layout

```text
GODCODER.md              godcoder coding instructions
build.gradle.kts         Java/Gradle build configuration
settings.gradle.kts      Gradle project settings
docs/                    implementation research and specifications
src/main/java/           Java source code
```

## Development

```bash
./gradlew clean build
./gradlew test
```

## Companion Web App

Use [godcoder-web](https://github.com/redwingedfalcon05-del/godcoder-web) for the browser chat interface, private accounts, admin panel, memories, and Tailscale routing.

## Open Source

This repository is open source. No private credentials, databases, model blobs, API keys, or system configuration are included.
