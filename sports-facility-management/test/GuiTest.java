// File: GuiTest.java
// Drives every action of the window. Needs a display (for example xvfb-run).
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.*;
import javax.imageio.ImageIO;
import javax.swing.*;

public class GuiTest {

    // What the window tried to show (instead of real pop-ups)
    static String lastMessage, lastResultTitle, lastResultText;
    static int lastMessageType;
    static int messageCount;
    static int confirmCount;
    static boolean confirmAnswer = true;

    static class TestFrame extends MainFrame {
        private static final long serialVersionUID = 1L;

        TestFrame(String customersFile, String reservationsFile) {
            super(customersFile, reservationsFile);
        }

        @Override
        protected void showMessage(String message, String title, int type) {
            lastMessage = message;
            lastMessageType = type;
            messageCount++;
        }

        /**
         * Counts the question and answers it without opening a dialog.
         *
         * @param message the question
         * @return the prepared answer
         */
        @Override
        protected boolean confirmOverwrite(String message) {
            confirmCount++;
            return confirmAnswer;
        }

        @Override
        protected void showResult(String title, String text) {
            lastResultTitle = title;
            lastResultText = text;
        }
    }

    static TestFrame frame;
    static final File SHOTS = new File("build/screenshots");

    /**
     * Drives the window through all tests and exits with an error code if any check fails.
     *
     * @param args not used
     * @throws Exception if a test cannot be run
     */
    public static void main(String[] args) throws Exception {
        SHOTS.mkdirs();
        Path dir = Files.createTempDirectory("sfms-gui");
        String cf = dir.resolve("customers.dat").toString();
        String rf = dir.resolve("reservations.dat").toString();

        run(() -> {
            frame = new TestFrame(cf, rf);
            frame.setVisible(true);
        });
        run(() -> frame.loadOnStartup());
        Check.equal(0, messageCount, "silent startup without files");
        Check.equal("Sports Facility Management System - Phase 2", frame.getTitle(), "title");
        shot(frame, "01-home");

        testCustomers();
        testReservations();
        testViewAndEquipment();
        testSaveLoad(cf, rf);
        testSaveAfterFailedLoad();
        testRemove();
        testResultFrame();

        run(() -> frame.dispose());
        for (File f : dir.toFile().listFiles()) {
            f.delete();
        }
        Files.delete(dir);
        Check.finish("GuiTest");
    }

    static void testCustomers() throws Exception {
        click(frame.addCustomerNav);
        addCustomer("", "1", "a@mail.com");
        status(frame.addCustomerStatus, "Error:", "empty name");
        addCustomer("Ali", "abc", "a@mail.com");
        status(frame.addCustomerStatus, "Error:", "text id");
        addCustomer("Ali", "-1", "a@mail.com");
        status(frame.addCustomerStatus, "Error:", "negative id");
        addCustomer("Ali", "1", "  ");
        status(frame.addCustomerStatus, "Error:", "empty email");
        addCustomer("Ali", "1", "ali.mail.com");
        status(frame.addCustomerStatus, "Error:", "email without @");
        addCustomer("Sara", "1011714", "sara@mail.com");
        addCustomer("  Ali ", " 1011928 ", " ali@mail.com ");
        status(frame.addCustomerStatus, "+ ", "customer added");
        Check.equal("Ali", frame.system.searchCustomer(1011928).getName(), "inputs trimmed");
        shot(frame, "02-add-customer");
        addCustomer("Ali", "1011928", "ali@mail.com");
        status(frame.addCustomerStatus, "Error:", "duplicate customer");
        Check.equal(2, frame.system.getCustomerCount(), "two customers");
        shot(frame, "03-add-customer-error");
    }

