import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * JSON REST server for the Phase 1 ride-sharing system.
 *
 * Wraps one RideSharingSystem (from src/, unchanged) and exposes every
 * Main.java menu option over HTTP, plus remove rider / remove driver.
 * Also serves the web page from the web/ folder.
 *
 * Usage: java RideApiServer [port] [dataDir] [webDir]
 * Defaults: 8080, current folder, ./web
 */
public class RideApiServer {

    // The Phase 1 lists keep a "current" pointer, so they are not thread safe.
    // Every request runs under this lock.
    private static final Object LOCK = new Object();
    private static final RideSharingSystem system = new RideSharingSystem();
    private static Path webRoot;

    // A date/time must look exactly like 10/28/2026 08:45
    private static final String DATE_PATTERN = "\\d{2}/\\d{2}/\\d{4} \\d{2}:\\d{2}";

    public static void main(String[] args) throws IOException {
        int port = args.length > 0 ? Integer.parseInt(args[0]) : 8080;
        Path dataDir = Path.of(args.length > 1 ? args[1] : ".");
        webRoot = Path.of(args.length > 2 ? args[2] : "web").toAbsolutePath().normalize();

        loadData(dataDir);

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/api/", RideApiServer::handleApi);
        server.createContext("/", RideApiServer::handleStatic);
        server.setExecutor(null); // single dispatcher thread
        server.start();
        System.out.println("Server running at http://localhost:" + port + "  (Ctrl+C to stop)");
    }

    /** Loads riders, drivers, then rides (rides refer to both) and prints counts. */
    private static void loadData(Path dir) {
        String riders = dir.resolve("riders_100.csv").toString();
        String drivers = dir.resolve("drivers_30.csv").toString();
        String rides = dir.resolve("rides_40.csv").toString();
        if (!system.loadRidersFromCSV(riders))   System.out.println("Could not open " + riders);
        if (!system.loadDriversFromCSV(drivers)) System.out.println("Could not open " + drivers);
        if (!system.loadRidesFromCSV(rides))     System.out.println("Could not open " + rides);
        System.out.println("Loaded " + toList(system.getAllRiders()).size() + " riders");
        System.out.println("Loaded " + toList(system.getAllDrivers()).size() + " drivers");
        System.out.println("Loaded " + toList(system.getAllRidesAlphabetically()).size() + " rides");
    }

    // =====================================================================
    // Routing
    // =====================================================================

    /** Thrown by handlers to send an error status with a JSON message. */
    private static final class ApiError extends RuntimeException {
        private static final long serialVersionUID = 1L;
        final int status;
        ApiError(int status, String message) { super(message); this.status = status; }
    }

    /** A handler's result: HTTP status and JSON body. */
    private record Reply(int status, String body) {}

