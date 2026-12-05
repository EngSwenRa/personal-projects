# Sports Facility Management

**Live demo:** <https://sports-facility-booking-w9vh.onrender.com>

The demo runs on a free instance, so the first visit can take about a minute while it wakes up.

Booking for a football pitch and two padel courts: the original Java Swing desktop program, and a web app that
installs on an iPhone.

Started as a course team project; the web app was added afterwards.

![Demo](docs/demo.gif)

## نبذة بالعربية

تطبيق ويب لحجز ملعب كرة قدم وملعبي بادل، بثلاث خطوات: اختيار الملعب، ثم الوقت والمعدات، ثم تذكرة برمز QR.
الواجهة عربية (من اليمين إلى اليسار) وإنجليزية، مع وضع فاتح وداكن، ويمكن إضافتها إلى الشاشة الرئيسية في الآيفون.

- الأسعار بالساعة: كرة القدم 90 ريالًا (حتى 12 لاعبًا)، البادل الداخلي 120، البادل الخارجي 100.
- المعدات: كرة قدم 10، قمصان تدريب 5، مضرب بادل 20، كرات بادل 5.
- الحجز من اليوم وحتى 30 يومًا (بتوقيت الرياض)، من ساعة إلى 4 ساعات، دون تجاوز منتصف الليل، وبحد أعلى 3 حجوزات قادمة.
- الإلغاء متاح للعميل حتى ساعتين قبل البداية، وللمدير في أي وقت.
- فاتورة PDF بالعربية، وملف تقويم، ولوحة إدارة بتقارير ورسوم بيانية وتصدير CSV.

للتشغيل محليًا:

```bash
cd web
./mvnw verify
DEMO_MODE=true java -jar target/app.jar
```

ثم افتح <http://localhost:8080>.

## Documentation

Every method is commented in the code. Method-by-method explanations in Arabic:

- [Web app](docs/METHODS-web.md)
- [Desktop app](docs/METHODS-desktop.md)

## Features

- Three-step booking: pitch, then date, time, duration and equipment, then a ticket with a QR code. The total is
  computed on the server.
- Rules: dates from today to 30 days ahead (Asia/Riyadh), start times 08:00 to 23:00, 1 to 4 hours, not past
  midnight, not in the past, equipment of the matching sport (1 to 4 of each), at most 3 upcoming bookings per
  customer. Two confirmed bookings of one pitch never overlap; a conflict answers with HTTP 409.
- Rates are copied into each booking, so later price changes do not alter it.
- Customers cancel their own bookings up to 2 hours before the start; administrators cancel any booking.
- PDF invoice with shaped, right-to-left Arabic, and a calendar (`.ics`) file.
- Administration: dashboard, reservations, customers, ticket verification by signed code, and reports (revenue per
  day, occupancy per pitch, busiest hours) as server-rendered SVG with CSV export.
- Arabic (default) and English, light, dark and system themes, phone and desktop layouts.
- Installable web app with an offline page.

| Pitch | SAR per hour | Equipment (SAR per hour) |
| --- | --- | --- |
| Football pitch, up to 12 players | 90 | ball 10, bibs 5 |
| Indoor padel court | 120 | racket 20, padel balls 5 |
| Outdoor padel court | 100 | racket 20, padel balls 5 |

## Screenshots

| Choose a pitch | Time and equipment | Ticket | Dark theme |
| --- | --- | --- | --- |
| ![Step 1](docs/screenshots/mobile-ar-step1.png) | ![Step 2](docs/screenshots/mobile-ar-step2.png) | ![Step 3](docs/screenshots/mobile-ar-step3.png) | ![Dark](docs/screenshots/mobile-ar-dark.png) |

![Booking on a desktop](docs/screenshots/desktop-booking.png)

![Reports](docs/screenshots/admin-reports.png)

<img src="docs/screenshots/invoice.png" alt="Arabic invoice" width="420">

A short video is in [`docs/demo.mp4`](docs/demo.mp4).

## Web app

Spring Boot 3.5 on Java 21 with Thymeleaf and Spring Security. There is no database: data is kept in JSON files
(`catalog.json`, `customers.json`, `reservations.json`) in `DATA_DIR`. Writes are atomic, one read/write lock
guards the data, a failed write changes nothing, and a corrupt file stops the start-up without being overwritten.
Run **one instance** per data directory. The domain classes of the desktop program were ported to
`web/src/main/java/com/sportsfacility/domain`.

### Run locally

You need JDK 21. Maven is downloaded by the wrapper.

```bash
cd web
./mvnw verify                          # build and tests
DEMO_MODE=true java -jar target/app.jar
```

Open <http://localhost:8080>. In demo mode the sign-in page shows these accounts, and sample bookings are created:

| Role | E-mail | Password |
| --- | --- | --- |
| Customer | `customer@demo.example` | `DemoCustomer#2026` |
| Administrator | `admin@demo.example` | `DemoAdmin#2026` |

Without demo mode:

```bash
TICKET_SECRET="$(openssl rand -base64 32)" \
ADMIN_EMAIL=admin@example.com ADMIN_PASSWORD='choose-a-long-password' \
java -jar target/app.jar
```

Keep the same `TICKET_SECRET` between restarts, otherwise issued tickets no longer verify.

### Browser check, screenshots and video

