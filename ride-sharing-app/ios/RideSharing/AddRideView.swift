import SwiftUI

// MARK: - View model

@MainActor @Observable
final class AddRideViewModel {
    var kind: RideKind = .private
    var pickupLocation = ""
    var dropoffLocation = ""
    var pickupDate = Date().addingTimeInterval(3600)
    var dropoffDate = Date().addingTimeInterval(7200)
    var drivers: [Driver] = []
    var riders: [Rider] = []
    var driverId: Int?
    var selectedRiderIds: Set<Int> = []
    var isLoading = false
    var isSaving = false
    var loadError: String?
    var serverError: String?

    private let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    var pickupError: String? { Validation.text(pickupLocation, label: "Pickup location") }
    var dropoffError: String? { Validation.text(dropoffLocation, label: "Drop-off location") }
    var timeError: String? {
        pickupDate < dropoffDate ? nil : "Drop-off time must be after pickup time."
    }
    var riderError: String? {
        switch kind {
        case .private: return selectedRiderIds.count == 1 ? nil : "Choose exactly 1 rider."
        case .shared: return selectedRiderIds.count >= 2 ? nil : "Choose at least 2 riders."
        }
    }
    var driverError: String? { driverId == nil ? "Choose a driver." : nil }

    var isValid: Bool {
        [pickupError, dropoffError, timeError, riderError, driverError].allSatisfy { $0 == nil }
    }

    func loadChoices() async {
        isLoading = true
        defer { isLoading = false }
        do {
            async let loadedDrivers = service.drivers(query: .all)
            async let loadedRiders = service.riders(query: .all)
            drivers = try await loadedDrivers
            riders = try await loadedRiders
            if driverId == nil { driverId = drivers.first?.id }
            loadError = nil
        } catch {
            loadError = error.localizedDescription
        }
    }

    func save() async -> Bool {
        guard isValid, let driverId else { return false }
        isSaving = true
        serverError = nil
        defer { isSaving = false }
        let ride = NewRide(type: kind.rawValue,
                           pickupLocation: pickupLocation.trimmingCharacters(in: .whitespaces),
                           pickupTime: RideDate.string(from: pickupDate),
                           dropoffTime: RideDate.string(from: dropoffDate),
                           dropoffLocation: dropoffLocation.trimmingCharacters(in: .whitespaces),
                           driverId: driverId,
                           riderIds: riders.map(\.id).filter { selectedRiderIds.contains($0) })
        do {
            _ = try await service.addRide(ride)
            return true
        } catch {
            serverError = error.localizedDescription
            return false
        }
    }
}

// MARK: - Form

struct AddRideView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var model: AddRideViewModel
    let onAdded: () -> Void

    init(service: any RideService, onAdded: @escaping () -> Void) {
        _model = State(initialValue: AddRideViewModel(service: service))
        self.onAdded = onAdded
    }

    var body: some View {
        NavigationStack {
            Form {
                if let error = model.serverError {
                    Section("Server error") {
                        Text(error).foregroundStyle(.red)
                    }
                }
                if let error = model.loadError {
                    Section {
                        ErrorBanner(message: error)
                        Button("Retry") { Task { await model.loadChoices() } }
                    }
                }
                Section {
                    Picker("Type", selection: $model.kind) {
                        ForEach(RideKind.allCases) { Text($0.title).tag($0) }
                    }
                    .pickerStyle(.segmented)
                }
                Section("Pickup") {
                    ValidatedField(title: "Pickup location", text: $model.pickupLocation,
                                   error: Validation.shown(model.pickupError, for: model.pickupLocation))
                    DatePicker("Time", selection: $model.pickupDate)
                }
                Section {
                    ValidatedField(title: "Drop-off location", text: $model.dropoffLocation,
                                   error: Validation.shown(model.dropoffError, for: model.dropoffLocation))
                    DatePicker("Time", selection: $model.dropoffDate)
                } header: {
                    Text("Drop-off")
                } footer: {
                    if let error = model.timeError { Text(error).foregroundStyle(.red) }
                }
                Section("Driver") {
                    if model.isLoading && model.drivers.isEmpty {
                        ProgressView()
                    } else {
                        Picker("Driver", selection: $model.driverId) {
                            ForEach(model.drivers) { Text("\($0.name) (#\($0.id))").tag(Optional($0.id)) }
                        }
                    }
                }
                Section {
                    NavigationLink {
                        RiderPickerView(riders: model.riders, selection: $model.selectedRiderIds,
                                        limit: model.kind == .private ? 1 : nil)
                    } label: {
                        HStack {
                            Text("Riders")
                            Spacer()
                            Text("\(model.selectedRiderIds.count) selected").foregroundStyle(.secondary)
                        }
                    }
                } footer: {
                    Text(model.riderError ?? "").foregroundStyle(.red)
                }
            }
            .navigationTitle("Add Ride")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    if model.isSaving {
                        ProgressView()
                    } else {
                        Button("Save") {
                            Task {
                                if await model.save() {
                                    onAdded()
                                    dismiss()
                                }
                            }
                        }
                        .disabled(!model.isValid)
                    }
                }
            }
            .onChange(of: model.kind) {
                // Private rides allow only one rider.
                if model.kind == .private, model.selectedRiderIds.count > 1 {
                    model.selectedRiderIds = []
                }
            }
            .task { await model.loadChoices() }
        }
    }
}

// MARK: - Rider picker

struct RiderPickerView: View {
    let riders: [Rider]
    @Binding var selection: Set<Int>
    let limit: Int?
    @State private var search = ""

    private var filtered: [Rider] {
        let text = search.trimmingCharacters(in: .whitespaces)
        if text.isEmpty { return riders }
        return riders.filter {
            $0.name.localizedCaseInsensitiveContains(text) || String($0.id) == text
        }
    }

    var body: some View {
        List(filtered) { rider in
            Button {
                toggle(rider.id)
            } label: {
                HStack {
                    VStack(alignment: .leading) {
                        Text(rider.name).foregroundStyle(.primary)
                        Text("#\(rider.id) - \(rider.homeCity)").font(.caption).foregroundStyle(.secondary)
                    }
                    Spacer()
                    if selection.contains(rider.id) {
                        Image(systemName: "checkmark").foregroundStyle(.tint)
                    }
                }
            }
        }
        .navigationTitle("Choose Riders")
        .navigationBarTitleDisplayMode(.inline)
        .searchable(text: $search, prompt: "Search by name or ID")
        .overlay {
            if riders.isEmpty {
                ContentUnavailableView("No Riders", systemImage: "person.2.slash")
            }
        }
    }

    private func toggle(_ id: Int) {
        if selection.contains(id) {
            selection.remove(id)
        } else if limit == 1 {
            selection = [id]
        } else {
            selection.insert(id)
        }
    }
}

#Preview("Add Ride") {
    AddRideView(service: PreviewService()) {}
}
