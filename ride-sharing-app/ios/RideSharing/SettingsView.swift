import SwiftUI

// MARK: - View model

@MainActor @Observable
final class SettingsViewModel {
    enum Result {
        case none, testing
        case success(Summary)
        case failure(String)
    }

    var result: Result = .none
    private let service: any RideService

    init(service: any RideService) {
        self.service = service
    }

    func testConnection() async {
        result = .testing
        do {
            result = .success(try await service.summary())
        } catch is CancellationError {
            result = .none
        } catch {
            result = .failure(error.localizedDescription)
        }
    }
}

// MARK: - View

struct SettingsView: View {
    @Environment(\.rideService) private var service

    var body: some View {
        SettingsScreen(service: service)
    }
}

private struct SettingsScreen: View {
    @AppStorage("serverURL") private var serverURL = "http://localhost:8080"
    @State private var model: SettingsViewModel

    init(service: any RideService) {
        _model = State(initialValue: SettingsViewModel(service: service))
    }

    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("http://localhost:8080", text: $serverURL)
                        .keyboardType(.URL)
                        .textInputAutocapitalization(.never)
                        .autocorrectionDisabled()
                } header: {
                    Text("Server address")
                } footer: {
                    Text("A real iPhone cannot reach localhost. Use the Mac's IP address instead, for example http://192.168.1.20:8080, with the iPhone and the Mac on the same Wi-Fi.")
                }

                Section {
                    Button("Test connection") { Task { await model.testConnection() } }
                    resultView
                }
            }
            .navigationTitle("Settings")
        }
    }

    @ViewBuilder
    private var resultView: some View {
        switch model.result {
        case .none:
            EmptyView()
        case .testing:
            ProgressView()
        case .success(let summary):
            VStack(alignment: .leading, spacing: 4) {
                Label("Connected", systemImage: "checkmark.circle.fill").foregroundStyle(.green)
                Text("\(summary.riders) riders, \(summary.drivers) drivers")
                Text("\(summary.rides) rides (\(summary.sharedRides) shared, \(summary.privateRides) private)")
            }
            .font(.subheadline)
        case .failure(let message):
            Label(message, systemImage: "xmark.octagon.fill").foregroundStyle(.red)
        }
    }
}

#Preview("Settings") {
    SettingsView().environment(\.rideService, PreviewService())
}
