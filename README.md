# Pixelboy

A GBA emulator for the phone browser, installable as an app.

## Install
Open the GitHub Pages link on your phone, then choose **Add to Home screen** / **Install app**.

## Updates
Commit a change to this repo. Once GitHub Pages has published it, the app picks it up the next time it is opened online.

No game files or BIOS are included. Use only games you have the right to use.

## Android APK
Download [Pixelboy.apk](Pixelboy.apk?raw=true). The installed app shows an **Update app** button when `apk.json` has a higher version.

To release a new version: build with `android/build.sh` (higher `VERSION`, same private signing key), then commit `Pixelboy.apk` and `apk.json` together. Keep the signing key out of this repo.
