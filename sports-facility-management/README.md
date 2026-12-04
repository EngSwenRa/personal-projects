# Sports Facility Management System - Phase 2

CSC 113 project: a Java Swing program that manages customers and reservations
for football pitches and padel courts. It needs JDK 21 and no libraries.

## Folders

- `src` - program sources (entry point: `MainFrame`)
- `test` - tests
- `build` - compiled classes and test screenshots (not committed)

## Build

```bash
mkdir -p build/classes build/screenshots
javac -Xlint:all -d build/classes src/*.java test/*.java
```

## Run

```bash
java -cp build/classes MainFrame
```

Data is saved to `customers.dat` and `reservations.dat` in the folder you run
the program from. They are loaded automatically at startup if they exist.

## Test

Logic tests (no display needed):

```bash
java -Djava.awt.headless=true -cp build/classes HeadlessTests
```

GUI tests (need a display):

```bash
java -cp build/classes GuiTest
```

On a Linux machine without a screen:

```bash
xvfb-run -a -s "-screen 0 1280x900x24" java -cp build/classes GuiTest
```

The GUI tests write screenshots to `build/screenshots`.
