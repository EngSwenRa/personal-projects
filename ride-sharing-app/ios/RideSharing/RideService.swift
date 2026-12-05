import Foundation
import SwiftUI

// MARK: - Protocol

protocol RideService: Sendable {
    func summary() async throws -> Summary

    func riders(query: RiderQuery) async throws -> [Rider]
    func addRider(_ rider: NewRider) async throws -> Rider
    func deleteRider(id: Int) async throws -> DeleteResult

    func drivers(query: DriverQuery) async throws -> [Driver]
    func addDriver(_ driver: NewDriver) async throws -> Driver
    func deleteDriver(id: Int) async throws -> DeleteResult

    func rides(query: RideQuery) async throws -> [Ride]
    func participants(pickup: String) async throws -> [Rider]
    func addRide(_ ride: NewRide) async throws -> Ride
}

enum RiderQuery: Equatable {
    case all, city(String), name(String), id(String), email(String)
}

enum DriverQuery: Equatable {
    case all, type(String), id(String), plate(String)
}

enum RideQuery: Equatable {
    case all, pickup(String), rider(String)
}

// MARK: - Errors

enum ServiceError: LocalizedError {
    case server(String)
    case unreachable(String)
    case badURL
    case badResponse

    var errorDescription: String? {
        switch self {
        case .server(let message): return message
        case .unreachable(let address):
            return "Can't reach the server at \(address). Check that it is running and the address in Settings is right."
        case .badURL: return "The server address in Settings is not a valid URL."
        case .badResponse: return "The server sent a response the app could not read."
        }
    }
}

// MARK: - Live client

struct APIClient: RideService {
    private struct ErrorBody: Decodable { let error: String }

    private var baseURL: String {
        let stored = UserDefaults.standard.string(forKey: "serverURL") ?? ""
        let trimmed = stored.trimmingCharacters(in: .whitespacesAndNewlines)
        return trimmed.isEmpty ? "http://localhost:8080" : trimmed
    }

    private func send<T: Decodable>(
        _ method: String, _ path: String,
        query: [URLQueryItem] = [], body: (any Encodable)? = nil
    ) async throws -> T {
        var base = baseURL
        while base.hasSuffix("/") { base.removeLast() }
        guard var components = URLComponents(string: base + path), components.host != nil else {
            throw ServiceError.badURL
        }
        if !query.isEmpty { components.queryItems = query }
        guard let url = components.url else { throw ServiceError.badURL }

        var request = URLRequest(url: url, timeoutInterval: 10)
        request.httpMethod = method
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONEncoder().encode(body)
        }

        let data: Data
        let response: URLResponse
        do {
            (data, response) = try await URLSession.shared.data(for: request)
        } catch let error as URLError where error.code == .cancelled {
            throw CancellationError()
        } catch {
            throw ServiceError.unreachable(base)
        }

        guard let http = response as? HTTPURLResponse else { throw ServiceError.badResponse }
        guard (200..<300).contains(http.statusCode) else {
            if let body = try? JSONDecoder().decode(ErrorBody.self, from: data) {
                throw ServiceError.server(body.error)
            }
            throw ServiceError.server("Server error (status \(http.statusCode)).")
        }
        do {
            return try JSONDecoder().decode(T.self, from: data)
        } catch {
            throw ServiceError.badResponse
        }
    }

    func summary() async throws -> Summary {
        try await send("GET", "/api/summary")
    }

    func riders(query: RiderQuery) async throws -> [Rider] {
        var items: [URLQueryItem] = []
        switch query {
        case .all: break
        case .city(let value): items = [URLQueryItem(name: "city", value: value)]
        case .name(let value): items = [URLQueryItem(name: "name", value: value)]
        case .id(let value): items = [URLQueryItem(name: "id", value: value)]
        case .email(let value): items = [URLQueryItem(name: "email", value: value)]
        }
        return try await send("GET", "/api/riders", query: items)
    }

    func addRider(_ rider: NewRider) async throws -> Rider {
        try await send("POST", "/api/riders", body: rider)
    }

    func deleteRider(id: Int) async throws -> DeleteResult {
        try await send("DELETE", "/api/riders/\(id)")
    }

    func drivers(query: DriverQuery) async throws -> [Driver] {
        var items: [URLQueryItem] = []
        switch query {
        case .all: break
        case .type(let value): items = [URLQueryItem(name: "type", value: value)]
        case .id(let value): items = [URLQueryItem(name: "id", value: value)]
        case .plate(let value): items = [URLQueryItem(name: "plate", value: value)]
        }
        return try await send("GET", "/api/drivers", query: items)
    }

    func addDriver(_ driver: NewDriver) async throws -> Driver {
        try await send("POST", "/api/drivers", body: driver)
    }

    func deleteDriver(id: Int) async throws -> DeleteResult {
        try await send("DELETE", "/api/drivers/\(id)")
    }

    func rides(query: RideQuery) async throws -> [Ride] {
        var items: [URLQueryItem] = []
        switch query {
        case .all: break
        case .pickup(let value): items = [URLQueryItem(name: "pickup", value: value)]
        case .rider(let value): items = [URLQueryItem(name: "rider", value: value)]
        }
        return try await send("GET", "/api/rides", query: items)
    }

    func participants(pickup: String) async throws -> [Rider] {
        try await send("GET", "/api/rides/participants", query: [URLQueryItem(name: "pickup", value: pickup)])
    }

    func addRide(_ ride: NewRide) async throws -> Ride {
        try await send("POST", "/api/rides", body: ride)
    }
}

