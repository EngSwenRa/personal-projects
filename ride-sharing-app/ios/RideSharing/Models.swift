import Foundation

struct Rider: Codable, Identifiable, Hashable {
    let id: Int
    let name: String
    let email: String
    let phone: String
    let homeCity: String
    var rideCount: Int?
}

struct Driver: Codable, Identifiable, Hashable {
    let id: Int
    let name: String
    let phone: String
    let plate: String
    let vehicleType: String
    var rideCount: Int?
}

enum VehicleType: String, CaseIterable, Identifiable {
    case sedan = "SEDAN"
    case luxurySedan = "LUXURY_SEDAN"
    case suv = "SUV"
    case van = "VAN"

    var id: String { rawValue }

    var title: String {
        switch self {
        case .sedan: return "Sedan"
        case .luxurySedan: return "Luxury sedan"
        case .suv: return "SUV"
        case .van: return "Van"
        }
    }
}

extension Driver {
    var vehicleTitle: String {
        VehicleType(rawValue: vehicleType)?.title ?? vehicleType
    }
}

struct PersonRef: Codable, Identifiable, Hashable {
    let id: Int
    let name: String
}

enum RideKind: String, Codable, CaseIterable, Identifiable {
    case `private` = "PRIVATE"
    case shared = "SHARED"

    var id: String { rawValue }
    var title: String { self == .private ? "Private" : "Shared" }
}

struct Ride: Codable, Identifiable, Hashable {
    let rideId: Int
    let type: RideKind
    let pickupLocation: String
    let pickupTime: String
    let dropoffTime: String
    let dropoffLocation: String
    let driver: PersonRef
    let riders: [PersonRef]

    var id: Int { rideId }
}

struct Summary: Codable, Equatable {
    let riders: Int
    let drivers: Int
    let rides: Int
    let sharedRides: Int
    let privateRides: Int
}

struct DeleteResult: Codable {
    let removed: Bool
    let id: Int
    let ridesDeleted: Int
}

// Request bodies
struct NewRide: Encodable {
    let type: String
    let pickupLocation: String
    let pickupTime: String
    let dropoffTime: String
    let dropoffLocation: String
    let driverId: Int
    let riderIds: [Int]
}

struct NewRider: Encodable {
    let id: Int
    let name: String
    let email: String
    let phone: String
    let homeCity: String
}

struct NewDriver: Encodable {
    let id: Int
    let name: String
    let phone: String
    let plate: String
    let vehicleType: String
}

enum RideDate {
    // Server format: MM/dd/yyyy HH:mm
    static let formatter: DateFormatter = {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.dateFormat = "MM/dd/yyyy HH:mm"
        return formatter
    }()

    static func string(from date: Date) -> String {
        formatter.string(from: date)
    }
}
