# TFI Banisa · 0.8.5 test edition

Independent Java app for Android 8+ and Android TV. This project uses native Android views, Media3 ExoPlayer and a small Java search model. See [account service setup](backend/README.md). New registrations require the configured service. Existing local users can still unlock their profiles before migration.

## Changes in 0.5

Sign in with the previous password first when upgrading. If it fails the new rules the app requests a replacement after verification. Avatar → Change password verifies the current password. The avatar opens three editable profiles. Edit the name, choose one of 12 emoji avatars or select Pick photo. Choosing a picture commits the name and a local 256 px center crop. No profile picture is uploaded. Emoji rendering depends on the device.

Full movies are listed before shorts. Durations are based on source metadata and can differ from actual runtime. Apple TV and other OTT picks are curated title searches. They do not include subscriptions, protected media or a complete release feed. Use separate round quality, language, subtitle and speed controls. Quality choices depend on alternate streams supplied for that title. Speed ranges from 0.5× to 2×. Only tracks exposed by the Android player are listed. The last audio language with a known code is preferred for the active profile. Alternate dubs unavailable in the stream are not created.

Add-ons → Source filter defaults to Built-in only. This disables third-party manifest lookups, including previously configured providers. It does not classify the entire internet, check licensing, or block manually imported media. The user can enable manually installed add-ons for authorized sources.

## Unlock and browse

On first launch set up one local email ID and a unique 8–256 character password with uppercase, lowercase, a number and at least two ASCII punctuation symbols. Do not enter your email provider password. The address is a local identifier. There is no mailbox verification, cloud account, email recovery or cross-device sync. A per-install random salt and a PBKDF2-HMAC-SHA256 verifier are kept in app preferences. This gates the UI and does not encrypt files. The three profiles share the same login. Avatar → Lock and sign out ends the session. Returning after two minutes away from the app requires login. Playing in picture-in-picture still counts as visible. Clearing Android app data erases the login and library.

37 features of at least 60 minutes and 18 shorts have stream URLs. Swipe below the featured film for online catalogs, 25 curated language lists and year selection. Cinemeta and Kitsu show metadata, not video access. A compatible provider is needed for those titles. Saved catalog names are separate from playable bookmarks. Search uses the selected remote provider only after a tap. Internet Archive browsing filters for public-domain labels and MPEG4. The player checks the item's label and available MP4 before attempting playback. Labels are supplied by uploaders and do not establish rights in every country. The current archive search may return duplicates, incorrect labels and unavailable files.

Network services receive your IP, requests and any online search terms you send. Posters are fetched from the catalog image providers. Cloud authentication sends credentials to the configured HTTPS account service. Built-in feeds do not require installation. User-supplied add-ons remain separately removable. Cinemeta redirects are allowed to its catalog host. Titles and files may change or be unavailable in your region. This version is a test build.

## Run

Install the test APK or run `bash build.sh` from this folder on Linux with JDK 17, curl, sha256sum, zip, Android SDK platform 35 and Build Tools 35.0.0. Set ANDROID_HOME first. Without TFI_KEYSTORE the output is unsigned. For an update, supply the original private keystore path and TFI_STORE_PASS via the environment. The script checks the v0.5 certificate before releasing the signed file. Keep the previous installation and data intact.

## First five minutes

1. Tap Play now or long-press a library card to open the built-in player. Network access and compatible VP9/Opus playback are needed for Wikimedia streams. Internet Archive films use MP4. The older links to external searches were removed. No subscription catalog or subscription access is included.
2. Open the search icon for library search. Try "spring", "navvali", "mass fight" or "2019". Voice uses the system speech provider.
3. Tap a library card for save, similar titles and progress controls. The profile avatar opens the profile switcher and sign-out menu. Media is shared, progress and favorites are separate.
4. Use + to choose a file, add a direct HTTPS stream or import a catalog. My media lists imports. Use an H.264/AAC MP4 for a compatibility check.
5. On TV use the D-pad to navigate, OK to select or pause and left/right for ten-second seeks. Touch the playing video for controls. Home requests picture-in-picture on supported devices.