// MARK: - In-memory preview service

actor PreviewStore {
    var riders: [Rider] = [
        Rider(id: 1, name: "Rakan Al-Zahrani", email: "rakan.alzahrani1@example.com", phone: "0560181590", homeCity: "ArarNorth", rideCount: 1),
        Rider(id: 15, name: "Fahad Al-Dosari", email: "fahad.aldosari15@example.com", phone: "0551112233", homeCity: "RiyadhSouth", rideCount: 1),
        Rider(id: 27, name: "Hassan Al-Juhani", email: "hassan.aljuhani27@example.com", phone: "0544332211", homeCity: "RiyadhEast", rideCount: 1)
    ]
    var drivers: [Driver] = [
        Driver(id: 3, name: "Khalid Al-Harbi", phone: "0511491316", plate: "PWO2326", vehicleType: "VAN", rideCount: 0),
        Driver(id: 4, name: "Talal Al-Farhan", phone: "0533445566", plate: "ABC1234", vehicleType: "SEDAN", rideCount: 1)
    ]
    var rides: [Ride] = [
        Ride(rideId: 1, type: .shared, pickupLocation: "RiyadhSouth", pickupTime: "10/28/2026 08:45",
             dropoffTime: "10/28/2026 10:15", dropoffLocation: "RiyadhEast",
             driver: PersonRef(id: 4, name: "Talal Al-Farhan"),
             riders: [PersonRef(id: 27, name: "Hassan Al-Juhani"), PersonRef(id: 15, name: "Fahad Al-Dosari")]),
        Ride(rideId: 2, type: .private, pickupLocation: "ArarNorth", pickupTime: "10/29/2026 09:00",
             dropoffTime: "10/29/2026 09:40", dropoffLocation: "ArarCentral",
             driver: PersonRef(id: 3, name: "Khalid Al-Harbi"),
             riders: [PersonRef(id: 1, name: "Rakan Al-Zahrani")])
    ]

    func addRider(_ rider: NewRider) throws -> Rider {
        if riders.contains(where: { $0.id == rider.id }) {
            throw ServiceError.server("Rider ID \(rider.id) already exists.")
        }
        let created = Rider(id: rider.id, name: rider.name, email: rider.email, phone: rider.phone, homeCity: rider.homeCity, rideCount: 0)
        riders.append(created)
        return created
    }

    func addDriver(_ driver: NewDriver) throws -> Driver {
        if drivers.contains(where: { $0.id == driver.id }) {
            throw ServiceError.server("Driver ID \(driver.id) already exists.")
        }
        let created = Driver(id: driver.id, name: driver.name, phone: driver.phone, plate: driver.plate, vehicleType: driver.vehicleType, rideCount: 0)
        drivers.append(created)
        return created
    }

    func removeRider(id: Int) throws -> DeleteResult {
        guard riders.contains(where: { $0.id == id }) else { throw ServiceError.server("Rider not found.") }
        riders.removeAll { $0.id == id }
        let before = rides.count
        rides.removeAll { $0.type == .private && $0.riders.contains { $0.id == id } }
        return DeleteResult(removed: true, id: id, ridesDeleted: before - rides.count)
    }

    func removeDriver(id: Int) throws -> DeleteResult {
        guard drivers.contains(where: { $0.id == id }) else { throw ServiceError.server("Driver not found.") }
        drivers.removeAll { $0.id == id }
        let before = rides.count
        rides.removeAll { $0.driver.id == id }
        return DeleteResult(removed: true, id: id, ridesDeleted: before - rides.count)
    }

    func addRide(_ ride: NewRide) throws -> Ride {
        guard let driver = drivers.first(where: { $0.id == ride.driverId }) else {
            throw ServiceError.server("Driver not found.")
        }
        let people = riders.filter { ride.riderIds.contains($0.id) }.map { PersonRef(id: $0.id, name: $0.name) }
        let created = Ride(rideId: (rides.map(\.rideId).max() ?? 0) + 1,
                           type: RideKind(rawValue: ride.type) ?? .private,
                           pickupLocation: ride.pickupLocation, pickupTime: ride.pickupTime,
                           dropoffTime: ride.dropoffTime, dropoffLocation: ride.dropoffLocation,
                           driver: PersonRef(id: driver.id, name: driver.name), riders: people)
        rides.append(created)
        return created
    }
}