    static void testReservations() throws Exception {
        click(frame.addReservationNav);
        Check.that(frame.capacityField.isEnabled() && !frame.indoorBox.isEnabled(), "football inputs");
        fillReservation("1011928", "3", "90", "12", "2026001", "2");

        String[] badRates = {"NaN", "Infinity", "-5", "0", "x", ""};
        for (String bad : badRates) {
            run(() -> frame.rateField.setText(bad));
            click(frame.addReservationButton);
            status(frame.addReservationStatus, "Error:", "rate '" + bad + "'");
        }
        run(() -> frame.rateField.setText("90"));
        JTextField[] numbers = {frame.resCustomerIdField, frame.pitchIdField, frame.capacityField,
                frame.reservationIdField, frame.hoursField};
        for (JTextField field : numbers) {
            String good = field.getText();
            for (String bad : new String[] {"", "abc", "0", "-2"}) {
                run(() -> field.setText(bad));
                click(frame.addReservationButton);
                status(frame.addReservationStatus, "Error:", "bad number '" + bad + "'");
            }
            run(() -> field.setText(good));
        }
        run(() -> frame.resCustomerIdField.setText("555"));
        click(frame.addReservationButton);
        status(frame.addReservationStatus, "Error:", "unknown customer");
        run(() -> frame.resCustomerIdField.setText("1011928"));
        Check.equal(0, frame.system.getReservationCount(), "nothing added by bad input");

        click(frame.addReservationButton);
        status(frame.addReservationStatus, "+ ", "football added");
        Check.equal("Reservation Confirmed", lastResultTitle, "confirmation window");
        Check.that(lastResultText.contains("Total Fee      : 180.0 SAR"), "confirmation fee");
        shot(frame, "04-add-reservation-football");
        String confirmation = lastResultText;
        resultShot("Reservation Confirmed", confirmation, "09-result-confirmation");

        click(frame.addReservationButton);
        status(frame.addReservationStatus, "Error:", "duplicate reservation");

        click(frame.padelRadio);
        Check.that(!frame.capacityField.isEnabled() && frame.indoorBox.isEnabled(), "padel inputs");
        fillReservation("1011714", "9", "120", "", "2026002", "3");
        click(frame.indoorBox);
        click(frame.addReservationButton);
        status(frame.addReservationStatus, "+ ", "padel added");
        Check.that(lastResultText.contains("Padel Court | Indoor: true"), "padel details");
        shot(frame, "05-add-reservation-padel");
        click(frame.footballRadio);
        Check.that(frame.capacityField.isEnabled() && !frame.indoorBox.isEnabled(), "back to football");
    }

    static void testViewAndEquipment() throws Exception {
        click(frame.viewNav);
        run(() -> frame.viewCustomerField.setText("42"));
        click(frame.searchButton);
        status(frame.viewStatus, "Error:", "view unknown");
        run(() -> frame.viewCustomerField.setText("1011928"));
        click(frame.searchButton);
        status(frame.viewStatus, "+ ", "view ok");
        Check.that(lastResultText.contains("2026001") && !lastResultText.contains("2026002"),
                "only that customer");
        shot(frame, "06-view-reservations");

        click(frame.equipmentNav);
        run(() -> {
            frame.equipmentTypeField.setText("Racket");
            frame.equipmentRateField.setText("NaN");
            frame.equipmentHoursField.setText("2.5");
        });
        click(frame.equipmentButton);
        status(frame.equipmentStatus, "Error:", "equipment NaN");
        run(() -> frame.equipmentRateField.setText("20"));
        run(() -> frame.equipmentHoursField.setText("Infinity"));
        click(frame.equipmentButton);
        status(frame.equipmentStatus, "Error:", "equipment infinite hours");
        run(() -> frame.equipmentHoursField.setText("2.5"));
        run(() -> frame.equipmentTypeField.setText(" "));
        click(frame.equipmentButton);
        status(frame.equipmentStatus, "Error:", "equipment empty type");
        run(() -> frame.equipmentTypeField.setText("Racket"));
        click(frame.equipmentButton);
        status(frame.equipmentStatus, "+ ", "equipment ok");
        Check.that(lastResultText.contains("50.0 SAR"), "equipment fee");
        shot(frame, "07-equipment-fee");

        click(frame.displayAllNav);
        Check.equal("All Customers & Reservations", lastResultTitle, "display all title");
        Check.that(lastResultText.contains("=== ALL CUSTOMERS ===")
                && lastResultText.contains("Res ID: 2026002"), "display all text");
        resultShot(lastResultTitle, lastResultText, "10-result-display-all");
    }

