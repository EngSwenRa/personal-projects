# web/: Ride Sharing web page

A single page in plain HTML, CSS and JavaScript (no build step, no frameworks).

## Open

1. Start the server from the repo root: `./run-server.sh`
2. Open <http://localhost:8080>

The Java server serves these files and the API from the same address.

## Features

- Tabs for **Riders**, **Drivers** and **Rides**, each with a table and the search options of the console menu:
  - Riders: all, by home city, by full name, by ID, by email.
  - Drivers: all, by vehicle type, by ID, by plate.
  - Rides: all (A to Z by pickup), by pickup location, by rider name, shared ride participants.
- "Add" forms with validation: 10-digit phone, plate `AAA1234`, vehicle type, date `MM/DD/YYYY HH:MM`,
  pickup before drop-off, 1 rider for a private ride and 2 or more for a shared one.
- Server errors (duplicate ID or email, schedule conflict, ...) are shown inside the form.
- Delete riders and drivers with a confirmation dialog (it explains the cascade). The Phase 1 system
  has no "delete one ride" operation, so rides are removed through their driver or rider.
- Responsive: on a phone the tables become cards. Light, dark or system theme (button at top right).
- Loading spinners and error messages with the reason.

## Files

- `index.html`: layout, tabs, dialogs.
- `styles.css`: colours (light/dark), layout, phone layout.
- `app.js`: API calls, rendering, validation.
