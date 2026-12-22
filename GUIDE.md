# TFI Banisa · 0.2.0 test edition

Independent Java app for Android 8+ and Android TV. This project uses native Android views, VideoView and a small Java search model. It has no login, server, advertising SDK or embedded API credentials.

## Run

Install the test APK or run `bash build.sh` from this folder on Linux with JDK 17, zip, Android SDK platform 35 and Build Tools 35.0.0. Set ANDROID_HOME first. The script makes a local test key. Use a private release key for production. Different signing keys require separate installs, so back up your own catalog before uninstalling. This version has no export for profiles.

## First five minutes

1. Discover starts with 16 Telugu film references. Explore opens an external trailer search. Full movies and streaming subscriptions are not supplied.
2. Try "jersy", "నవ్వు", "mass fight", "Nani" or "2019". Voice hands speech recognition to the installed system provider. Web sends the entered query to your selected external service. Avoid personal information.
3. Select a title to save it or find similar titles. Switch between three local profiles with P1/P2/P3. Files are shared, progress and saved titles are separate. Profiles do not enforce access control.
4. Use + Media to choose a video file or add an authorized direct HTTPS video. Try a compatible H.264/AAC MP4 first. Playable filters out the discovery references. A device without a file picker can still use HTTPS.
5. On TV use the D-pad to navigate, OK to select or pause and left/right for ten-second seeks. Touch the playing video for controls. Home requests picture-in-picture on supported devices.

## Catalog format

Import a UTF-8 JSON file with at most 500 entries and 512000 bytes. Each import replaces the previous JSON catalog. Local files and individually added streams stay. Replace these example URLs with your own authorized endpoints.

```json
[{"title":"My short film","year":2026,"tags":"Telugu comedy family","url":"https://example.org/my-film.mp4","subtitle":"https://example.org/my-film.vtt"}]
```

Title and URL are required. WebVTT is optional and depends on Android caption settings and platform support. Use direct URLs, no DRM, cookies, passwords or secret tokens. URLs are stored in app preferences on the device. Only import trusted files. The player connects to the media and subtitle hosts when you play. Clear all removes local data for all profiles. Remove app permissions through Android to revoke persistent file access.

## How ranking works

Scout trains a six-class multinomial naive Bayes classifier at startup from a small hand-authored vocabulary. Exact and partial matches, one-edit title matches, actor, year and mood signals contribute to ranking. For you sums binary cosine similarity against up to 16 saved or unfinished items in catalog order. Similarity uses tags and can be weak with sparse metadata. This is a small offline model with no LLM, automatic translation or remote web crawler. External searches open other apps.

## Verification checklist

Run ScoutTest with assertions enabled. On both device types check cold launch, focus after scrolling, text and voice search, cancellation, offline behavior, adding media, subtitle rendering, background and resume, profile isolation and malformed imports. Verify a bad URL produces a message. Test with a known authorized video before distributing. This is a test build with no device certification.

## Add-ons

Open Add-ons → Try TFI trailers → Install → Blender Foundation → Sintel → TFI Trailers → resolution → Play. This is a remote example with three MP4 encodes of the trailer hosted by the Blender Foundation. No video is redistributed here. Internet access is required. Select Add to Playable to keep the URL for library search and resume. Temporary links can expire.

Alternatively paste a trusted HTTPS URL ending in /manifest.json. Installed providers are shared across local profiles. Select a provider to refresh its catalogs or remove it. Removing a provider leaves manually saved streams intact. Clearing imported data resets the entire app including providers.

This independent client supports a subset of the [Stremio HTTP protocol](https://github.com/Stremio/stremio-addon-sdk/blob/master/docs/protocol.md). It reads movie and series catalogs, episode IDs from series metadata returned by the catalog provider, and direct HTTPS stream URLs from a provider you select. Only the first page is requested. Max 80 catalogs, 300 rows per response, 2 MB JSON. It skips unsupported sources. No external provider code, private headers, torrents, license acquisition, subscription bypass, redirects on JSON endpoints, or full compatibility with other apps. No remote catalog search. Only install providers you trust and use media you have rights to access. Providers receive your IP and requested content IDs. Avoid credentials in URLs.

ProtocolTest requires org.json on the desktop JVM, tested with org.json:json:20240303. Run with assertions from the project root. The Android runtime supplies org.json on devices.