    static void testSaveLoad(String cf, String rf) throws Exception {
        click(frame.loadNav);
        Check.equal(JOptionPane.ERROR_MESSAGE, lastMessageType, "load without files is an error");
        Check.equal(2, frame.system.getCustomerCount(), "data kept");
        click(frame.saveNav);
        Check.equal("Data saved successfully!", lastMessage, "saved");
        String saved = frame.system.displayAll();

        run(() -> frame.system = new ReservationSystem());
        click(frame.loadNav);
        Check.equal("Data loaded successfully!", lastMessage, "loaded");
        Check.equal(saved, frame.system.displayAll(), "same data after load");

        // A new window loads the files at startup
        run(() -> {
            TestFrame second = new TestFrame(cf, rf);
            Check.equal(0, second.system.getCustomerCount(), "constructor does not load");
            second.loadOnStartup();
            Check.equal(saved, second.system.displayAll(), "startup load");
            second.dispose();
        });

        Files.writeString(Path.of(rf), "broken");
        click(frame.loadNav);
        Check.equal(JOptionPane.ERROR_MESSAGE, lastMessageType, "corrupt load is an error");
        Check.equal(saved, frame.system.displayAll(), "data kept after corrupt load");

        Files.delete(Path.of(rf));
        Files.createDirectory(Path.of(rf));
        click(frame.saveNav);
        Check.equal(JOptionPane.ERROR_MESSAGE, lastMessageType, "save failure is an error");
        Files.delete(Path.of(rf));
    }

    /**
     * Checks both ways a startup load fails: a damaged file and a missing file of the pair.
     *
     * @throws Exception if a test cannot be run
     */
    static void testSaveAfterFailedLoad() throws Exception {
        checkProtected("corrupt reservations file", true);
        checkProtected("only the customers file", false);
    }

    /**
     * Checks that after a failed startup load the saved files are only replaced after confirmation
     * and with backup copies.
     *
     * @param name    name of the case in failure messages
     * @param corrupt {@code true} to damage the reservations file, {@code false} to delete it
     * @throws Exception if a test cannot be run
     */
    static void checkProtected(String name, boolean corrupt) throws Exception {
        Path dir = Files.createTempDirectory("sfms-protect");
        Path c = dir.resolve("customers.dat");
        Path r = dir.resolve("reservations.dat");
        ReservationSystem saved = new ReservationSystem();
        saved.addCustomer(new Customer("Kept", 1, "kept@x"));
        saved.saveToFile(c.toString(), r.toString());
        if (corrupt) {
            Files.writeString(r, "broken");
        } else {
            Files.delete(r);
        }
        byte[] before = Files.readAllBytes(c);

        TestFrame[] window = new TestFrame[1];
        run(() -> {
            window[0] = new TestFrame(c.toString(), r.toString());
            window[0].loadOnStartup();
        });
        Check.that(lastMessageType == JOptionPane.ERROR_MESSAGE && lastMessage.contains("WARNING"),
                name + ": warning at startup");

        confirmCount = 0;
        confirmAnswer = false;
        run(() -> window[0].saveData());
        Check.equal(1, confirmCount, name + ": confirmation asked");
        Check.that(lastMessage.startsWith("Save cancelled"), name + ": cancelled");
        Check.that(java.util.Arrays.equals(before, Files.readAllBytes(c)), name + ": customers unchanged");
        Check.equal(corrupt ? 2 : 1, dir.toFile().list().length, name + ": no new files");

        confirmAnswer = true;
        run(() -> window[0].saveData());
        Check.equal(2, confirmCount, name + ": asked again");
        Check.that(lastMessage.startsWith("Data saved successfully!"), name + ": saved");
        File[] backups = dir.toFile().listFiles((folder, file) -> file.contains(".backup-"));
        Check.equal(corrupt ? 2 : 1, backups.length, name + ": backups made");
        for (File backup : backups) {
            if (backup.getName().startsWith("customers")) {
                Check.that(java.util.Arrays.equals(before, Files.readAllBytes(backup.toPath())),
                        name + ": backup holds the old data");
            }
        }

        run(() -> window[0].saveData());
        Check.equal(2, confirmCount, name + ": no question after a successful save");
        run(() -> window[0].dispose());
        for (File f : dir.toFile().listFiles()) {
            f.delete();
        }
        Files.delete(dir);
    }

