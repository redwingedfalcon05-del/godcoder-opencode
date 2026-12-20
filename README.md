# godcoder OpenCode v2

<p align="center">
  <strong>OpenCode coding workspace and Minecraft plugins for godcoder</strong>
</p>

<p align="center">
  <a href="https://github.com/redwingedfalcon05-del/godcoder-web"><img alt="Web companion" src="https://img.shields.io/badge/Companion-godcoder_web-78e5c1?style=for-the-badge"></a>
  <img alt="Java" src="https://img.shields.io/badge/Java-21%2F25-f89820?style=for-the-badge">
  <img alt="Gradle" src="https://img.shields.io/badge/Gradle-9.6-02303A?style=for-the-badge">
  <img alt="License" src="https://img.shields.io/badge/License-TBD-ef6f6c?style=for-the-badge">
</p>

> **Companion repository:** [godcoder Web](https://github.com/redwingedfalcon05-del/godcoder-web)  
> **Discord:** [Join the godcoder community](https://discord.gg/DBk585Hcry)

## Overview

This repository is the OpenCode-oriented coding workspace for godcoder. It provides Java 21/25 and Gradle project structure, repository instructions that keep implementation consistent across the Web and OpenCode environments, and Minecraft Paper plugins.

## What's New in v2

- Restored the Gradle wrapper JAR so `./gradlew build` works out of the box.
- Added [`bountyboard/`](bountyboard/README.md): a complete, self-contained Paper bounty plugin with XP-level bounties, YAML persistence, permissions, tab completion, configurable messages, and JUnit tests.
- Verified `bountyboard` builds and passes its 5 tests on Java 21 and Java 25, and loads on Paper 1.21.11 (Java 21) and Paper 26.3 (Java 25).
- Bumped BlissWisps to release 2.0.0 and refreshed the shared coding instructions for live facts.

## What's New in v2.1.1

- Bumped to version 2.1.1 to match the companion Web app v2.1.1, where general-mode statements and greetings skip web search and token streaming renders faster
- Verified BlissWisps 2.1.1 builds on Java 21 and Java 25, and bountyboard builds and passes its tests on both

## What's New in v2.0.1

- Bumped to version 2.0.1
- Added a complete `godcoder` model installation tutorial and shipped the model definition in [`ollama/Modelfile`](ollama/Modelfile)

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

- Java 21 or Java 25
- Gradle 9.6 or the included wrapper
- OpenCode
- Optional local Ollama `godcoder` model

## Install the godcoder Model

This repository contains the godcoder [`ollama/Modelfile`](ollama/Modelfile) used by the companion Web app. Install Ollama and create the model:

```bash
# 1. Install Ollama (skip if already installed)
curl -fsSL https://ollama.com/install.sh | sh

# 2. Put the godcoder model file (godcoder-Q4_K_M.gguf) next to Modelfile
cd ollama

# 3. Create the godcoder model
ollama create godcoder -f Modelfile

# 4. Verify
ollama run godcoder "hello"
```

The Modelfile configures the godcoder system prompt, ChatML template, and generation settings (`temperature 0.2`, `top_p 0.9`, `top_k 40`, `repeat_penalty 1.1`, `num_ctx 16384`).

Then set this in the Web app's `.env` (never commit `.env`):

```bash
OLLAMA_MODEL=godcoder
OLLAMA_URL=http://127.0.0.1:11434
```

## Quick Start

```bash
./gradlew build
```

## Repository Layout

```text
GODCODER.md              godcoder coding instructions
build.gradle.kts         BlissWisps Java/Gradle build configuration
settings.gradle.kts      Gradle project settings
docs/                    implementation research and specifications
src/main/java/           BlissWisps Java source code
bountyboard/             BountyBoard Paper bounty plugin (standalone Gradle project)
```

## Development

```bash
./gradlew clean build
./gradlew test

# BountyBoard plugin (standalone project)
./gradlew -p bountyboard test
./gradlew -p bountyboard build
```

Set `JAVA_HOME` to JDK 21 or JDK 25 before building.

## Companion Web App

Use [godcoder-web](https://github.com/redwingedfalcon05-del/godcoder-web) for the browser chat interface, private accounts, admin panel, memories, and Tailscale routing.

## Open Source

This repository is open source. No private credentials, databases, model blobs, API keys, or system configuration are included.
