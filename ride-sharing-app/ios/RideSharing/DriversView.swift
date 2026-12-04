import SwiftUI

enum DriverSearchMode: String, CaseIterable, Identifiable {
    case all = "All", type = "Vehicle type", id = "ID", plate = "Plate"
    var id: String { rawValue }
}

// MARK: - View model

@MainActor @Observable
final class DriversViewModel {
    var drivers: [Driver] = []
    var state: LoadState = .idle
    var searchText = ""
    var mode: DriverSearchMode = .all
    var vehicleType: VehicleType = .sedan
    var pendingDelete: Driver?
    var notice: String?
    var actionError: String?

    let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    // In All mode the text filters locally.
    var visibleDrivers: [Driver] {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        guard mode == .all, !text.isEmpty else { return drivers }
        return drivers.filter {
            $0.name.localizedCaseInsensitiveContains(text)
                || $0.plate.localizedCaseInsensitiveContains(text)
                || $0.vehicleTitle.localizedCaseInsensitiveContains(text)
                || $0.phone.contains(text)
                || String($0.id) == text
        }
    }

    private var serverQuery: DriverQuery {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        switch mode {
        case .all: return .all
        case .type: return .type(vehicleType.rawValue)
        case .id: return text.isEmpty ? .all : .id(text)
        case .plate: return text.isEmpty ? .all : .plate(text.uppercased())
        }
    }

    func load() async {
        if drivers.isEmpty { state = .loading }
        do {
            drivers = try await service.drivers(query: serverQuery)
            state = .loaded
        } catch is CancellationError {
            return
        } catch {
            state = .failed(error.localizedDescription)
        }
    }

    func confirmDelete() async {
        guard let driver = pendingDelete else { return }
        pendingDelete = nil
        do {
            let result = try await service.deleteDriver(id: driver.id)
            notice = "Deleted \(driver.name). The server also removed \(result.ridesDeleted) ride\(result.ridesDeleted == 1 ? "" : "s")."
            await load()
        } catch {
            actionError = error.localizedDescription
        }
    }
}

// MARK: - Views

struct DriversView: View {
    @Environment(\.rideService) private var service

    var body: some View {
        DriversScreen(service: service)
    }
}

private struct DriverRow: View {
    let driver: Driver

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text(driver.name).font(.headline).foregroundStyle(.primary).lineLimit(1)
                Spacer()
                Text("#\(driver.id)").font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
            }
            HStack {
                Label(driver.vehicleTitle, systemImage: "car").lineLimit(1)
                Spacer()
                Text(driver.plate).monospacedDigit().lineLimit(1)
            }
            HStack {
                Label(driver.phone, systemImage: "phone").lineLimit(1)
                Spacer()
                if let count = driver.rideCount {
                    Text("\(count) ride\(count == 1 ? "" : "s")").lineLimit(1)
                }
            }
        }
        .font(.caption)
        .foregroundStyle(.secondary)
        .padding(.vertical, 2)
    }
}

private struct DriversScreen: View {
    @State private var model: DriversViewModel
    @State private var showingAdd = false

    init(service: any RideService) {
        _model = State(initialValue: DriversViewModel(service: service))
    }

