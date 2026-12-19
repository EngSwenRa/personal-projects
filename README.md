# Personal Projects

Rayan Alharbi, software engineering student at King Saud University.
This repository collects the projects I built for my courses and on my own.

| Project | What it is | Tech |
| --- | --- | --- |
| [sports-facility-management](sports-facility-management) | Booking system for a football pitch and two padel courts: a Java Swing desktop program plus a web app that installs on an iPhone. [Live demo](https://sports-facility-booking-w9vh.onrender.com) | Java, Spring Boot, Docker, Render |
| [ride-sharing-app](ride-sharing-app) | Ride-sharing system with a JDK-only Java JSON server, a web page and a SwiftUI iPhone app on top of a linked-list core | Java, SwiftUI, HTML/JS |
| [ride-sharing-adv](ride-sharing-adv) | Ride-sharing system rebuilt on a generic binary search tree written from scratch, with nine indexes, nested trees for non-unique keys and a complexity write-up | Java, data structures |
| [happy-eid](happy-eid) | Arabic right-to-left Eid greeting card website, a gift for my father | HTML, CSS |

## Highlights

- **Data structures from scratch:** `BST<K,T>`, linked lists and nested indexes written without `java.util` collections, with measured tree heights and Big-O analysis in `ride-sharing-adv/docs`.
- **Shipped product:** the booking app is deployed from this repository with a Dockerfile and a Render blueprint, and has an Arabic/English interface, QR tickets, PDF invoices and an admin dashboard.
- **Tests:** plain-Java test suite for the BST ride-sharing system; end-to-end checks for the booking web app.
- **Mobile:** an installable iPhone web app and a native SwiftUI client.

Each folder has its own README with build and run instructions.