    private static void handleApi(HttpExchange ex) throws IOException {
        addCorsHeaders(ex);
        String method = ex.getRequestMethod();
        if (method.equals("OPTIONS")) { // CORS pre-flight
            ex.sendResponseHeaders(204, -1);
            ex.close();
            return;
        }
        Reply reply;
        try {
            String path = ex.getRequestURI().getPath();
            if (path.endsWith("/") && path.length() > 5)
                path = path.substring(0, path.length() - 1);
            Map<String, String> query = parseQuery(ex.getRequestURI().getRawQuery());
            synchronized (LOCK) {
                reply = route(method, path, query, ex);
            }
        } catch (ApiError e) {
            reply = new Reply(e.status, Json.error(e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            reply = new Reply(500, Json.error("Server error: " + e));
        }
        System.out.println(method + " " + ex.getRequestURI() + " -> " + reply.status);
        send(ex, reply.status, "application/json; charset=utf-8",
             reply.body.getBytes(StandardCharsets.UTF_8));
    }

    /** Picks the handler for this method and path. */
    private static Reply route(String method, String path, Map<String, String> q, HttpExchange ex)
            throws IOException {
        String[] parts = path.split("/"); // ["", "api", resource, id?]
        String resource = parts.length > 2 ? parts[2] : "";
        String sub = parts.length > 3 ? parts[3] : null;

        switch (resource) {
            case "summary":
                if (method.equals("GET") && sub == null) return ok(summary());
                break;
            case "riders":
                if (method.equals("GET") && sub == null)    return ok(listRiders(q));
                if (method.equals("POST") && sub == null)   return addRider(readBody(ex));
                if (method.equals("DELETE") && sub != null) return ok(removeRider(parseId(sub, "rider")));
                break;
            case "drivers":
                if (method.equals("GET") && sub == null)    return ok(listDrivers(q));
                if (method.equals("POST") && sub == null)   return addDriver(readBody(ex));
                if (method.equals("DELETE") && sub != null) return ok(removeDriver(parseId(sub, "driver")));
                break;
            case "rides":
                if (method.equals("GET") && sub == null) return ok(listRides(q));
                if (method.equals("GET") && "participants".equals(sub)) return ok(participants(q));
                if (method.equals("POST") && sub == null) return addRide(readBody(ex));
                break;
            default:
                throw new ApiError(404, "Unknown endpoint: " + path);
        }
        throw new ApiError(405, method + " is not supported on " + path);
    }

    private static Reply ok(String body) { return new Reply(200, body); }

    // =====================================================================
    // Riders
    // =====================================================================

    /** GET /api/riders, optional filters: id, email, name (exact), city. */
    private static String listRiders(Map<String, String> q) {
        List<IRider> list;
        if (q.containsKey("id")) {
            list = single(system.searchRiderById(parseId(q.get("id"), "rider")));
        } else if (q.containsKey("email")) {
            list = single(system.searchRiderByEmail(q.get("email")));
        } else if (q.containsKey("name")) {
            list = toList(system.searchRidersByName(q.get("name")));
        } else if (q.containsKey("city")) {
            list = toList(system.searchRidersByHomeCity(q.get("city")));
        } else {
            list = toList(system.getAllRiders());
        }
        List<String> items = new ArrayList<>();
        for (IRider r : list)
            items.add(riderJson(r));
        return Json.array(items);
    }

    /** POST /api/riders with {id, name, email, phone, homeCity}. */
    private static Reply addRider(Map<String, Object> body) {
        int id = intField(body, "id");
        String name = textField(body, "name");
        String email = textField(body, "email");
        String phone = textField(body, "phone");
        String city = textField(body, "homeCity");
        if (!email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+"))
            throw new ApiError(400, "The email address is not valid.");

        Rider rider;
        try {
            rider = new Rider(email, city, id, phone, name);
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, "Invalid rider: " + e.getMessage() + ".");
        }
        if (system.searchRiderById(id) != null)
            throw new ApiError(409, "A rider with ID " + id + " already exists.");
        if (system.searchRiderByEmail(email) != null)
            throw new ApiError(409, "The email " + email + " is already used by another rider.");
        if (!system.addRider(rider))
            throw new ApiError(409, "The rider was rejected by the system.");
        return new Reply(201, riderJson(rider));
    }

    /** DELETE /api/riders/{id}: cascade-deletes or updates the rider's rides. */
    private static String removeRider(int id) {
        if (system.searchRiderById(id) == null)
            throw new ApiError(404, "No rider with ID " + id + ".");
        int before = toList(system.getAllRidesAlphabetically()).size();
        system.removeRider(id);
        int deleted = before - toList(system.getAllRidesAlphabetically()).size();
        return new Json.Obj().put("removed", true).put("id", id).put("ridesDeleted", deleted).toString();
    }

    // =====================================================================
    // Drivers
    // =====================================================================

    /** GET /api/drivers, optional filters: id, plate, type. */
    private static String listDrivers(Map<String, String> q) {
        List<IDriver> list;
        if (q.containsKey("id")) {
            list = single(system.searchDriverById(parseId(q.get("id"), "driver")));
        } else if (q.containsKey("plate")) {
            list = single(system.searchDriverByVehiclePlate(q.get("plate").toUpperCase()));
        } else if (q.containsKey("type")) {
            list = toList(system.searchDriversByVehicleType(parseVehicleType(q.get("type"))));
        } else {
            list = toList(system.getAllDrivers());
        }
        List<String> items = new ArrayList<>();
        for (IDriver d : list)
            items.add(driverJson(d));
        return Json.array(items);
    }

    /** POST /api/drivers with {id, name, phone, plate, vehicleType}. */
    private static Reply addDriver(Map<String, Object> body) {
        int id = intField(body, "id");
        String name = textField(body, "name");
        String phone = textField(body, "phone");
        String plate = textField(body, "plate");
        VehicleType type = parseVehicleType(textField(body, "vehicleType"));

        Driver driver;
        try {
            driver = new Driver(id, name, phone, plate, type);
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, "Invalid driver: " + e.getMessage() + ".");
        }
        if (system.searchDriverById(id) != null)
            throw new ApiError(409, "A driver with ID " + id + " already exists.");
        if (system.searchDriverByVehiclePlate(plate) != null)
            throw new ApiError(409, "The plate " + plate + " is already used by another driver.");
        if (!system.addDriver(driver))
            throw new ApiError(409, "The driver was rejected by the system.");
        return new Reply(201, driverJson(driver));
    }

    /** DELETE /api/drivers/{id}: deletes every ride assigned to the driver. */
    private static String removeDriver(int id) {
        if (system.searchDriverById(id) == null)
            throw new ApiError(404, "No driver with ID " + id + ".");
        int before = toList(system.getAllRidesAlphabetically()).size();
        system.removeDriver(id);
        int deleted = before - toList(system.getAllRidesAlphabetically()).size();
        return new Json.Obj().put("removed", true).put("id", id).put("ridesDeleted", deleted).toString();
    }

    // =====================================================================
    // Rides
    // =====================================================================

    /** GET /api/rides (alphabetical), optional filters: pickup, rider (full name). */
    private static String listRides(Map<String, String> q) {
        List<IRide> list;
        if (q.containsKey("pickup"))
            list = toList(system.searchRidesByPickupLocation(q.get("pickup")));
        else if (q.containsKey("rider"))
            list = toList(system.searchRidesByRiderName(q.get("rider")));
        else
            list = toList(system.getAllRidesAlphabetically());
        List<String> items = new ArrayList<>();
        for (IRide r : list)
            items.add(rideJson(r));
        return Json.array(items);
    }

    /** GET /api/rides/participants?pickup=X: riders of shared rides starting at X. */
    private static String participants(Map<String, String> q) {
        String pickup = q.get("pickup");
        if (pickup == null || pickup.isBlank())
            throw new ApiError(400, "Give the pickup location, e.g. ?pickup=RiyadhSouth");
        List<String> items = new ArrayList<>();
        for (IRider r : toList(system.getSharedRideParticipants(pickup)))
            items.add(riderJson(r));
        return Json.array(items);
    }

    /**
     * POST /api/rides with {type: PRIVATE|SHARED, pickupLocation, pickupTime,
     * dropoffTime, dropoffLocation, driverId, riderIds: [..]}.
     * The system only answers true/false, so every rule is checked here first
     * to give the user a precise reason.
     */
    private static Reply addRide(Map<String, Object> body) {
        String type = textField(body, "type").toUpperCase();
        if (!type.equals("PRIVATE") && !type.equals("SHARED"))
            throw new ApiError(400, "The ride type must be PRIVATE or SHARED.");
        String pickupLocation = textField(body, "pickupLocation");
        String dropoffLocation = textField(body, "dropoffLocation");
        IDateTime pickup = dateField(body, "pickupTime");
        IDateTime dropoff = dateField(body, "dropoffTime");
        int driverId = intField(body, "driverId");
        int[] riderIds = intArrayField(body, "riderIds");

        // Same rules as RideSharingSystem.schedule*, checked one by one
        if (pickup.compareTo(dropoff) >= 0)
            throw new ApiError(400, "The pickup time must be before the drop-off time.");
        if (type.equals("PRIVATE") && riderIds.length != 1)
            throw new ApiError(400, "A private ride needs exactly 1 rider.");
        if (type.equals("SHARED") && riderIds.length < 2)
            throw new ApiError(400, "A shared ride needs at least 2 riders.");
        for (int i = 0; i < riderIds.length; i++)
            for (int j = 0; j < i; j++)
                if (riderIds[i] == riderIds[j])
                    throw new ApiError(400, "Rider " + riderIds[i] + " is listed twice.");

        IDriver driver = system.searchDriverById(driverId);
        if (driver == null)
            throw new ApiError(404, "No driver with ID " + driverId + ".");
        IRide busy = findConflict(driver, pickup, dropoff);
        if (busy != null)
            throw new ApiError(409, "Schedule conflict: driver " + driver.getName()
                    + " already has " + describe(busy) + ".");
        for (int id : riderIds) {
            IRider rider = system.searchRiderById(id);
            if (rider == null)
                throw new ApiError(404, "No rider with ID " + id + ".");
            busy = findConflict(rider, pickup, dropoff);
            if (busy != null)
                throw new ApiError(409, "Schedule conflict: rider " + rider.getName()
                        + " already has " + describe(busy) + ".");
        }

        boolean ok = type.equals("PRIVATE")
                ? system.schedulePrivateRide(pickupLocation, pickup, dropoff, dropoffLocation, riderIds[0], driverId)
                : system.scheduleSharedRide(pickupLocation, pickup, dropoff, dropoffLocation, riderIds, driverId);
        if (!ok)
            throw new ApiError(409, "The ride was rejected by the system.");

        // The new ride is the newest entry in the driver's history: find it by highest ID
        IRide created = null;
        for (IRide r : toList(driver.getRideHistory()))
            if (created == null || r.getRideId() > created.getRideId())
                created = r;
        return new Reply(201, rideJson(created));
    }

    /** Returns a ride in this person's history that overlaps [pickup, dropoff), or null. */
    private static IRide findConflict(IPerson person, IDateTime pickup, IDateTime dropoff) {
        for (IRide r : toList(person.getRideHistory()))
            if (pickup.compareTo(r.getDropoffTime()) < 0 && r.getPickupTime().compareTo(dropoff) < 0)
                return r;
        return null;
    }

    /** Short text for error messages, e.g. "ride #3 (RiyadhSouth, 10/28/2026 08:45-10:15)". */
    private static String describe(IRide r) {
        return "ride #" + r.getRideId() + " from " + r.getPickupLocation() + ", "
                + r.getPickupTime().format() + " to " + r.getDropoffTime().format();
    }

    /** GET /api/summary: record counts for the page header. */
    private static String summary() {
        int shared = 0;
        List<IRide> rides = toList(system.getAllRidesAlphabetically());
        for (IRide r : rides)
            if (r instanceof ISharedRide)
                shared++;
        return new Json.Obj()
                .put("riders", toList(system.getAllRiders()).size())
                .put("drivers", toList(system.getAllDrivers()).size())
                .put("rides", rides.size())
                .put("sharedRides", shared)
                .put("privateRides", rides.size() - shared)
                .toString();
    }

    // =====================================================================
    // JSON encoding of the Phase 1 objects
    // =====================================================================

    private static String riderJson(IRider r) {
        return new Json.Obj()
                .put("id", r.getId())
                .put("name", r.getName())
                .put("email", r.getEmail())
                .put("phone", r.getPhoneNumber())
                .put("homeCity", r.getHomeCity())
                .put("rideCount", toList(r.getRideHistory()).size())
                .toString();
    }

    private static String driverJson(IDriver d) {
        return new Json.Obj()
                .put("id", d.getId())
                .put("name", d.getName())
                .put("phone", d.getPhoneNumber())
                .put("plate", d.getVehiclePlate())
                .put("vehicleType", d.getVehicleType().name())
                .put("rideCount", toList(d.getRideHistory()).size())
                .toString();
    }

    /** A rider reference inside a ride: only ID and name. */
    private static String personRef(IPerson p) {
        return new Json.Obj().put("id", p.getId()).put("name", p.getName()).toString();
    }

    private static String rideJson(IRide r) {
        List<String> riders = new ArrayList<>();
        if (r instanceof IPrivateRide p)
            riders.add(personRef(p.getRider()));
        else
            for (IRider x : toList(((ISharedRide) r).getParticipants()))
                riders.add(personRef(x));
        return new Json.Obj()
                .put("rideId", r.getRideId())
                .put("type", r instanceof ISharedRide ? "SHARED" : "PRIVATE")
                .put("pickupLocation", r.getPickupLocation())
                .put("pickupTime", r.getPickupTime().format())
                .put("dropoffTime", r.getDropoffTime().format())
                .put("dropoffLocation", r.getDropoffLocation())
                .putRaw("driver", personRef(r.getDriver()))
                .putRaw("riders", Json.array(riders))
                .toString();
    }

    // =====================================================================
    // Helpers: the course LinkedList, request parsing, responses
    // =====================================================================

    /** Copies a course LinkedList into a java.util.List (standard last()-then-retrieve traversal). */
    private static <T> List<T> toList(LinkedList<T> list) {
        List<T> out = new ArrayList<>();
        if (list.empty())
            return out;
        list.findFirst();
        while (!list.last()) {
            out.add(list.retrieve());
            list.findNext();
        }
        out.add(list.retrieve());
        return out;
    }

    /** A list with one element, or empty if x is null (for ID/email/plate lookups). */
    private static <T> List<T> single(T x) {
        List<T> out = new ArrayList<>();
        if (x != null)
            out.add(x);
        return out;
    }

    private static int parseId(String text, String what) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new ApiError(400, "The " + what + " ID must be a whole number.");
        }
    }

    private static VehicleType parseVehicleType(String text) {
        try {
            return VehicleType.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, "Unknown vehicle type '" + text + "'. Use SEDAN, LUXURY_SEDAN, SUV or VAN.");
        }
    }

    /** Reads the request body as a JSON object. */
    @SuppressWarnings("unchecked")
    private static Map<String, Object> readBody(HttpExchange ex) throws IOException {
        String text;
        try (InputStream in = ex.getRequestBody()) {
            text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        Object value;
        try {
            value = Json.parse(text);
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, e.getMessage());
        }
        if (!(value instanceof Map))
            throw new ApiError(400, "The request body must be a JSON object.");
        return (Map<String, Object>) value;
    }

    /** A required, non-empty text field (trimmed). Numbers are accepted too. */
    private static String textField(Map<String, Object> body, String name) {
        Object v = body.get(name);
        String s = v == null ? "" : (v instanceof Double d && d == Math.floor(d) ? "" + d.longValue() : v.toString());
        s = s.trim();
        if (s.isEmpty())
            throw new ApiError(400, "The field '" + name + "' is required.");
        if (s.contains(","))
            throw new ApiError(400, "The field '" + name + "' must not contain commas (the data is CSV).");
        return s;
    }

    /** A required whole-number field, given as a JSON number or a numeric string. */
    private static int intField(Map<String, Object> body, String name) {
        Object v = body.get(name);
        if (v instanceof Double d && d == Math.floor(d) && Math.abs(d) < Integer.MAX_VALUE)
            return d.intValue();
        if (v instanceof String s) {
            try {
                return Integer.parseInt(s.trim());
            } catch (NumberFormatException ignored) {
                // fall through to the error below
            }
        }
        throw new ApiError(400, "The field '" + name + "' must be a whole number.");
    }

    /** A required array of whole numbers. */
    private static int[] intArrayField(Map<String, Object> body, String name) {
        if (!(body.get(name) instanceof List<?> list) || list.isEmpty())
            throw new ApiError(400, "The field '" + name + "' must be a non-empty list of rider IDs.");
        int[] out = new int[list.size()];
        for (int i = 0; i < out.length; i++) {
            Map<String, Object> wrap = new HashMap<>();
            wrap.put(name, list.get(i));
            out[i] = intField(wrap, name);
        }
        return out;
    }

    /** A required date/time field in the exact format MM/DD/YYYY HH:MM. */
    private static IDateTime dateField(Map<String, Object> body, String name) {
        String s = textField(body, name);
        if (!s.matches(DATE_PATTERN))
            throw new ApiError(400, "The field '" + name + "' must look like 10/28/2026 08:45 (MM/DD/YYYY HH:MM).");
        try {
            return DateTime.parse(s);
        } catch (IllegalArgumentException e) {
            throw new ApiError(400, "The field '" + name + "' is not a real date/time: " + e.getMessage() + ".");
        }
    }

    /** Parses "a=1&b=x%20y" into a map (empty values are dropped). */
    private static Map<String, String> parseQuery(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty())
            return map;
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            if (eq <= 0)
                continue;
            String key = URLDecoder.decode(pair.substring(0, eq), StandardCharsets.UTF_8);
            String value = URLDecoder.decode(pair.substring(eq + 1), StandardCharsets.UTF_8).trim();
            if (!value.isEmpty())
                map.put(key, value);
        }
        return map;
    }

    private static void addCorsHeaders(HttpExchange ex) {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static void send(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type);
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(body);
        }
    }

    // =====================================================================
    // Static files (the web page)
    // =====================================================================

    /** Serves files from web/; "/" gives index.html. Blocks paths outside web/. */
    private static void handleStatic(HttpExchange ex) throws IOException {
        if (!ex.getRequestMethod().equals("GET") && !ex.getRequestMethod().equals("HEAD")) {
            send(ex, 405, "text/plain", "Method not allowed".getBytes(StandardCharsets.UTF_8));
            return;
        }
        String path = URLDecoder.decode(ex.getRequestURI().getRawPath(), StandardCharsets.UTF_8);
        if (path.endsWith("/"))
            path += "index.html";
        Path file = webRoot.resolve(path.substring(1)).normalize();
        if (!file.startsWith(webRoot) || !Files.isRegularFile(file)) {
            send(ex, 404, "text/plain; charset=utf-8", "Not found".getBytes(StandardCharsets.UTF_8));
            return;
        }
        send(ex, 200, contentType(file.toString()), Files.readAllBytes(file));
    }

    private static String contentType(String name) {
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css"))  return "text/css; charset=utf-8";
        if (name.endsWith(".js"))   return "text/javascript; charset=utf-8";
        if (name.endsWith(".svg"))  return "image/svg+xml";
        if (name.endsWith(".png"))  return "image/png";
        if (name.endsWith(".ico"))  return "image/x-icon";
        return "application/octet-stream";
    }
}