    var body: some View {
        NavigationStack {
            List {
                if model.mode == .type {
                    Picker("Vehicle type", selection: $model.vehicleType) {
                        ForEach(VehicleType.allCases) { Text($0.title).tag($0) }
                    }
                }
                ForEach(model.visibleDrivers) { driver in
                    DriverRow(driver: driver)
                        .swipeActions {
                            Button("Delete", role: .destructive) { model.pendingDelete = driver }
                        }
                }
                if case .failed(let message) = model.state, !model.drivers.isEmpty {
                    ErrorBanner(message: message)
                }
                if !model.visibleDrivers.isEmpty {
                    Section {} footer: {
                        Text("\(model.visibleDrivers.count) driver\(model.visibleDrivers.count == 1 ? "" : "s")")
                    }
                }
            }
            .loadStateOverlay(model.state, isEmpty: model.visibleDrivers.isEmpty,
                              emptyTitle: "No Drivers", emptyIcon: "car") {
                Task { await model.load() }
            }
            .navigationTitle("Drivers")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button("Add Driver", systemImage: "plus") { showingAdd = true }
                }
            }
            .searchable(text: $model.searchText, prompt: "Search drivers")
            .searchScopes($model.mode) {
                ForEach(DriverSearchMode.allCases) { Text($0.rawValue).tag($0) }
            }
            .onSubmit(of: .search) { Task { await model.load() } }
            .onChange(of: model.mode) { Task { await model.load() } }
            .onChange(of: model.vehicleType) { Task { await model.load() } }
            .onChange(of: model.searchText) {
                if model.searchText.isEmpty { Task { await model.load() } }
            }
            .refreshable { await model.load() }
            .task { await model.load() }
            .sheet(isPresented: $showingAdd) {
                AddDriverView(service: model.service) {
                    Task { await model.load() }
                }
            }
            .alert("Delete Driver?", isPresented: Binding(
                get: { model.pendingDelete != nil },
                set: { if !$0 { model.pendingDelete = nil } }
            ), presenting: model.pendingDelete) { _ in
                Button("Delete", role: .destructive) { Task { await model.confirmDelete() } }
                Button("Cancel", role: .cancel) {}
            } message: { driver in
                Text(deleteMessage(name: driver.name, rides: driver.rideCount ?? 0,
                                   detail: "will be affected: all of their rides are deleted,"))
            }
            .alert("Done", isPresented: Binding(
                get: { model.notice != nil },
                set: { if !$0 { model.notice = nil } }
            )) {
                Button("OK") {}
            } message: {
                Text(model.notice ?? "")
            }
            .alert("Could Not Delete", isPresented: Binding(
                get: { model.actionError != nil },
                set: { if !$0 { model.actionError = nil } }
            )) {
                Button("OK") {}
            } message: {
                Text(model.actionError ?? "")
            }
        }
    }
}

// MARK: - Add driver

@MainActor @Observable
final class AddDriverViewModel {
    var idText = ""
    var name = ""
    var phone = ""
    var plate = "" {
        didSet {
            let upper = plate.uppercased()
            if upper != plate { plate = upper }
        }
    }
    var vehicleType: VehicleType = .sedan
    var isSaving = false
    var serverError: String?

    private let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    var idError: String? { Validation.wholeNumber(idText) }
    var nameError: String? { Validation.text(name, label: "Name") }
    var phoneError: String? { Validation.phone(phone) }
    var plateError: String? { Validation.plate(plate) }

    var isValid: Bool {
        [idError, nameError, phoneError, plateError].allSatisfy { $0 == nil }
    }

    func save() async -> Bool {
        guard isValid, let id = Int(idText.trimmingCharacters(in: .whitespaces)) else { return false }
        isSaving = true
        defer { isSaving = false }
        let driver = NewDriver(id: id, name: name.trimmingCharacters(in: .whitespaces),
                               phone: phone.trimmingCharacters(in: .whitespaces),
                               plate: plate, vehicleType: vehicleType.rawValue)
        do {
            _ = try await service.addDriver(driver)
            return true
        } catch {
            serverError = error.localizedDescription
            return false
        }
    }
}

struct AddDriverView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var model: AddDriverViewModel
    let onAdded: () -> Void

    init(service: any RideService, onAdded: @escaping () -> Void) {
        _model = State(initialValue: AddDriverViewModel(service: service))
        self.onAdded = onAdded
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Driver") {
                    ValidatedField(title: "ID", text: $model.idText,
                                   error: Validation.shown(model.idError, for: model.idText),
                                   keyboard: .numberPad)
                    ValidatedField(title: "Full name", text: $model.name,
                                   error: Validation.shown(model.nameError, for: model.name),
                                   autocap: .words)
                    ValidatedField(title: "Phone (10 digits)", text: $model.phone,
                                   error: Validation.shown(model.phoneError, for: model.phone),
                                   keyboard: .numberPad)
                    ValidatedField(title: "Plate (ABC1234)", text: $model.plate,
                                   error: Validation.shown(model.plateError, for: model.plate),
                                   autocap: .characters)
                    Picker("Vehicle type", selection: $model.vehicleType) {
                        ForEach(VehicleType.allCases) { Text($0.title).tag($0) }
                    }
                }
                if let error = model.serverError {
                    Section { Text(error).foregroundStyle(.red) }
                }
            }
            .navigationTitle("Add Driver")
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
        }
    }
}

#Preview("Drivers") {
    DriversView().environment(\.rideService, PreviewService())
}

#Preview("Add Driver") {
    AddDriverView(service: PreviewService()) {}
}
