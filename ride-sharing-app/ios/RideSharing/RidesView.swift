import SwiftUI

enum RideSearchMode: String, CaseIterable, Identifiable {
    case all = "All", pickup = "Pickup location", rider = "Rider name", participants = "Shared participants"
    var id: String { rawValue }
}

// MARK: - View model

@MainActor @Observable
final class RidesViewModel {
    var rides: [Ride] = []
    var participants: [Rider] = []
    var state: LoadState = .idle
    var searchText = ""
    var mode: RideSearchMode = .all

    let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    // In All mode the text filters locally.
    var visibleRides: [Ride] {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        guard mode == .all, !text.isEmpty else { return rides }
        return rides.filter {
            $0.pickupLocation.localizedCaseInsensitiveContains(text)
                || $0.dropoffLocation.localizedCaseInsensitiveContains(text)
                || $0.driver.name.localizedCaseInsensitiveContains(text)
                || $0.riders.contains { $0.name.localizedCaseInsensitiveContains(text) }
        }
    }

    var isEmpty: Bool {
        mode == .participants ? participants.isEmpty : visibleRides.isEmpty
    }

    func load() async {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        if isEmpty { state = .loading }
        do {
            switch mode {
            case .all:
                rides = try await service.rides(query: .all)
            case .pickup:
                rides = try await service.rides(query: text.isEmpty ? .all : .pickup(text))
            case .rider:
                rides = try await service.rides(query: text.isEmpty ? .all : .rider(text))
            case .participants:
                participants = text.isEmpty ? [] : try await service.participants(pickup: text)
            }
            state = .loaded
        } catch is CancellationError {
            return
        } catch {
            state = .failed(error.localizedDescription)
        }
    }
}

// MARK: - Views

struct RidesView: View {
    @Environment(\.rideService) private var service

    var body: some View {
        RidesScreen(service: service)
    }
}

private struct RideRow: View {
    let ride: Ride

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack {
                RideBadge(kind: ride.type)
                Spacer()
                Text("Ride #\(ride.rideId)").font(.caption).foregroundStyle(.secondary)
            }
            Label("\(ride.pickupLocation), \(ride.pickupTime)", systemImage: "arrow.up.circle")
            Label("\(ride.dropoffLocation), \(ride.dropoffTime)", systemImage: "arrow.down.circle")
            Label("Driver: \(ride.driver.name)", systemImage: "car")
                .foregroundStyle(.secondary)
            Label(ride.riders.map(\.name).joined(separator: ", "), systemImage: "person.2")
                .foregroundStyle(.secondary)
        }
        .font(.subheadline)
        .padding(.vertical, 2)
    }
}

private struct RidesScreen: View {
    @State private var model: RidesViewModel
    @State private var showingAdd = false

    init(service: any RideService) {
        _model = State(initialValue: RidesViewModel(service: service))
    }

    var body: some View {
        NavigationStack {
            List {
                if model.mode == .participants {
                    ForEach(model.participants) { RiderRow(rider: $0) }
                    if model.participants.isEmpty, model.state == .loaded {
                        Text("Type a pickup location and press search to list riders on shared rides from there.")
                            .font(.footnote).foregroundStyle(.secondary)
                    }
                    if !model.participants.isEmpty {
                        Section {} footer: { Text("\(model.participants.count) participants") }
                    }
                } else {
                    ForEach(model.visibleRides) { RideRow(ride: $0) }
                    if case .failed(let message) = model.state, !model.rides.isEmpty {
                        ErrorBanner(message: message)
                    }
                    Section {} footer: {
                        VStack(alignment: .leading, spacing: 4) {
                            if !model.visibleRides.isEmpty {
                                Text("\(model.visibleRides.count) ride\(model.visibleRides.count == 1 ? "" : "s")")
                            }
                            Text("Rides can't be deleted one by one. Delete their driver or rider to remove them.")
                        }
                    }
                }
            }
            .loadStateOverlay(model.state, isEmpty: model.isEmpty,
                              emptyTitle: model.mode == .participants ? "No Participants" : "No Rides",
                              emptyIcon: "road.lanes") {
                Task { await model.load() }
            }
            .navigationTitle("Rides")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button("Add Ride", systemImage: "plus") { showingAdd = true }
                }
            }
            .searchable(text: $model.searchText, prompt: "Search rides")
            .searchScopes($model.mode) {
                ForEach(RideSearchMode.allCases) { Text($0.rawValue).tag($0) }
            }
            .onSubmit(of: .search) { Task { await model.load() } }
            .onChange(of: model.mode) { Task { await model.load() } }
            .onChange(of: model.searchText) {
                if model.searchText.isEmpty { Task { await model.load() } }
            }
            .refreshable { await model.load() }
            .task { await model.load() }
            .sheet(isPresented: $showingAdd) {
                AddRideView(service: model.service) {
                    Task { await model.load() }
                }
            }
        }
    }
}

#Preview("Rides") {
    RidesView().environment(\.rideService, PreviewService())
}
