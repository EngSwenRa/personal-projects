# Rides (iOS)

Native SwiftUI client (iOS 17+, MVVM with `@Observable`, async/await, no third-party packages) for the Java ride-sharing JSON server. Tabs: Riders, Drivers, Rides, Settings.

## Run
1. Start the server (`run-server.sh` in the repo root); it listens on http://localhost:8080.
2. `open ios/RideSharing.xcodeproj`, pick an iPhone simulator, press Run.

## Server address
Settings tab, stored in `UserDefaults` under `serverURL` (default `http://localhost:8080`). "Test connection" calls `/api/summary`.

## Plain HTTP / ATS
The server speaks plain HTTP. `Info.plist` sets `NSAppTransportSecurity > NSAllowsLocalNetworking = YES`, which permits HTTP only to localhost and local-network hosts. `NSAllowsArbitraryLoads` is not used. `NSLocalNetworkUsageDescription` explains the local-network permission prompt.

## Real iPhone
- Select your own Apple ID team under Signing & Capabilities (the project has no team).
- Set the server address to the Mac's IP, e.g. `http://192.168.1.20:8080`, with the phone and Mac on the same Wi-Fi.

## Notes
There is no endpoint to delete a single ride; rides are removed by deleting their driver or rider.
Every screen has a `#Preview` backed by `PreviewService`, so previews work without the server.
