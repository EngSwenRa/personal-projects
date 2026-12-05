import SwiftUI

enum RiderSearchMode: String, CaseIterable, Identifiable {
    case all = "All", city = "Home city", name = "Full name", id = "ID", email = "Email"
    var id: String { rawValue }
}

// MARK: - View model

@MainActor @Observable
final class RidersViewModel {
    var riders: [Rider] = []
    var state: LoadState = .idle
    var searchText = ""
    var mode: RiderSearchMode = .all
    var pendingDelete: Rider?
    var notice: String?
    var actionError: String?

    private let service: any RideService
    var serviceForForms: any RideService { service }

    init(service: any RideService) {
        self.service = service
    }

    // In All mode the text filters locally; other modes show the server result as is.
    var visibleRiders: [Rider] {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        guard mode == .all, !text.isEmpty else { return riders }
        return riders.filter {
            $0.name.localizedCaseInsensitiveContains(text)
                || $0.email.localizedCaseInsensitiveContains(text)
                || $0.homeCity.localizedCaseInsensitiveContains(text)
                || $0.phone.contains(text)
                || String($0.id) == text
        }
    }

    private var serverQuery: RiderQuery {
        let text = searchText.trimmingCharacters(in: .whitespaces)
        if text.isEmpty { return .all }
        switch mode {
        case .all: return .all
        case .city: return .city(text)
        case .name: return .name(text)
        case .id: return .id(text)
        case .email: return .email(text)
        }
    }

    func load() async {
        if riders.isEmpty { state = .loading }
        do {
            riders = try await service.riders(query: serverQuery)
            state = .loaded
        } catch is CancellationError {
            return
        } catch {
            state = .failed(error.localizedDescription)
        }
    }

    // Called on search submit and when the mode changes.
    func search() async {
        await load()
    }

    func confirmDelete() async {
        guard let rider = pendingDelete else { return }
        pendingDelete = nil
        do {
            let result = try await service.deleteRider(id: rider.id)
            notice = "Deleted \(rider.name). The server also removed \(result.ridesDeleted) ride\(result.ridesDeleted == 1 ? "" : "s")."
            await load()
        } catch {
            actionError = error.localizedDescription
        }
    }
}

// MARK: - Views

struct RidersView: View {
    @Environment(\.rideService) private var service

    var body: some View {
        RidersScreen(service: service)
    }
}

private struct RidersScreen: View {
    @State private var model: RidersViewModel
    @State private var showingAdd = false

    init(service: any RideService) {
        _model = State(initialValue: RidersViewModel(service: service))
    }

    var body: some View {
        NavigationStack {
            List {
                ForEach(model.visibleRiders) { rider in
                    RiderRow(rider: rider)
                        .swipeActions {
                            Button("Delete", role: .destructive) { model.pendingDelete = rider }
                        }
                }
                if case .failed(let message) = model.state, !model.riders.isEmpty {
                    ErrorBanner(message: message)
                }
                if !model.visibleRiders.isEmpty {
                    Section {} footer: {
                        Text("\(model.visibleRiders.count) rider\(model.visibleRiders.count == 1 ? "" : "s")")
                    }
                }
            }
            .loadStateOverlay(model.state, isEmpty: model.visibleRiders.isEmpty,
                              emptyTitle: "No Riders", emptyIcon: "person.2.slash") {
                Task { await model.load() }
            }
            .navigationTitle("Riders")
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button("Add Rider", systemImage: "plus") { showingAdd = true }
                }
            }
            .searchable(text: $model.searchText, prompt: "Search riders")
            .searchScopes($model.mode) {
                ForEach(RiderSearchMode.allCases) { Text($0.rawValue).tag($0) }
            }
            .onSubmit(of: .search) { Task { await model.search() } }
            .onChange(of: model.mode) { Task { await model.search() } }
            .onChange(of: model.searchText) {
                if model.searchText.isEmpty { Task { await model.search() } }
            }
            .refreshable { await model.load() }
            .task { await model.load() }
            .sheet(isPresented: $showingAdd) {
                AddRiderView(service: model.serviceForForms) {
                    Task { await model.load() }
                }
            }
            .alert("Delete Rider?", isPresented: Binding(
                get: { model.pendingDelete != nil },
                set: { if !$0 { model.pendingDelete = nil } }
            ), presenting: model.pendingDelete) { _ in
                Button("Delete", role: .destructive) { Task { await model.confirmDelete() } }
                Button("Cancel", role: .cancel) {}
            } message: { rider in
                Text(deleteMessage(name: rider.name, rides: rider.rideCount ?? 0,
                                   detail: "will be affected: their private rides are deleted and they leave shared rides,"))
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

// MARK: - Add rider

@MainActor @Observable
final class AddRiderViewModel {
    var idText = ""
    var name = ""
    var email = ""
    var phone = ""
    var homeCity = ""
    var isSaving = false
    var serverError: String?

    private let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    var idError: String? { Validation.wholeNumber(idText) }
    var nameError: String? { Validation.text(name, label: "Name") }
    var emailError: String? { Validation.email(email) }
    var phoneError: String? { Validation.phone(phone) }
    var cityError: String? { Validation.text(homeCity, label: "Home city") }

    var isValid: Bool {
        [idError, nameError, emailError, phoneError, cityError].allSatisfy { $0 == nil }
    }

    func save() async -> Bool {
        guard isValid, let id = Int(idText.trimmingCharacters(in: .whitespaces)) else { return false }
        isSaving = true
        defer { isSaving = false }
        let rider = NewRider(id: id, name: name.trimmingCharacters(in: .whitespaces),
                             email: email.trimmingCharacters(in: .whitespaces),
                             phone: phone.trimmingCharacters(in: .whitespaces),
                             homeCity: homeCity.trimmingCharacters(in: .whitespaces))
        do {
            _ = try await service.addRider(rider)
            return true
        } catch {
            serverError = error.localizedDescription
            return false
        }
    }
}

struct AddRiderView: View {
    @Environment(\.dismiss) private var dismiss
    @State private var model: AddRiderViewModel
    let onAdded: () -> Void

    init(service: any RideService, onAdded: @escaping () -> Void) {
        _model = State(initialValue: AddRiderViewModel(service: service))
        self.onAdded = onAdded
    }

    var body: some View {
        NavigationStack {
            Form {
                Section("Rider") {
                    ValidatedField(title: "ID", text: $model.idText,
                                   error: Validation.shown(model.idError, for: model.idText),
                                   keyboard: .numberPad)
                    ValidatedField(title: "Full name", text: $model.name,
                                   error: Validation.shown(model.nameError, for: model.name),
                                   autocap: .words)
                    ValidatedField(title: "Email", text: $model.email,
                                   error: Validation.shown(model.emailError, for: model.email),
                                   keyboard: .emailAddress)
                    ValidatedField(title: "Phone (10 digits)", text: $model.phone,
                                   error: Validation.shown(model.phoneError, for: model.phone),
                                   keyboard: .numberPad)
                    ValidatedField(title: "Home city", text: $model.homeCity,
                                   error: Validation.shown(model.cityError, for: model.homeCity))
                }
                if let error = model.serverError {
                    Section { Text(error).foregroundStyle(.red) }
                }
            }
            .navigationTitle("Add Rider")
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

#Preview("Riders") {
    RidersView().environment(\.rideService, PreviewService())
}

#Preview("Add Rider") {
    AddRiderView(service: PreviewService()) {}
}
