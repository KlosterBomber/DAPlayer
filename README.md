# DAPlayer
![Start](docs/screenshots/start.png)

DAPlayer is a JavaFX-based desktop audio player for playing and managing
WAV, MP3, FLAC, OGG, Opus, M4A/AAC, AIFF, WMA, APE, WavPack and Musepack files as well
as internet radio. A built-in music library keeps track of all songs in your
music folders and makes them searchable, and a radio with its own station list
shows what is playing right now.

The project is developed as a native desktop application and is intended
to run locally without SaaS dependencies.

The entire player interface is drawn by hand on JavaFX canvases in the style
of a hi-fi component; no standard JavaFX controls are used inside the player.

## Version

Current version: **0.6.0**

## Screenshots

| Playlist | Track information |
|---|---|
| ![Playlist](docs/screenshots/playlist.png) | ![Track information](docs/screenshots/trackinfo.png) |

| Radio | Radio stations |
|---|---|
| ![Radio](docs/screenshots/radio.png) | ![Radio stations](docs/screenshots/radio-stations.png) |

| Music library | Color settings |
|---|---|
| ![Music library](docs/screenshots/library.png) | ![Color settings](docs/screenshots/color-settings.png) |

| Visuals | Equalizer |
|---|---|
| ![Visuals](docs/screenshots/visuals.png) | ![Equalizer](docs/screenshots/equalizer.png) |

## Download & Installation

Ready-to-use Windows versions are available on the
[Releases](../../releases) page. Java does not need to be installed.

- **Installer** (`DAPlayer-x.y.z.msi`): installs DAPlayer with a start menu
  entry and an optional desktop shortcut. Uninstall via
  *Settings → Apps*. Newer versions update an existing installation.
- **Portable** (`DAPlayer-x.y.z-portable.zip`): unpack anywhere and start
  `DAPlayer.exe`. No installation or administrator rights required.

Settings, playlists, radio stations and the music library are stored in
`%APPDATA%\emgeem\DAPlayer` and are kept when DAPlayer is updated or
uninstalled.

> **Note:** The installer is not digitally signed. On first start, Windows
> SmartScreen may show "Windows protected your PC". Click
> **More info → Run anyway** to continue.

## Features

### Audio Playback

- WAV playback (8/16/24/32 bit integer, 32/64 bit float, WAVE_FORMAT_EXTENSIBLE)
- MP3 playback
- FLAC, OGG/Vorbis, Opus, M4A/AAC, AIFF, WMA, APE, WavPack playback (FFmpeg)
- Network streams / internet radio (http, https, …)
- Multichannel files are downmixed to stereo
- Play / Pause / Resume
- Stop
- Automatic transition to the next track
- Automatic stop at the end of the playlist
- Volume control
- Mute functionality
- Audio output device selection
- Shuffle playback mode
- Repeat playback mode

### Music Library

- LIBRARY display with three columns: **ARTISTS | ALBUMS | TITLES**
- Albums with year, tracks with track number and duration
- Library folders are managed in the **FOLDERS** view (add / remove);
  unreachable folders are marked **OFFLINE**
- **RESCAN** runs in the background with progress display and can be cancelled
- Incremental scan: only new or changed files are read again
- Offline protection: tracks on disconnected drives are not removed
- Search field (**CTRL+F**): all words of the query must match, results are
  shown as `Artist - Title [Album]`
- **ADD TO PLAYLIST** adds the selected track, the whole album or all search
  results; double-click / ENTER adds a single track
- Compilations are detected automatically and grouped under **VARIOUS ARTISTS**;
  they also appear under every artist on them
- Consistent artist names (most frequent spelling, album artist preferred)
- Tracks without album tag are grouped by folder name
- Sorting according to German collation rules

### Radio

- RADIO display with a large station name band and the information the
  station sends: **NOW PLAYING**, genre, bitrate and station info