struct PreviewService: RideService {
    private let store = PreviewStore()

    func summary() async throws -> Summary {
        let rides = await store.rides
        let shared = rides.filter { $0.type == .shared }.count
        return Summary(riders: await store.riders.count, drivers: await store.drivers.count,
                       rides: rides.count, sharedRides: shared, privateRides: rides.count - shared)
    }

    func riders(query: RiderQuery) async throws -> [Rider] {
        let all = await store.riders
        switch query {
        case .all: return all
        case .city(let value): return all.filter { $0.homeCity.localizedCaseInsensitiveContains(value) }
        case .name(let value): return all.filter { $0.name.caseInsensitiveCompare(value) == .orderedSame }
        case .id(let value): return all.filter { String($0.id) == value }
        case .email(let value): return all.filter { $0.email.caseInsensitiveCompare(value) == .orderedSame }
        }
    }

    func addRider(_ rider: NewRider) async throws -> Rider { try await store.addRider(rider) }
    func deleteRider(id: Int) async throws -> DeleteResult { try await store.removeRider(id: id) }

    func drivers(query: DriverQuery) async throws -> [Driver] {
        let all = await store.drivers
        switch query {
        case .all: return all
        case .type(let value): return all.filter { $0.vehicleType == value }
        case .id(let value): return all.filter { String($0.id) == value }
        case .plate(let value): return all.filter { $0.plate.caseInsensitiveCompare(value) == .orderedSame }
        }
    }

    func addDriver(_ driver: NewDriver) async throws -> Driver { try await store.addDriver(driver) }
    func deleteDriver(id: Int) async throws -> DeleteResult { try await store.removeDriver(id: id) }

    func rides(query: RideQuery) async throws -> [Ride] {
        let all = await store.rides.sorted { $0.pickupLocation < $1.pickupLocation }
        switch query {
        case .all: return all
        case .pickup(let value): return all.filter { $0.pickupLocation.localizedCaseInsensitiveContains(value) }
        case .rider(let value): return all.filter { ride in ride.riders.contains { $0.name.caseInsensitiveCompare(value) == .orderedSame } }
        }
    }

    func participants(pickup: String) async throws -> [Rider] {
        let rides = await store.rides.filter { $0.type == .shared && $0.pickupLocation.caseInsensitiveCompare(pickup) == .orderedSame }
        let ids = Set(rides.flatMap { $0.riders.map(\.id) })
        return await store.riders.filter { ids.contains($0.id) }
    }

    func addRide(_ ride: NewRide) async throws -> Ride { try await store.addRide(ride) }
}

// MARK: - Environment

private struct RideServiceKey: EnvironmentKey {
    static let defaultValue: any RideService = APIClient()
}

extension EnvironmentValues {
    var rideService: any RideService {
        get { self[RideServiceKey.self] }
        set { self[RideServiceKey.self] = newValue }
    }
}
