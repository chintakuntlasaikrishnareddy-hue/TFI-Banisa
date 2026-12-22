# TFI Banisa · 0.4.0 test edition

Independent Java app for Android 8+ and Android TV. This project uses native Android views, VideoView and a small Java search model. It uses local login and has no account server, advertising SDK or embedded API credentials.

## Unlock and browse

On first launch set up one local email ID and a unique 12–256 character password. Do not enter your email provider password. The address is a local identifier. There is no mailbox verification, cloud account, email recovery or cross-device sync. A per-install random salt and a PBKDF2-HMAC-SHA256 verifier are kept in app preferences. This gates the UI and does not encrypt files. The three profiles share the same login. P1 → Lock and sign out ends the session. Returning after two minutes away from the app requires login. Playing in picture-in-picture still counts as visible. Clearing Android app data erases the login and library.

20 starter films and shorts have stream URLs. Swipe below the featured film for online catalogs, 25 curated language lists and year selection. Cinemeta and Kitsu show metadata, not video access. A compatible provider is needed for those titles. Saved catalog names are separate from playable bookmarks. Search uses the selected remote provider only after a tap. Internet Archive browsing filters for public-domain labels and MPEG4. The player checks the item's label and available MP4 before attempting playback. Labels are supplied by uploaders and do not establish rights in every country. The current archive search may return duplicates, incorrect labels and unavailable files.

Network services receive your IP, requests and any online search terms you send. Posters are fetched from the catalog image providers. No account password or email is sent by this app. Built-in feeds do not require installation. User-supplied add-ons remain separately removable. Cinemeta redirects are allowed to its catalog host. Titles and files may change or be unavailable in your region. This version is a test build.

## Run

Install the test APK or run `bash build.sh` from this folder on Linux with JDK 17, curl, sha256sum, zip, Android SDK platform 35 and Build Tools 35.0.0. Set ANDROID_HOME first. The script makes a local test key. Use a private release key for production. Different signing keys require separate installs, so back up your own catalog before uninstalling. This version has no export for profiles.

## First five minutes

1. Tap Play now or a film card to open the built-in player. Network access and compatible VP9/Opus playback are needed for Wikimedia streams. Internet Archive films use MP4. The older links to external searches were removed. No subscription catalog or subscription access is included.
2. Open the search icon for library search. Try "spring", "navvali", "mass fight" or "2019". Voice uses the system speech provider.
3. Long press a card for save, similar titles and progress controls. P1 opens the profile switcher and sign-out menu. Media is shared, progress and favorites are separate.
4. Use + to choose a file, add a direct HTTPS stream or import a catalog. My media lists imports. Use an H.264/AAC MP4 for a compatibility check.
5. On TV use the D-pad to navigate, OK to select or pause and left/right for ten-second seeks. Touch the playing video for controls. Home requests picture-in-picture on supported devices.

## Catalog format

Import a UTF-8 JSON file with at most 500 entries and 512000 bytes. Each import replaces the previous JSON catalog. Local files and individually added streams stay. Replace these example URLs with your own authorized endpoints.

```json
[{"title":"My short film","year":2026,"tags":"Telugu comedy family","url":"https://example.org/my-film.mp4","subtitle":"https://example.org/my-film.vtt"}]
```

Title and URL are required. WebVTT is optional and depends on Android caption settings and platform support. Use direct URLs, no DRM, cookies, passwords or secret tokens. URLs are stored in app preferences on the device. Only import trusted files. The player connects to the media and subtitle hosts when you play. Clear all removes local data for all profiles. Remove app permissions through Android to revoke persistent file access.

## How ranking works

Scout trains a six-class multinomial naive Bayes classifier at startup from a small hand-authored vocabulary. Exact and partial matches, one-edit title matches, actor, year and mood signals contribute to ranking. For you sums binary cosine similarity against up to 16 saved or unfinished items in catalog order. Similarity uses tags and can be weak with sparse metadata. This is a small offline model with no LLM, automatic translation or remote web crawler. Typing filters the local catalog. Online queries are only sent when you choose an online action.

## Verification checklist

Run ScoutTest, CatalogTest, LoginTest, FeedTest and ProtocolTest with assertions enabled. FeedTest and ProtocolTest need org.json on a desktop JVM. On both device types check cold launch, focus after scrolling, text and voice search, cancellation, offline behavior, adding media, subtitle rendering, background and resume, profile isolation and malformed imports. Verify a bad URL produces a message. Test with a known authorized video before distributing. This is a test build with no device certification.

## Add-ons

Open Add-ons → Try TFI trailers → Install → Blender Foundation → Sintel → TFI Trailers → resolution. This is a remote example with three MP4 encodes of the trailer hosted by the Blender Foundation. No video is redistributed here. Internet access is required. Select Save a stream to My media to keep the URL for library search and resume. Temporary links can expire.