- Station logos are looked up automatically in the
  [Radio Browser](https://www.radio-browser.info/) directory and stored
  locally; without a logo the DAPlayer icon is shown
- **STATIONS** view: add, rename and remove stations; duplicate addresses are
  rejected
- A station without a name takes the name the station sends
- While something is playing, a click in STATIONS switches the station
  immediately; when stopped, a click only selects and PLAY starts it
- UP / DOWN, NEXT / PREV switch stations like a tuner dial
- PAUSE on a live stream stops it; PLAY reconnects without delay

### Playlist

- File chooser
- Folder-based file selection (recursive, sorted, loaded in the background)
- Drag & drop of files, folders, playlists and URLs
- Double-click / ENTER plays a track, REMOVE / DELETE removes it
- Save and load playlists (`.daplist`, `.m3u`, `.m3u8`)
- The last session's playlist is restored on start
- Playlist management
- Track selection
- Track navigation
- Automatic next-track playback
- Shuffle playback
- Repeat playback

### Track Information

- Opened with the **TRACKINFO** button in the playlist or the key `I`;
  **PLAYLIST** returns to the list
- Track metadata display
- Album artwork display
- Track list
- Track information display
- Current playback position
- Total track duration

### Playback Progress

- Visual playback progress bar
- Mouse-based seeking
- WAV seeking
- MP3 seeking
- WMA seeking

### Keyboard Controls

| Key | Action |
|---|---|
| SPACE | Play / Pause |
| S | Stop |
| N / PAGE DOWN | Next track |
| B / PAGE UP | Previous track (restarts the track after 3 s) |
| LEFT / RIGHT | Seek -5 / +5 s (with SHIFT: 30 s); in LIBRARY: switch column |
| + / - | Volume |
| UP / DOWN | Volume (in PLAYLIST and LIBRARY: move selection; in RADIO: switch station) |
| ENTER | Play selected track (PLAYLIST) / add to playlist (LIBRARY) / play station (RADIO) |
| DELETE | Remove selected track (PLAYLIST) / folder (LIBRARY / FOLDERS) / station (RADIO / STATIONS) |
| ESC | Clear search / leave FOLDERS (LIBRARY) / leave STATIONS (RADIO) |
| M | Mute |
| H / R | Shuffle / Repeat |
| 1 – 6 | Playback / Radio / Library / Settings / Visuals / Equalizer |
| I | Track information |
| CTRL+F | Search in the library (LIBRARY) |
| CTRL+O / CTRL+SHIFT+O | Add files / add folder |
| CTRL+L | Add radio station |
| CTRL+S / CTRL+Q | Save playlist / quit |

While the library search field has the focus, all keys are used for typing.
Media keys (play, stop, next, previous, mute, volume) are supported as well.
The list is also shown under SETTINGS / KEY CONTROLS.

### Equalizer

DAPlayer includes a real-time 10-band graphic equalizer.
RESET sets all bands to 0 dB, a double-click resets a single band.

Available frequency bands:

- 31 Hz
- 62 Hz
- 125 Hz
- 250 Hz
- 500 Hz
- 1 kHz
- 2 kHz
- 4 kHz
- 8 kHz
- 16 kHz

Gain range:

- -12 dB to +12 dB

Equalizer settings are stored persistently using Java Preferences.

### Audio Visualizations

DAPlayer includes a dedicated Visuals display with four visualization modes:

- Spectrum
- Waveform
- VU-Meter
- Vectorscope

The visualization system receives real-time audio data from the audio engine.

The VU-Meter uses separate left and right channel peak and RMS values.

The Vectorscope uses separate left and right channel sample data for
stereo visualization.

DAPlayer also supports an RGB visualization mode.

### User Interface

The player uses a custom JavaFX interface with:

- Custom player background
- Custom volume knob
- Playback control buttons
- Menu buttons
- Off and navigation buttons
- Start display
- Track list display
- Track information display
- Music library display
- Radio display
- Settings display
- Equalizer display
- Visuals display
- Custom accent colors
- Playback state indication

The playback controls provide visual feedback for:

- PLAYING
- PAUSED
- STOPPED

## Settings

Settings are stored in

- Windows: `%APPDATA%\emgeem\DAPlayer`
- macOS: `~/Library/Application Support/emgeem/DAPlayer`
- Linux: `~/.config/emgeem/DAPlayer`

and via Java Preferences (volume, shuffle, repeat, accent color, equalizer).

### Music Library

The library (folders and track data) is stored as `library.json` in the
settings directory. It is saved atomically via a temporary file; if the file
is damaged, it is kept as `library.json.broken` and an empty library is used.

### Radio

The station list is stored as `stations.json` in the settings directory, saved
the same way as the library. Station logos are kept in the `logos` folder next
to it; each station is looked up only once.

### Audio Device

DAPlayer allows the user to select the audio output device. Changing the
device during playback continues the current track at the same position.
If no device is available, the system default device is used.

### Accent Colors

The accent color can be changed through the Settings display.

The selected accent color is stored persistently.

### Equalizer

Equalizer settings are stored persistently and restored when DAPlayer
is started again.

## Supported Audio Formats

Currently supported:

- WAV
- MP3
- FLAC
- OGG / Vorbis, Opus
- M4A / AAC
- AIFF
- WMA
- APE, WavPack
- Musepack
- Network streams (http, https)

### FFmpeg formats

WMA, FLAC, OGG, Opus, M4A/AAC, AIFF, APE, WavPack, Musepack and network streams are
decoded by `FfmpegDecoder` using FFmpeg through JavaCPP. Any sample format is
converted to 16-bit PCM with libswresample.

Supported functionality includes:

- Audio decoding
- Metadata reading
- Track duration
- Playback
- Seeking
- Pause / Resume
- Automatic track transition

## Technologies

DAPlayer is built using:

- Java 24
- JavaFX 24.0.2
- Maven
- JAudioTagger 3.0.1
- JLayer 1.0.1
- FFmpeg 8.1.2 via JavaCPP
- Gson 2.11.0
- Java `HttpClient` and the [Radio Browser](https://www.radio-browser.info/) API (station logos)
- jpackage / WiX Toolset 3.14 (standalone version and Windows installer)

## Project Structure

```text
src/main/java/de/emgeem/daplayer/
├── Main, Launcher
├── audio/        AudioDeviceManager, AudioEngine, Equalizer, EqualizerSettings,
│                 PlayerController, VisualizationData, VisualizationListener
├── decoder/      AudioDecoder, DecoderManager, WavDecoder, Mp3Decoder,
│                 FfmpegDecoder, TagReader
├── library/      LibraryStore, LibraryScanner, MediaLibrary
├── model/        Playlist, Track, LibraryEntry, RadioStation, StreamInfo
├── playlist/     PlaylistManager
├── radio/        StationStore, RadioStations, LogoFinder
├── util/         AppPaths
└── ui/           DAPlayerView, KeyBindings
    ├── background/  PlayerPanel, PlayerViewBackground
    ├── control/     MenuButton, OffButton, PlayModeButton, RoundControlButton, VolumeKnob
    ├── painter/     UiColors
    └── display/     PlayerDisplay, StartDisplay, TrackListDisplay, TrackInfoDisplay,
                     LibraryDisplay, RadioDisplay, SettingsDisplay, AudioDeviceSettings,
                     AccentColorSettings, KeyControlsSettings, EqualizerDisplay,
                     VisualsDisplay, ArtworkManager
        └── visual/  SpectrumVisualization, WaveformVisualization, VuVisualization, VectorScope
```

Resources such as fonts and application icons are located under:

```text
src/main/resources/
```

Screenshots for this README are located under:

```text
docs/screenshots/
```

## Prerequisites

- Java JDK 24 or higher (JavaFX 24 requires at least Java 22)
- Maven 3.9.x or higher
- Optional, for the Windows installer: WiX Toolset 3.14

DAPlayer uses JLayer 1.0.1 for MP3 playback.
Since this version is not normally obtained via Maven Central, the
required JAR file is located in the `lib/` directory.

## Development Setup

Clone or download the repository.

Then, install JLayer 1.0.1 into the local Maven repository:

```bash
mvn install:install-file "-Dfile=lib/jlayer-1.0.1.jar" "-DgroupId=javazoom" "-DartifactId=jlayer" "-Dversion=1.0.1" "-Dpackaging=jar"
```

All other dependencies (JavaFX, JAudioTagger, FFmpeg, Gson) are downloaded
automatically by Maven.

## Building

The project uses Maven.

To compile the project:

```bash
mvn clean package
```

To start the application using the JavaFX Maven plugin:

```bash
mvn javafx:run
```

To create the standalone version and the Windows installer:

```powershell
.\build-app.ps1
```

This builds the app image in `target\dist\DAPlayer` and the installer in
`target\installer`. Creating the installer requires the
[WiX Toolset 3.14](https://github.com/wixtoolset/wix3/releases) with its
`bin` folder on the `PATH`.

## Getting Started with the Library

1. Open **LIBRARY** (menu button or key `3`)
2. Click **FOLDERS**, then **ADD FOLDER** and choose your music folder
3. The scan starts automatically; the progress is shown in the status line
4. Click **BACK** (or press ESC) and browse by artist and album,
   or search with **CTRL+F**

## Getting Started with the Radio

1. Open **RADIO** (menu button or key `2`)
2. Click **STATIONS**, then **ADD STATION** and enter the stream address
   (http/https); the name is optional
3. Double-click the station to play it; the RADIO view shows what is playing
4. The station logo appears after a few seconds if Radio Browser knows it

Tip: many stations list direct stream addresses on their website, often under
"Webradio" or "Stream URLs".

## Current Development Status

Version **0.6.0** currently provides:

- WAV, MP3, FLAC, OGG, Opus, M4A, AIFF, WMA, APE, WavPack, Musepack playback
- Internet radio with station list, now playing information and station logos
- Music library with folder management, background scan, search and
  compilation support
- Windows installer and portable version with bundled Java runtime
- Keyboard controls and drag & drop
- Playlist handling (M3U, session restore)
- Track navigation
- Automatic next-track playback
- Automatic playlist stop
- Shuffle playback
- Repeat playback
- Volume control
- Mute functionality
- Audio device selection
- Track information
- Album artwork
- Playback progress
- WAV seeking
- MP3 seeking
- WMA seeking
- Audio equalizer
- Persistent equalizer settings
- Spectrum visualization
- Waveform visualization
- VU-Meter visualization
- Vectorscope visualization
- RGB visualization mode
- Audio device settings
- Accent color settings
- Playback state indication

The project is still under active development. Architecture, user interface and playback functionality may change in future versions.

## Planned Development

Possible future development includes:

- Exception list for artist name capitalization (e.g. ABBA, AC/DC)
- Configurable key bindings
- Further expansion of the player functionality
- Further expansion of the user interface

## License

DAPlayer is released under the [MIT License](LICENSE).

Third-party components keep their own licenses:

- JLayer 1.0.1 (`lib/`): GNU Lesser General Public License (LGPL)
- Fonts (`src/main/resources/fonts/`), all under the SIL Open Font License 1.1:
  - Exo 2
  - JetBrains Mono
  - Saira Stencil
- Maven dependencies (JavaFX, JAudioTagger, FFmpeg via JavaCPP, Gson):
  see their respective projects

## Credits

Station logos are provided by the community directory
[Radio Browser](https://www.radio-browser.info/). The logos remain the
property of the respective radio stations.