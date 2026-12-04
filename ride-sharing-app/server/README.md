# server/: JSON API for the ride-sharing system

A small Java HTTP server (JDK only, `com.sun.net.httpserver`) that wraps the Phase 1
`RideSharingSystem` from `src/` without changing it. It also serves the web page in `web/`.

## Run

From the repo root (needs JDK 21 or newer):

```bash
./run-server.sh          # port 8080
./run-server.sh 9090     # another port
```

The script compiles `src/*.java` and `server/src/*.java` into `server/build/`, then loads
`riders_100.csv`, `drivers_30.csv` and `rides_40.csv` (in that order) and prints how many records
each gave. Data lives in memory only: changes are lost when the server stops.

## Endpoints

All answers are JSON. Errors are `{"error": "message"}` with status 400 (bad input),
404 (unknown ID), 409 (duplicate or schedule conflict) or 405. CORS is open (`*`).

| Method | Path | Menu option |
|---|---|---|
| GET | `/api/summary` | record counts |
| GET | `/api/riders` | 1. list all riders |
| GET | `/api/riders?city=RiyadhSouth` | 2. riders by home city |
| GET | `/api/riders?name=Rakan%20Al-Zahrani` | 3. riders by full name |
| GET | `/api/riders?id=1`, `?email=...` | look-ups |
| POST | `/api/riders` `{id,name,email,phone,homeCity}` | 4. add rider |
| DELETE | `/api/riders/{id}` | remove rider (cascade) |
| GET | `/api/drivers`, `?type=SUV`, `?id=3`, `?plate=PWO2326` | 5, 6. list / search drivers |
| POST | `/api/drivers` `{id,name,phone,plate,vehicleType}` | 7. add driver |
| DELETE | `/api/drivers/{id}` | remove driver (deletes their rides) |
| GET | `/api/rides` | 8. all rides A to Z by pickup |
| GET | `/api/rides?pickup=RiyadhSouth` | 9. rides by pickup location |
| GET | `/api/rides?rider=Rakan%20Al-Zahrani` | 10. rides by rider name |
| GET | `/api/rides/participants?pickup=RiyadhSouth` | 11. shared ride participants |
| POST | `/api/rides` `{type,pickupLocation,pickupTime,dropoffTime,dropoffLocation,driverId,riderIds}` | 12. add ride |

`type` is `PRIVATE` (exactly 1 rider) or `SHARED` (2 or more). Times use `MM/DD/YYYY HH:MM`.
The Phase 1 system only answers true or false when scheduling, so the server checks each rule
first and reports the exact reason, e.g.
`Schedule conflict: driver Talal Al-Farhan already has ride #1 from RiyadhSouth, 10/28/2026 08:45 to 10/28/2026 10:15.`

Example:

```bash
curl -X POST localhost:8080/api/rides -H 'Content-Type: application/json' \
  -d '{"type":"SHARED","pickupLocation":"RiyadhSouth","pickupTime":"12/02/2026 09:00","dropoffTime":"12/02/2026 10:00","dropoffLocation":"Jeddah","driverId":4,"riderIds":[3,5]}'
```

## Files

- `src/RideApiServer.java`: start-up, routing, handlers, static files.
- `src/Json.java`: hand-written JSON writer (with string escaping) and parser.
