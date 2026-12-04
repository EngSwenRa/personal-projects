# CSC 212 Ride-Sharing System: Phase 2

Ride-sharing system in Java, rebuilt on generic binary search trees (`BST<K,T>`).
Phase 1 (linked lists) is a separate repository, and it must stay runnable because the report compares every method against it.

Course team project.

## Layout

```text
src/                         Java sources (BST, BSTNode, Person, Rider, interfaces, ...)
riders_100.csv               Data files (identical in both phases)
drivers_30.csv
rides_40.csv
docs/                        Report drafts and the class diagram
```

## Build

Requires JDK 21 or newer.

```bash
mkdir -p bin
javac -d bin src/*.java
```

`Main` and `RideSharingSystem` exist, but only the rider part is implemented. Run `java -cp bin Main` from the repository root. Drivers and rides print "not implemented yet" until those parts are finished.
