import SwiftUI

// Generic load state shared by list view models.
enum LoadState: Equatable {
    case idle, loading, loaded
    case failed(String)
}

// Shows spinner / error / empty state, otherwise the content.
struct LoadStateOverlay: ViewModifier {
    let state: LoadState
    let isEmpty: Bool
    let emptyTitle: String
    let emptyIcon: String
    let retry: () -> Void

    func body(content: Content) -> some View {
        content.overlay {
            switch state {
            case .idle where isEmpty, .loading where isEmpty:
                ProgressView("Loading...")
            case .failed(let message) where isEmpty:
                ContentUnavailableView {
                    Label("Something went wrong", systemImage: "wifi.exclamationmark")
                } description: {
                    Text(message)
                } actions: {
                    Button("Retry", action: retry).buttonStyle(.borderedProminent)
                }
            case .loaded where isEmpty:
                ContentUnavailableView(emptyTitle, systemImage: emptyIcon)
            default:
                EmptyView()
            }
        }
    }
}

extension View {
    func loadStateOverlay(_ state: LoadState, isEmpty: Bool, emptyTitle: String,
                          emptyIcon: String, retry: @escaping () -> Void) -> some View {
        modifier(LoadStateOverlay(state: state, isEmpty: isEmpty, emptyTitle: emptyTitle,
                                  emptyIcon: emptyIcon, retry: retry))
    }
}

// Banner for errors when the list still has data (e.g. a failed refresh).
struct ErrorBanner: View {
    let message: String

    var body: some View {
        Label(message, systemImage: "exclamationmark.triangle.fill")
            .font(.footnote)
            .foregroundStyle(.red)
    }
}

// Small "Private" / "Shared" capsule.
struct RideBadge: View {
    let kind: RideKind

    var body: some View {
        Text(kind.title)
            .font(.caption.bold())
            .padding(.horizontal, 8)
            .padding(.vertical, 3)
            .background((kind == .shared ? Color.blue : Color.green).opacity(0.18), in: Capsule())
            .foregroundStyle(kind == .shared ? Color.blue : Color.green)
    }
}

// Form field with an inline validation message below.
struct ValidatedField: View {
    let title: String
    @Binding var text: String
    var error: String?
    var keyboard: UIKeyboardType = .default
    var autocap: TextInputAutocapitalization = .never

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            TextField(title, text: $text)
                .keyboardType(keyboard)
                .textInputAutocapitalization(autocap)
                .autocorrectionDisabled()
            if let error {
                Text(error).font(.caption).foregroundStyle(.red)
            }
        }
    }
}

// Rider row, used by the riders list and participants.
struct RiderRow: View {
    let rider: Rider

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack {
                Text(rider.name).font(.headline)
                Spacer()
                Text("#\(rider.id)").font(.subheadline).foregroundStyle(.secondary)
            }
            Text(rider.email).font(.subheadline).foregroundStyle(.secondary)
            HStack {
                Label(rider.homeCity, systemImage: "mappin.and.ellipse")
                Label(rider.phone, systemImage: "phone")
                if let count = rider.rideCount {
                    Spacer()
                    Text("\(count) ride\(count == 1 ? "" : "s")")
                }
            }
            .font(.caption)
            .foregroundStyle(.secondary)
        }
        .padding(.vertical, 2)
    }
}

// Message helper for delete confirmations.
func deleteMessage(name: String, rides: Int, detail: String) -> String {
    let count = rides == 0 ? "No rides" : "\(rides) ride\(rides == 1 ? "" : "s")"
    return "Delete \(name)? \(count) \(detail) and this cannot be undone."
}