    static void testRemove() throws Exception {
        click(frame.removeReservationNav);
        run(() -> frame.removeReservationField.setText("abc"));
        click(frame.removeReservationButton);
        status(frame.removeReservationStatus, "Error:", "remove text id");
        run(() -> frame.removeReservationField.setText("2026002"));
        click(frame.removeReservationButton);
        status(frame.removeReservationStatus, "+ ", "reservation removed");
        shot(frame, "08-remove-reservation");
        click(frame.removeReservationButton);
        status(frame.removeReservationStatus, "Error:", "already removed");

        click(frame.removeCustomerNav);
        run(() -> frame.removeCustomerField.setText("1011928"));
        click(frame.removeCustomerButton);
        status(frame.removeCustomerStatus, "+ ", "customer removed");
        Check.equal(0, frame.system.getReservationCount(), "cascade");
        shot(frame, "08-remove-customer");
        click(frame.removeCustomerButton);
        status(frame.removeCustomerStatus, "Error:", "customer already removed");
        click(frame.homeNav);
    }

    static void testResultFrame() throws Exception {
        run(() -> {
            MainFrame.ResultFrame result = new MainFrame.ResultFrame("Test", "line\n".repeat(100));
            result.setVisible(true);
            Check.that(!result.textArea.isEditable(), "read only");
            result.closeButton.doClick();
            Check.that(!result.isDisplayable(), "close disposes");
        });
    }

    // ---------- helpers ----------

    static void run(Runnable action) throws Exception {
        SwingUtilities.invokeAndWait(action);
    }

    static void click(AbstractButton button) throws Exception {
        run(button::doClick);
    }

    static void addCustomer(String name, String id, String email) throws Exception {
        run(() -> {
            frame.nameField.setText(name);
            frame.customerIdField.setText(id);
            frame.emailField.setText(email);
        });
        click(frame.addCustomerButton);
    }

    static void fillReservation(String customer, String pitch, String rate, String capacity,
            String id, String hours) throws Exception {
        run(() -> {
            frame.resCustomerIdField.setText(customer);
            frame.pitchIdField.setText(pitch);
            frame.rateField.setText(rate);
            frame.capacityField.setText(capacity);
            frame.reservationIdField.setText(id);
            frame.hoursField.setText(hours);
        });
    }

    // Checks the start of a status label and its color
    static void status(JLabel label, String prefix, String name) throws Exception {
        run(() -> {
            Color c = label.getForeground();
            boolean colorOk = prefix.startsWith("+") ? c.getGreen() > c.getRed() : c.getRed() > c.getGreen();
            Check.that(label.getText().startsWith(prefix) && colorOk, name + ": " + label.getText());
        });
    }

    static void resultShot(String title, String text, String name) throws Exception {
        MainFrame.ResultFrame[] result = new MainFrame.ResultFrame[1];
        run(() -> {
            result[0] = new MainFrame.ResultFrame(title, text);
            result[0].setVisible(true);
        });
        shot(result[0], name);
        run(() -> result[0].dispose());
    }

    // Paints the window content into a PNG file
    static void shot(JFrame window, String name) throws Exception {
        Thread.sleep(250);
        BufferedImage[] image = new BufferedImage[1];
        run(() -> {
            Container content = window.getRootPane();
            image[0] = new BufferedImage(content.getWidth(), content.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = image[0].createGraphics();
            content.paint(g);
            g.dispose();
        });
        Check.that(ImageIO.write(image[0], "png", new File(SHOTS, name + ".png")), "screenshot " + name);
    }
}