## Catalog format

Import a UTF-8 JSON file with at most 500 entries and 512000 bytes. Each import replaces the previous JSON catalog. Local files and individually added streams stay. Replace these example URLs with your own authorized endpoints.

```json
[{"title":"My short film","year":2026,"tags":"Telugu comedy family","url":"https://example.org/my-film.mp4","subtitle":"https://example.org/my-film.vtt"}]
```

Title and URL are required. SRT and WebVTT text sidecars are optional. Use direct URLs, no DRM, cookies, passwords or secret tokens. URLs are stored in app preferences on the device. Only import trusted files. The player connects to the media and subtitle hosts when you play. Clear all removes local data for all profiles. Remove app permissions through Android to revoke persistent file access.

## How ranking works

Scout trains a six-class multinomial naive Bayes classifier at startup from a small hand-authored vocabulary. Exact and partial matches, one-edit title matches, actor, year and mood signals contribute to ranking. For you sums binary cosine similarity against up to 16 saved or unfinished items in catalog order. Similarity uses tags and can be weak with sparse metadata. This is a small offline model with no LLM, automatic translation or remote web crawler. Typing filters the local catalog. Online queries are only sent when you choose an online action.

## Verification checklist

Run ScoutTest, CatalogTest, LoginTest, FeedTest and ProtocolTest with assertions enabled. FeedTest and ProtocolTest need org.json on a desktop JVM. On both device types check cold launch, focus after scrolling, text and voice search, cancellation, offline behavior, adding media, subtitle rendering, background and resume, profile isolation and malformed imports. Verify a bad URL produces a message. Test with a known authorized video before distributing. This is a test build with no device certification.

## Add-ons

Open Add-ons → TFI trailers → Blender Foundation → Sintel → Find streams → resolution. This is a remote example with three MP4 encodes of the trailer hosted by the Blender Foundation. No video is redistributed here. Internet access is required. Long-press a stream to keep the URL for library search and resume. Temporary links can expire.

Alternatively paste a trusted HTTPS URL ending in /manifest.json. Installed providers are shared across local profiles. Select a provider to refresh its catalogs or remove it. Removing a provider leaves manually saved streams intact. Clearing imported data resets the entire app including providers.

