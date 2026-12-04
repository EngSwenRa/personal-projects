import SwiftUI

@main
struct RideSharingApp: App {
    var body: some Scene {
        WindowGroup {
            RootView()
        }
    }
}

// Four-tab root; uses the live service from the environment default.
struct RootView: View {
    // Remembers the last tab; also settable at launch with `-selectedTab rides`.
    @AppStorage("selectedTab") private var selectedTab = "riders"

    var body: some View {
        TabView(selection: $selectedTab) {
            RidersView()
                .tabItem { Label("Riders", systemImage: "person.2") }
                .tag("riders")
            DriversView()
                .tabItem { Label("Drivers", systemImage: "car") }
                .tag("drivers")
            RidesView()
                .tabItem { Label("Rides", systemImage: "road.lanes") }
                .tag("rides")
            SettingsView()
                .tabItem { Label("Settings", systemImage: "gearshape") }
                .tag("settings")
        }
    }
}

#Preview {
    RootView()
        .environment(\.rideService, PreviewService())
}
