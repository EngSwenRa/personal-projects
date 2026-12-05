# Worst-case running times

These bounds are derived from the code in `src/`. The linked-list column refers to the version in
`../ride-sharing-app/src`.

## Notation

| Symbol | Meaning |
| --- | --- |
| n, m, r | number of riders, drivers, rides |
| k | number of results, or of records sharing the searched key |
| s | rides in one person's schedule (s <= r) |
| p | riders on one ride (p <= n) |
| L | lines in a CSV file |

The trees are not self-balancing, so in the worst case a tree with x keys is a chain of height x.
Comparing two strings, dates or time slots is counted as O(1).

## Building blocks

| Operation | Cost (h = height, x = keys) |
| --- | --- |
| `BST.findKey`, `insert`, `removeKey`, `nbKeyComp` | O(h), worst O(x) |
| `BST.inOrder` | O(x) |
| `BST.rangeSearch` | O(h + k) |
| `BST.size` | O(1) |
| `BST.height` | O(x) |
| `LinkedList.insert` (after the current node) | O(1) |

## System methods

| Method | BST version, worst case | Linked-list version, worst case |
| --- | --- | --- |
| `loadRidersFromCSV` | O(L(n + L)) | O(L(n + L)) |
| `loadDriversFromCSV` | O(L(m + L)) | O(L(m + L)) |
| `loadRidesFromCSV` | one scheduling call per line: O(L(n + m + r + L)) when p is bounded | same bound |
| `addRider` | O(n) | O(n) (also checks that the email is unique) |
| `searchRiderById` | O(n); O(log n) if balanced | O(n) |
| `searchRidersByName`, `searchRidersByHomeCity` | O(n); O(log n + k) if balanced | O(n) |
| `getAllRiders` | O(n) | O(n) |
| `removeRider` | O(n + s(r + p + s)) | O(n + s(r + p + s)) |
| `nbKeyCompRiderById` | O(n) | no equivalent |
| `addDriver` | O(m) | O(m) |
| `searchDriverById` | O(m); O(log m) if balanced | O(m) |
| `searchDriversByVehicleType` | O(k), at most O(m): the outer tree has at most 4 keys | O(m) |
| `getAllDrivers` | O(m) | O(m) |
| `removeDriver` | O(m + s(r + ps)) | O(m + s(r + ps)) |
| `findAvailableDrivers` | O(m + r): each driver of the type costs one `findKey` in their own schedule | no equivalent |
| `schedulePrivateRide` | O(n + m + r) | O(n + m + r) |
| `scheduleSharedRide` | O(m + r + p(n + s + p)) | O(m + r + p(n + s + p)) |
| `cancelRide` | O(r + ps) | no public method; the private `deleteRide` is O(r + ps) |
| `searchRidesByPickupLocation` | O(r); O(log r + k) if balanced | O(r) |
| `searchRidesByRiderName` | O(n + Tu), see below | O(r + P), P = all ride participations |
| `getSharedRideParticipants` | by ride ID: O(r + p); O(log r + p) if balanced | by pickup location: O(r + Pu), u = distinct riders collected |
| `getAllRidesAlphabetically` | O(r) | O(r) (the list is kept sorted) |
| `searchRidesByPickupTimeRange` | O(r); O(log r + k) if balanced | no equivalent; a list scan would be O(r) before any sorting |
| `indexSize` | O(1) | no equivalent |
| `indexHeight` | O(x) for an index with x keys | no equivalent |

## Where the bounds come from

- **Adding** a rider or driver searches or inserts in each of its three indexes. Each step is bounded by the height of one tree.
- **Scheduling** looks up the driver and riders by ID, calls `findKey` on each schedule (overlapping time slots compare
  as equal, so one search finds a conflict), then inserts into the schedules and the three ride indexes. A shared ride also
  inserts each of its p riders into a temporary tree (to reject repeats) and into the participant tree, each O(p) at worst.
- **`cancelRide`** removes the ride from three indexes, O(r), and from the schedule of the driver and of each of the p riders, O(s) each.
- **`removeRider`** takes a snapshot of the rider's s rides and, for each one, leaves it or cancels it. **`removeDriver`**
  cancels all s rides. Both then delete the person from their three indexes. A ride cancelled by `removeRider` has at most
  one rider left, while one cancelled by `removeDriver` may have up to p.
- **`searchRidesByRiderName`** finds the riders with the name, walks their schedules (T entries in total) and inserts each
  ride into a temporary tree keyed by ride ID, which holds u distinct rides. A chain costs O(u) per insertion, a balanced tree O(log u).
  The linked-list version scans every ride once instead, so it can be cheaper when the temporary tree degenerates.

## BST version against linked lists

In the worst case most operations have the same order in both versions, because a degenerate tree behaves like a list.
The trees help when they are reasonably shallow: searches by key drop from a full scan to a walk down one path, and a time
slot conflict is found with one search of the schedule instead of a scan of the whole ride history.

## Measured index shapes

Taken from a run after loading the three CSV files (100 riders, 30 drivers, 40 rides); menu option 6 prints the same table.
For nested indexes, size and height describe the outer tree. The minimum is the smallest height possible for that many keys.

| Index | Size | Height | Minimum |
| --- | ---: | ---: | ---: |
| `RIDERS_BY_ID` | 100 | 100 | 7 |
| `RIDERS_BY_NAME` | 96 | 13 | 7 |
| `RIDERS_BY_HOME_CITY` | 28 | 11 | 5 |
| `DRIVERS_BY_ID` | 30 | 30 | 5 |
| `DRIVERS_BY_PLATE` | 30 | 7 | 5 |
| `DRIVERS_BY_VEHICLE_TYPE` | 4 | 3 | 3 |
| `RIDES_BY_ID` | 40 | 40 | 6 |
| `RIDES_BY_PICKUP_LOCATION` | 24 | 11 | 5 |
| `RIDES_BY_PICKUP_TIME` | 40 | 10 | 6 |

The ID indexes of riders, drivers and rides are chains (height equal to size) because the CSV files list IDs in increasing
order, and ride IDs are assigned in increasing order. Searching rider 100 therefore visits all 100 nodes. The indexes keyed
by names, cities, plates, locations and pickup times receive keys in mixed order and are much shallower.
