# Report, question 2: BSTs inside BSTs

Notation: n riders; d distinct names; c distinct home cities; k riders sharing the name (or city) in question;
h<sub>d</sub> the height of the outer name BST (d keys); h<sub>k</sub> the height of the inner BST (k keys).
Comparing two strings takes O(L) for names of length L. Names are short and bounded, so we count it as O(1).
One BST step is one `compareTo` plus one pointer move.

## Structure

`ridersByName` is an `IBST<String, IBST<Integer, IRider>>`. The outer BST has one node per **distinct** name,
so it has d keys, not n. The data of each outer node is an inner BST of the riders with that name, keyed by rider ID.
The inner BSTs hold k<sub>1</sub> + k<sub>2</sub> + ... + k<sub>d</sub> = n riders in total, and they hold references to the same
`IRider` objects as `ridersById`, never copies.

## `searchRidersByName(fullName)`

| Step | Code | Worst case |
| --- | --- | --- |
| 1. Find the name in the outer BST | `ridersByName.findKey(fullName)` | O(h<sub>d</sub>) |
| 2. Get the inner BST | `ridersByName.retrieve()` | O(1) |
| 3. List its riders in ID order | `inner.inOrder()` | O(k) |
| **Total** | | **O(h<sub>d</sub> + k)** |

- Balanced outer BST: h<sub>d</sub> = O(log d), so the total is **O(log d + k)**.
- Degenerate outer BST (a chain): h<sub>d</sub> = d, so the total is **O(d + k)**, and since d ≤ n and k ≤ n this is O(n).
- If the name does not exist, step 1 fails and an empty list is returned: O(h<sub>d</sub>).

The result is sorted by ID without any sorting, because an in-order traversal of a BST keyed by ID visits the keys in increasing order.

## Removing one rider from the name index

This is `removeNested(ridersByName, name, riderId)`.

| Step | Code | Worst case |
| --- | --- | --- |
| 1. Find the name in the outer BST | `index.findKey(key)` | O(h<sub>d</sub>) |
| 2. Remove the ID from the inner BST | `inner.removeKey(id)` | O(h<sub>k</sub>) |
| 3. If the inner BST is now empty, remove the name from the outer BST | `index.removeKey(key)` | O(h<sub>d</sub>) |
| **Total** | | **O(h<sub>d</sub> + h<sub>k</sub>)** |

- Both balanced: **O(log d + log k)**.
- Both degenerate: **O(d + k)**, which is O(n).
- Step 3 happens only when k = 1 (the last rider with that name), and then h<sub>k</sub> = 1, so it does not change the bound.

Removing a rider with `removeRider` does the same for the city index and also removes the rider from the ID index.
The total is O(h<sub>n</sub> + (h<sub>d</sub> + h<sub>k</sub>) + (h<sub>c</sub> + h<sub>k'</sub>)), plus the cost of cancelling the rider's rides.

## What if the outer BST stored a LinkedList of riders instead of an inner BST?

| Operation | Inner BST | LinkedList (kept sorted by ID) | Change |
| --- | --- | --- | --- |
| Search riders by name | O(h<sub>d</sub> + k) | O(h<sub>d</sub> + k), or O(h<sub>d</sub>) if the list itself is returned | no change (a copy of the list costs O(k) either way) |
| Add a rider to an existing name | O(h<sub>d</sub> + h<sub>k</sub>) | O(h<sub>d</sub> + k): walk the list to find the sorted position and to reject a duplicate ID | h<sub>k</sub> becomes k |
| Remove a rider from a name | O(h<sub>d</sub> + h<sub>k</sub>) | O(h<sub>d</sub> + k): scan the list for the ID, then unlink | h<sub>k</sub> becomes k |
| Same two operations on the home-city index | O(h<sub>c</sub> + h<sub>k</sub>) | O(h<sub>c</sub> + k) | h<sub>k</sub> becomes k |

So the slower operations are **add and remove** (and the cascade in `removeRider`, which uses remove). Each one gets slower
by the factor k / h<sub>k</sub>. When the inner BSTs are balanced this is k / log k: for example a city with k = 7 riders costs about 7 steps
instead of about 3. When the inner BST is a chain (h<sub>k</sub> = k) there is no difference at all. This is exactly what happens
with our data. The CSV lists riders in increasing ID order, so every inner BST is built from ascending IDs and becomes a chain.
Search by name is not slower, because reading all k riders costs O(k) in both designs.

The gain from the inner BST grows with k, so it matters most for non-unique fields with many repeats, such as a home city.

## Our data

riders_100.csv has n = 100 riders, d = 96 distinct names (the largest group has k = 2: Aisha Al-Farhan, Mohammed Al-Otaibi,
Haya Al-Dosari and Karim Al-Zubaidi appear twice) and c = 28 distinct home cities (the largest group is KhobarSouth with k = 7).
With these sizes the inner BSTs are tiny, so the name index behaves almost like a unique index, while the city index is where the inner BST pays off most.

# Class diagram

![Class diagram of the Phase 2 system](class-diagram.png)

Colors show who owns each class: yellow Rayan, green Member C, red Member B. Light blue boxes are the given interfaces.
Dashed arrows with a hollow head mean "implements", solid arrows with a hollow head mean "extends",
and a filled diamond means the class at the diamond owns the other one.