Alternatively paste a trusted HTTPS URL ending in /manifest.json. Installed providers are shared across local profiles. Select a provider to refresh its catalogs or remove it. Removing a provider leaves manually saved streams intact. Clearing imported data resets the entire app including providers.

This independent client supports a subset of the [Stremio HTTP protocol](https://github.com/Stremio/stremio-addon-sdk/blob/master/docs/protocol.md). It reads movie and series catalogs, episode IDs from series metadata returned by the catalog provider, and direct HTTPS stream URLs from a provider you select. Only the first page is requested. Max 80 catalogs, 300 rows per response, 2 MB JSON. It skips unsupported sources. No external provider code, private headers, torrents, license acquisition, subscription bypass, redirects on JSON endpoints, or full compatibility with other apps. Online search is available for built-in catalogs. Only install providers you trust and use media you have rights to access. Providers receive your IP and requested content IDs. Avoid credentials in URLs.

ProtocolTest requires org.json on the desktop JVM, tested with org.json:json:20240303. Run with assertions from the project root. The Android runtime supplies org.json on devices.

## Brand artwork

The TFI wordmark uses separate T, F, I, bevel, orange play and glint paths. Edit res/drawable/monogram.xml for the header, res/drawable/foreground.xml for the adaptive foreground, res/drawable/brand_base.xml for the faceted base and res/drawable/banner.xml for TV. res/drawable-v26/ticket.xml composes the two launcher layers. No raster logo.

## Starter film credits

Films and artwork © Blender Foundation / Blender Studio and credited creators. Streams are served by Wikimedia Commons. The app bundles the original project thumbnails listed in artwork.lock and crops them at display time. Source credits and individual licensing information are available below. See [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/) and [4.0](https://creativecommons.org/licenses/by/4.0/). No affiliation or endorsement.

- [Spring](https://studio.blender.org/projects/spring/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Spring_-_Blender_Open_Movie.webm)
- [Charge](https://studio.blender.org/projects/charge/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Charge_-_Blender_Open_Movie-full_movie.webm)
- [Sprite Fright](https://studio.blender.org/projects/sprite-fright/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Sprite_Fright_-_Blender_Open_Movie-full_movie.webm)
- [Coffee Run](https://studio.blender.org/projects/coffee-run/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Coffee_Run_-_Blender_Open_Movie-full_movie.webm)
- [Tears Of Steel](https://studio.blender.org/projects/tears-of-steel/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Tears_of_Steel_in_4k_-_Official_Blender_Foundation_release.webm)
- [Big Buck Bunny](https://studio.blender.org/projects/big-buck-bunny/) · [Film credits and license](https://commons.wikimedia.org/wiki/File:Big_Buck_Bunny_4K.webm)


## Additional film sources

Archive items are labelled public domain by uploaders. Availability and rights vary by region. Wikimedia files have individual credits and licenses at the linked pages. Thumbnails come from the same repositories.

- [Wing It!](https://commons.wikimedia.org/wiki/File:WING_IT%21_-_Blender_Open_Movie-full_movie.webm)
- [Glass Half](https://commons.wikimedia.org/wiki/File:Glass_Half_-_Blender_Open_Movie-full_movie.webm)
- [The Daily Dweebs](https://commons.wikimedia.org/wiki/File:The_Daily_Dweebs_-_Blender_Open_Movie-full_movie.webm)
- [Caminandes: Llama Drama](https://commons.wikimedia.org/wiki/File:Caminandes-_Llama_Drama_-_Short_Movie.ogv)
- [Caminandes: Gran Dillama](https://commons.wikimedia.org/wiki/File:Caminandes_-_Gran_Dillama_-_Blender_Foundation%27s_new_Open_Movie.webm)
- [Hero](https://commons.wikimedia.org/wiki/File:HERO_-_Blender_Open_Movie-full_movie.webm)
- [Cosmos Laundromat](https://commons.wikimedia.org/wiki/File:Cosmos_Laundromat_-_First_Cycle_-_Official_Blender_Foundation_release.webm)
- [Elephants Dream](https://commons.wikimedia.org/wiki/File:Elephants_Dream_%282006%29_1080p24.webm)
- [Singularity](https://commons.wikimedia.org/wiki/File:SINGULARITY_-_Blender_Open_Movie-full_movie.webm)
- [His Girl Friday](https://archive.org/details/HisGirlFriday)
- [The General](https://archive.org/details/TheGeneral1926)
- [The Rink](https://archive.org/details/CC_1916_12_04_TheRink)
- [The Adventurer](https://archive.org/details/CC_1917_10_22_TheAdventurer)
- [Steamboat Willie](https://archive.org/details/SteamboatWillie)