This independent client supports a subset of the [Stremio HTTP protocol](https://github.com/Stremio/stremio-addon-sdk/blob/master/docs/protocol.md). It reads movie and series catalogs, episode IDs from series metadata returned by the catalog provider, and direct HTTPS stream URLs from a provider you select. Only the first page is requested. Max 80 catalogs, 300 rows per response, 2 MB JSON. It skips unsupported sources. No external provider code, private headers, torrents, license acquisition, subscription bypass, redirects on JSON endpoints, or full compatibility with other apps. Online search is available for built-in catalogs. Only install providers you trust and use media you have rights to access. Providers receive your IP and requested content IDs. Avoid credentials in URLs.

ProtocolTest requires org.json on the desktop JVM, tested with org.json:json:20240303. Run with assertions from the project root. The Android runtime supplies org.json on devices.

## Brand artwork

The launcher layers and TV banner are solid black.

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

## Feature sources added in 0.5

Internet Archive item pages provide attribution, metadata and uploader license labels. Durations are rounded to minutes. Artwork uses the item thumbnail.

- [Sita Sings the Blues](https://archive.org/details/Sita_Sings_the_Blues) · 82 min
- [Jungle Book](https://archive.org/details/JungleBook) · 105 min
- [Gulliver's Travels](https://archive.org/details/gullivers_travels1939) · 73 min
- [Scarlet Street](https://archive.org/details/ScarletStreet) · 101 min
- [My Favorite Brunette](https://archive.org/details/my_favorite_brunette) · 87 min
- [Royal Wedding](https://archive.org/details/royal_wedding) · 92 min
- [The Stranger](https://archive.org/details/TheStranger_0) · 91 min
- [The Phantom of the Opera](https://archive.org/details/ThePhantomoftheOpera) · 106 min
- [Dressed To Kill](https://archive.org/details/dressed_to_kill) · 72 min
- [The Lost World](https://archive.org/details/lost_world) · 68 min
- [Killers From Space](https://archive.org/details/Killers_from_space) · 71 min
- [Impact](https://archive.org/details/impact) · 110 min
- [As You Like It](https://archive.org/details/AsYouLikeIt1936) · 96 min
- [Abraham Lincoln](https://archive.org/details/abraham_lincoln) · 85 min
- [Voyage to the Planet of Prehistoric Women](https://archive.org/details/VoyagetothePlanetofPrehistoricWomen) · 80 min
- [McLintock!](https://archive.org/details/mclintok_widescreen) · 127 min
- [Tarzan's Revenge](https://archive.org/details/tarzans_revenge) · 70 min
- [20,000 Leagues Under the Sea](https://archive.org/details/20000LeaguesUndertheSea) · 99 min
- [House on Haunted Hill](https://archive.org/details/house_on_haunted_hill_ipod) · 75 min
- [The Pied Piper of Hamelin](https://archive.org/details/The_Pied_Piper_of_Hamelin) · 87 min
- [Suddenly](https://archive.org/details/suddenly) · 76 min
- [The Flying Deuces](https://archive.org/details/TheFlyingDeuces) · 68 min
- [Meet John Doe](https://archive.org/details/meet_john_doe) · 123 min
- [The Little Princess](https://archive.org/details/little_princess) · 93 min
- [Horror Express](https://archive.org/details/Horror_Express) · 88 min
- [Cosmos: War of the Planets](https://archive.org/details/Cosmos_War_of_the_Planets) · 89 min
- [Cyrano De Bergerac](https://archive.org/details/Cyrano_DeBergerac) · 113 min
- [Carnival of Souls](https://archive.org/details/CarnivalofSouls) · 83 min
- [Battleship Potemkin](https://archive.org/details/BattleshipPotemkin) · 73 min
- [Sherlock Holmes and the Secret Weapon](https://archive.org/details/secret_weapon) · 69 min
## Separate preview

Use TFI_PREVIEW=1 with bash build.sh to generate app.tfibanisa.preview. The preview certificate is pinned separately. A fresh preview with no server offers guest playback only. Anyone using the preview can access its local history and profiles. It does not import the main app's data or register an account. Keep the main app installed.

## Preview 0.6.1

Tap video to show the playback panel. Use the center control to play or pause. The two smaller circles skip ten seconds. The top row offers quality, audio, subtitles and speed. On a remote use Up to focus that row, Left and Right to navigate, and Down to return to playback. Track choices depend on the current stream.

Apple TV is the first home catalog shortcut. Enter Apple TV or Apple TV+ in search and submit to open the selection. These titles are curated. Playback requires a compatible provider.

Choose the original picture again to recrop older profile thumbnails. New pictures are rotated according to embedded orientation and cropped around a detected face on the device, with a centered fallback.

## Preview 0.6.2

Tap the video or press Up on TV. Quality lists the supported tracks in HLS and DASH streams. Auto follows bandwidth and buffer conditions for adaptive streams. Single MP4 files cannot add encodes. For 15 Wikimedia shorts, Auto checks estimated bandwidth after playback begins and switches between separately hosted files. A brief reload can occur. A manual choice suspends switching. Quality availability can change.

Use Sintel to try multiple resolutions and text captions. Angel One is a short multilingual DASH test. Both are Google Shaka demo streams. Audio lists supported tracks, including a single original track if present. The subtitle menu lists embedded tracks and can open a local UTF-8 .srt or .vtt file for the current playback session. The overlay renders text, not bitmap subtitles. Only the first compatible sidecar from a provider is loaded.

Build dependencies are pinned in player.lock. Install unzip as well as the Android tools above. See PLAYER-LICENSE.txt for the player library license.

## Preview 0.6.3

Home → Multi-audio → Big Buck Bunny starts the complete short. The first playback defaults to Telugu narration. Choose Audio to switch tracks without changing the playback position. The animation is largely wordless. Three synthetic descriptions are mixed over the original soundtrack, with the original also available. Video requires a network connection. Attribution and licensing are in narration/credits.txt. Building requires Python 3, FFmpeg and eSpeak NG with te, hi and en-us voices.

Home → O.M. Operation Mole or search for Operation Mole to select a source. The title uses IMDb ID tt34515768. No protected video is bundled. Only installed, enabled providers that supply compatible streams can play a title. You can also choose an accessible local video file. The link is remembered per profile when Android grants persistent read access.

## Preview 0.6.4

Home keeps playback controls on the featured film. Continue watching shows elapsed progress on cards with known durations. Swipe Spotlight for Big Buck Bunny, O.M., Sintel and Angel One. Tap a library card for details or hold for instant playback. Phone sheets open from the bottom. TV panels open on the right.

Search All runs only after submitting a query. It checks the library, Cinemeta movie and series catalogs, Kitsu and search-capable catalogs from enabled add-ons. Internet Archive still has a separate search. Each online catalog shows up to 12 matches. Search terms go to the enabled search providers. Local library data is not uploaded.

Find streams sends the content ID to enabled stream providers in parallel. Results show the provider and destination host. Identical URLs are listed once, with up to 40 options per provider. Tap to play or hold to save the URL. Links may expire. For series choose a season, then an episode. Built-in only remains the default. Enable custom sources only for trusted providers. A catalog match does not guarantee a stream.

## Preview 0.6.5

Choose Check sources on an OTT movie or select an episode. The app checks linked files, the library and enabled compatible stream providers. A catalog entry only supplies metadata. Provider availability and playable video rights are separate. No provider is enabled automatically. A third-party manifest requires explicit consent if the built-in filter is active.

Use Link a video file to remember a device file per profile. Unlink keeps the original file. Imported catalog rows may specify an optional imdbId such as tt34515768 for O.M. Operation Mole. Exact IDs take precedence over title matching. Where IDs are absent the app compares normalized titles and checks years when both are known. Matching links still depend on the source being accessible. Run SourceMatchTest with assertions enabled and org.json on the desktop classpath.

## Preview 0.6.6

Typing at least three characters in Search now requests movie matches from Cinemeta after a half-second pause. While typing, only that movie catalog is queried online. Search All still requires submission for additional catalogs and enabled custom providers. A failed lookup and a successful empty lookup show different messages. ENE Repeat (2026, tt37501891) has a local catalog entry for offline discovery. This entry does not include Netflix playback.

The first Home row contains full Telugu films hosted on Wikimedia Commons. The poster thumbnails are included locally. Video playback uses the 240p or 480p WebM streams. See the source pages for credits and rights information.

- [Bhoo Kailas (1940)](https://commons.wikimedia.org/wiki/File:Bhoo_Kailas_%281940%29.webm)
- [Jayasimha (1955)](https://commons.wikimedia.org/wiki/File:Jayasimha_%281955%29.webm)
- [Kanyasulkam (1955)](https://commons.wikimedia.org/wiki/File:Kanyasulkam_%281955%29.webm)
- [Missamma Full Length Telugu Movie -- N. T. Rama Rao, A. Nageswara Rao, Jamuna, Savitri](https://commons.wikimedia.org/wiki/File:Missamma_Full_Length_Telugu_Movie_--_N._T._Rama_Rao%2C_A._Nageswara_Rao%2C_Jamuna%2C_Savitri.webm)
- [Swarga Seema (1945)](https://commons.wikimedia.org/wiki/File:Swarga_Seema_%281945%29.webm)

## Platform browsing and add-ons

On Home, scroll across the platform buttons or enter a platform name in search. The bundled directory in platforms.txt contains curated picks with Cinemeta title identifiers. These lists are incomplete and do not verify a subscription, regional availability or streaming rights. Watch free lists direct video entries from the existing library. Each requires connectivity and an available host.

New episodes groups the global web schedule by show for a selected date. Schedule data from [TVmaze](https://www.tvmaze.com/) via its [API](https://www.tvmaze.com/api) is shared under [CC BY-SA](https://creativecommons.org/licenses/by-sa/4.0/). A schedule entry does not guarantee availability in India.

Use the add-on manager to refresh a manifest or disable a provider. Enable only trusted providers authorized to serve your content. Providers can receive your IP and requested title identifiers. Catalog-only providers cannot supply video. Compatible stream providers are filtered by advertised content type and identifier prefix.

## Playback recovery in Preview 0.8

Check sources combines direct HTTPS results from enabled compatible add-ons as they arrive. For movie IDs with a year it also searches Internet Archive by title, checks the year and public-domain metadata, and selects an MP4 from each matching record. This lookup sends the film title to Archive. The player uses results received before playback starts. On a playback error it tries the next untried URL at the previous timestamp, with the new source's captions. Cuts may differ. Device files and single streams without alternatives have no fallback.

To check on phone or TV, open Watch free and choose The General (1926). Its source menu includes two alternate Archive versions. Test by switching sources, checking resume, and simulating a failed source on a test network. The unit tests cover URL selection and metadata filtering only.

### One-tap playback in 0.8.1

Tap a movie to resume or play a linked file, a library match, or the first compatible stream. With no match, the app reports availability without requesting an add-on. Back cancels a pending lookup. Long-press a library card for details, or a platform movie for its saved-title and manual source options. Series still open episode navigation.

### Availability in 0.8.2

Only linked movies filters platform picks to local library matches and explicitly linked files. This filter does not probe network availability. Catalog entries still check enabled providers on tap. If no stream resolves, choose a file you have permission to play or browse the separate Watch free library. An unreachable provider offers a retry.

### Independent cinema in 0.8.3

Streams are served by Internet Archive. Long-press a card for credits. These listings use the rights information supplied on each item page.

- [Untitled](https://archive.org/details/untitled_ftheodoreelliott) (2025), f. theodore elliott, [license or rights statement](https://creativecommons.org/licenses/by/4.0/)
- [Two Distant Figures, Walking, In A High Wind](https://archive.org/details/two-distant-figures) (2023), f. theodore elliott, [license or rights statement](https://creativecommons.org/licenses/by-sa/4.0/)
- [The Tower (1st August 1966)](https://archive.org/details/the-tower-1st-august-1966) (2023), f. theodore elliott, [license or rights statement](https://creativecommons.org/licenses/by-sa/4.0/)
- [Sky in 2165](https://archive.org/details/sky-in-2165-2020) (2020), Celestial Film Productions, [license or rights statement](https://creativecommons.org/publicdomain/mark/1.0/)
- [The Animals](https://archive.org/details/the-animals-hd-720-hd) (2016), Kerstin Cmelka & Mario Mentrup, [license or rights statement](https://creativecommons.org/licenses/by-nd/4.0/)
- [The Limestone Surveyors](https://archive.org/details/the-limestone-surveyors) (2024), f. theodore elliott, [license or rights statement](https://creativecommons.org/licenses/by-sa/4.0/)

### Playback check (0.8.4)

On a signed-in phone or TV, open Add-ons and select Playback check. This uses mobile data or Wi-Fi. An intentionally absent local test asset triggers the normal error handler. The player tries Missamma at 480p and then 240p if needed. Leave the controls alone during the check. The local result requires a rendered frame, an audio format and playback reaching three seconds on a backup. It cannot measure speaker output. A 45-second timeout is inconclusive. This test does not write movie progress or send a report.

Normal playback also tries an unused backup after 18 seconds of uninterrupted buffering when play is requested. A single source cannot fail over.

### Full HD in 0.8.5

The Home shortcut starts Two Distant Figures at 1080p with a 480p backup. Add-ons → 1080p playback check uses only the 1080p URL and reports the rendered source dimensions after the playback clock reaches five seconds with an audio track. This checks video playback, not the panel's native resolution. It uses data and does not update watch progress.
