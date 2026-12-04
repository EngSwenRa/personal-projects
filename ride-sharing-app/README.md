# CSC 212 Ride-Sharing System: User Interface

A copy of the Phase 1 Java ride-sharing system (linked lists) with a web page and an iOS app on top of it.

- `src/`, `*.csv`: the Phase 1 code and data. **Do not edit `src/`**: it is the graded Phase 1 submission.
- `server/`: a JDK-only JSON API server that wraps `RideSharingSystem` ([server/README.md](server/README.md)).
- `web/`: the web page ([web/README.md](web/README.md)).
- `ios/`: the SwiftUI iPhone app ([ios/README.md](ios/README.md)).

The original Phase 1 repository is `csc212-ride-sharing-system`.

## User interface

Both programs use the same backend, so start the server first.

### 1. Start the server

Needs JDK 21 or newer. From the repo root:

```bash
./run-server.sh
```

It compiles `src/` and `server/src/`, loads the three CSV files (100 riders, 30 drivers, 40 rides)
and listens on port 8080. Changes are kept in memory only and are lost when it stops (Ctrl+C).

### 2. Open the web page

Go to <http://localhost:8080>. It has tabs for Riders, Drivers and Rides, with search, add forms,
delete with confirmation, light and dark mode, and a phone layout.

### 3. Run the iOS app

Needs Xcode 16 or newer (built and tested with Xcode 26.1, iOS 26.1 simulator; deployment target iOS 17).

```bash
open ios/RideSharing.xcodeproj
```

Pick an iPhone simulator and press Run. The app talks to `http://localhost:8080` by default.
On a real iPhone, open the **Settings** tab and enter your Mac's IP address (for example
`http://192.168.1.20:8080`), with both devices on the same Wi-Fi. Running on a real device also
needs your own Apple ID team under Signing & Capabilities.

From the command line (if `xcode-select` points to Command Line Tools, keep the `DEVELOPER_DIR=` prefix):

```bash
DEVELOPER_DIR=/Applications/Xcode.app/Contents/Developer xcodebuild -project ios/RideSharing.xcodeproj -scheme RideSharing -destination 'platform=iOS Simulator,name=iPhone 17' -derivedDataPath ios/build build
```

Screenshots of the app running against the server are in [docs/screenshots](docs/screenshots).

### Note

The Phase 1 system has no operation to delete a single ride. Rides are removed by deleting their
driver (all their rides) or rider (their private rides; they leave shared rides), as in `src/`.
