# TripleTap — standalone Fabric client mod

Target: Minecraft 1.21.11, Java 21, Fabric.

This repository contains the v0.7.4 source release, including the independent client UI/configuration, target tracking, chase planner and opt-in movement actuator, Totem-pop tracking, bounded Part 1/Part 2 sequence, crystal/obsidian controllers, validation scripts, and GitHub Actions build workflow.

## Build

Requires Java 21 and Gradle 9.2.1. Run `gradle --no-daemon clean build`. The CI workflow provisions the toolchain and verifies the remapped production JAR.

## Validation and limitations

The isolated Java/helper tests and source checks do not replace a real Fabric build or in-game testing. This is an independent implementation, not bytecode-identical Nemesis parity. The source archive did not include Gradle wrapper bootstrap files, and no compiled JAR is claimed.
