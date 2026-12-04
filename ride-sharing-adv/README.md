# Ride-Sharing System (BST edition)

A console ride-sharing system in Java. Riders, drivers and rides are kept in nine indexes built on a generic
binary search tree (`BST<K,T>`) written from scratch, without the `java.util` collections.

It can:

- load riders, drivers and rides from CSV files;
- search and list riders, drivers and rides;
- schedule private and shared rides while preventing overlapping rides for any rider or driver;
- cancel rides, and remove riders or drivers together with the rides that depend on them;
- find the free drivers of a vehicle type, list rides in a pickup-time range, and report index sizes and heights.

The earlier linked-list version lives in [`../ride-sharing-app`](../ride-sharing-app).
[docs/complexity.md](docs/complexity.md) compares the two method by method.

## Layout

```text
src/                         Java sources
test/                        RideSharingSystemTest.java (plain Java, no libraries)
riders_100.csv               id,fullName,email,phone,homeCity
drivers_30.csv               id,fullName,phone,vehiclePlate,vehicleType
rides_40.csv                 TYPE,pickup,start,end,dropoff,driverId,riderId[;riderId...]
docs/complexity.md           Worst-case running times and measured index shapes
docs/report-q2.md            Notes on the nested (BST inside BST) indexes
docs/class-diagram.*         Class diagram (Graphviz source, SVG, PNG)
```

Dates are written `MM/DD/YYYY HH:MM`. `TYPE` is `PRIVATE` (one rider) or `SHARED` (two or more different riders).
Plates are 3 uppercase letters followed by 4 digits, and phone numbers are 10 digits.
A ride that starts exactly when another ends does not conflict with it.

## Build, run and test

Requires JDK 21 or newer. Run these from this directory, because the program and the tests read the CSV files
from the current directory.

```bash
mkdir -p bin
javac -Xlint:all -d bin src/*.java test/*.java
java -cp bin Main
java -cp bin RideSharingSystemTest     # exits with status 1 if a check fails
```

## Menu

| Option | Action |
| --- | --- |
| 1 | List all riders |
| 2 | Search for a rider by ID and show the number of key comparisons |
| 3 | Search for riders by home city |
| 4 | List all rides alphabetically by pickup location |
| 5 | Show the schedule of a rider or a driver |
| 6 | Show the size, height and minimal possible height of the nine indexes |
| 7 | Add a rider |
| 8 | List the rides whose pickup time is in a range (both ends included) |
| 9 | Find the available drivers of a vehicle type for a time slot |
| 10 | Schedule a private or shared ride |
| 11 | Cancel a ride |
| 12 | Remove a rider |
| 0 | Exit |

Invalid input is asked for again. The program also exits cleanly when the input ends.

Adding or removing drivers, searching riders by name, searching rides by pickup location or rider name, and listing
the participants of a shared ride are available in `RideSharingSystem` but have no menu option.