These use an installed Google Chrome. `media.js` also needs `ffmpeg` and `pdftoppm`.

```bash
cd web && ./mvnw verify
cd e2e && npm ci
node check.js    # full flow at 390x844 and 1280x800
node media.js    # rewrites ../../docs
```

### Docker

```bash
cd web
docker build -t pitch-booking .
docker run --rm -p 8080:8080 -e DEMO_MODE=true pitch-booking
```

For real use pass `TICKET_SECRET`, `ADMIN_EMAIL` and `ADMIN_PASSWORD`, and mount a volume at `/app/data`. The
container runs as user 10001, which must be able to write to the volume. The image build skips tests.

### Deploy on Render

1. Push the repository to GitHub.
2. In Render choose **New > Blueprint** and select the repository. `render.yaml` at the repository root builds
   `sports-facility-management/web` with Docker, turns demo mode on and generates `TICKET_SECRET`.
3. Apply, wait for the health check (`/actuator/health`), and open the service address.

The blueprint is a **public demo**: anyone can sign in as the demo administrator and see what visitors enter. The
free plan has no persistent disk, so data is lost when the service restarts or sleeps. For real use, set
`DEMO_MODE=false`, set `ADMIN_EMAIL` and `ADMIN_PASSWORD`, attach a persistent disk at `/app/data` (a paid
feature), and start from an empty disk.

### Environment variables

| Variable | Default | Purpose |
| --- | --- | --- |
| `PORT` | `8080` | HTTP port |
| `DATA_DIR` | `data` (`/app/data` in Docker) | Where the JSON files live |
| `DEMO_MODE` | `false` | Demo accounts, sample bookings and a banner |
| `TICKET_SECRET` | none | At least 32 characters; required unless demo mode is on |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | none | Creates or updates an administrator at start-up (set both) |
| `APP_BASE_URL` | `RENDER_EXTERNAL_URL`, else the request address | Address written into ticket QR codes |
| `COOKIE_SECURE` | `false` | Set `true` behind HTTPS |
| `FORWARD_HEADERS_STRATEGY` | `none` | Set `native` behind a reverse proxy |

### Install on an iPhone

1. Open the site (served over HTTPS) in Safari.
2. Tap the Share button.
3. Choose **Add to Home Screen**, then **Add**.

The app then opens full screen from its icon. You need a connection to book; offline it shows a short notice.

### Security notes

- Passwords: at least 10 characters and at most 72 bytes, stored with BCrypt (cost 12).
- CSRF protection on every form; a Content Security Policy without inline scripts or styles.
- Another customer's ticket, invoice or calendar file answers 404; administration pages answer 403 to customers.
- Failed sign-ins are limited to 5 per address and client, and 30 per client, in 15 minutes.
- Tickets carry an HMAC-SHA256 signature. The verification page also shows whether the booking is cancelled,
  over, or for another day. It does not record entry, so check the date and compare the holder.
- The service worker stores only public static files, never pages.
- Outside demo mode no default administrator exists, and demo accounts left in the data cannot sign in.
- Not included: e-mail verification, password reset, a limit on new registrations, payments. Sessions and
  sign-in limits are held in memory and reset on restart.
- Data files contain names, e-mail addresses and password hashes; protect `DATA_DIR` and its backups.

## Original desktop application

A Java Swing program that manages customers and reservations for football pitches and padel courts. It needs
JDK 21 and no libraries. Run these commands in this folder.

- `src` - program sources (entry point: `MainFrame`)
- `test` - tests
- `build` - compiled classes and test screenshots (not committed)

```bash
mkdir -p build/classes build/screenshots
javac -Xlint:all -d build/classes src/*.java test/*.java
java -cp build/classes MainFrame
```

Data is saved to `customers.dat` and `reservations.dat` in the folder you run the program from. They are loaded
automatically at startup if they exist. If loading fails (a damaged file, or only one of the two), the program warns
you, and saving over the files then asks for confirmation and first copies them to `*.backup-<date>-<time>.dat`.

Logic tests (no display needed):

```bash
java -Djava.awt.headless=true -cp build/classes HeadlessTests
```

GUI tests (need a display), which write screenshots to `build/screenshots`:

```bash
java -cp build/classes GuiTest
# on a Linux machine without a screen
xvfb-run -a -s "-screen 0 1280x900x24" java -cp build/classes GuiTest
```

## Fonts and libraries

| Component | License |
| --- | --- |
| Readex Pro font (web files from `@fontsource/readex-pro`; static TTF instances made from the Google Fonts variable font) | SIL Open Font License 1.1, see [web fonts](web/src/main/resources/static/fonts/LICENSE.txt) and [PDF fonts](web/src/main/resources/fonts/OFL.txt) |
| Spring Boot, Spring Framework, Spring Security | Apache 2.0 |
| Thymeleaf, Jackson, Hibernate Validator, Apache Tomcat | Apache 2.0 |
| Logback | EPL 1.0 or LGPL 2.1 |
| SLF4J | MIT |
| ZXing (QR codes) | Apache 2.0 |
| Apache PDFBox (PDF files) | Apache 2.0 |
| Maven Wrapper | Apache 2.0 |
| JUnit (tests) | EPL 2.0 |
| AssertJ (tests), Playwright (browser check) | Apache 2.0 |
