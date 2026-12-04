// File: MainFrame.java
import java.awt.*;
import java.io.File;
import java.io.IOException;
import javax.swing.*;

/**
 * Main window and entry point of the desktop program. A sidebar switches between the pages,
 * and the actions on those pages work on a {@link ReservationSystem}.
 */
public class MainFrame extends JFrame {
    private static final long serialVersionUID = 1L;

    private static final String TITLE = "Sports Facility Management System - Phase 2";

    // Colors used by both windows
    private static final Color HEADER_GREEN = new Color(0, 102, 51);
    private static final Color SIDEBAR_GREEN = new Color(0, 77, 38);
    private static final Color SELECTED_GREEN = new Color(0, 122, 61);
    private static final Color BUTTON_GREEN = new Color(0, 150, 75);
    private static final Color BACKGROUND = new Color(230, 245, 236);
    private static final Color TEXT_BACKGROUND = new Color(245, 250, 246);
    private static final Color OK_GREEN = new Color(0, 128, 0);
    private static final Color ERROR_RED = new Color(190, 0, 0);

    private static final Font PLAIN = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
    private static final Font BOLD = new Font(Font.SANS_SERIF, Font.BOLD, 14);

    // transient: the window itself is never saved to a file
    transient ReservationSystem system = new ReservationSystem();
    // Set while the saved files hold data that could not be loaded; saving over them then needs confirmation
    private boolean loadFailed;
    final String customersFile;
    final String reservationsFile;

    CardLayout cardLayout = new CardLayout();
    JPanel cards = new JPanel(cardLayout);

    // Sidebar buttons
    JButton homeNav, addCustomerNav, addReservationNav, removeCustomerNav, removeReservationNav,
            viewNav, equipmentNav, saveNav, loadNav, displayAllNav;
    private JButton selectedNav;

    // Add Customer
    JTextField nameField, customerIdField, emailField;
    JButton addCustomerButton;
    JLabel addCustomerStatus;

    // Add Reservation
    JTextField resCustomerIdField, pitchIdField, rateField, capacityField, reservationIdField, hoursField;
    JRadioButton footballRadio, padelRadio;
    JCheckBox indoorBox;
    JButton addReservationButton;
    JLabel addReservationStatus;

    // Remove Customer, Remove Reservation, View Reservations
    JTextField removeCustomerField, removeReservationField, viewCustomerField;
    JButton removeCustomerButton, removeReservationButton, searchButton;
    JLabel removeCustomerStatus, removeReservationStatus, viewStatus;

    // Equipment Fee
    JTextField equipmentTypeField, equipmentRateField, equipmentHoursField;
    JButton equipmentButton;
    JLabel equipmentStatus;

    /**
     * Creates the window using {@code customers.dat} and {@code reservations.dat} in the working directory.
     */
    public MainFrame() {
        this("customers.dat", "reservations.dat");
    }

    /**
     * Builds the window with all its pages and opens the home page. No data is loaded here,
     * and the window is not made visible.
     *
     * @param customersFile    path of the file used to save and load customers
     * @param reservationsFile path of the file used to save and load reservations
     */
    @SuppressWarnings("this-escape") // normal when building a Swing window
    public MainFrame(String customersFile, String reservationsFile) {
        this.customersFile = customersFile;
        this.reservationsFile = reservationsFile;

        setTitle(TITLE);
        setSize(740, 580);
        setMinimumSize(new Dimension(700, 540));
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

        cards.add(createHomePanel(), "home");
        cards.add(createAddCustomerPanel(), "addCustomer");
        cards.add(createAddReservationPanel(), "addReservation");
        cards.add(createRemoveCustomerPanel(), "removeCustomer");
        cards.add(createRemoveReservationPanel(), "removeReservation");
        cards.add(createViewPanel(), "view");
        cards.add(createEquipmentPanel(), "equipment");

        add(createHeader(TITLE), BorderLayout.NORTH);
        add(createSidebar(), BorderLayout.WEST);
        add(cards, BorderLayout.CENTER);

        selectNav(homeNav);
    }

    /**
     * Starts the program: on the Swing event thread, shows the main window and then loads saved data.
     *
     * @param args command-line arguments, not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
            frame.loadOnStartup();
        });
    }

    // ---------- Layout ----------

    /**
     * Creates the green header bar of a window.
     *
     * @param text the title shown in the bar
     * @return the header panel
     */
    private static JPanel createHeader(String text) {
        JPanel header = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 12));
        header.setBackground(HEADER_GREEN);
        JLabel label = new JLabel(text);
        label.setForeground(Color.WHITE);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        header.add(label);
        return header;
    }

    /**
     * Creates the sidebar with its navigation buttons and attaches their actions. It also
     * assigns the button fields.
     *
     * @return the sidebar panel
     */
    private JPanel createSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBackground(SIDEBAR_GREEN);
        sidebar.setBorder(BorderFactory.createEmptyBorder(10, 6, 10, 6));

        homeNav = addNavButton(sidebar, "Home");
        addCustomerNav = addNavButton(sidebar, "Add Customer");
        addReservationNav = addNavButton(sidebar, "Add Reservation");
        removeCustomerNav = addNavButton(sidebar, "Remove Customer");
        removeReservationNav = addNavButton(sidebar, "Remove Reservation");
        viewNav = addNavButton(sidebar, "View Reservations");
        equipmentNav = addNavButton(sidebar, "Equipment Fee");
        saveNav = addNavButton(sidebar, "Save Data");
        loadNav = addNavButton(sidebar, "Load Data");
        displayAllNav = addNavButton(sidebar, "Display All");

        homeNav.addActionListener(e -> showCard("home", homeNav));
        addCustomerNav.addActionListener(e -> showCard("addCustomer", addCustomerNav));
        addReservationNav.addActionListener(e -> showCard("addReservation", addReservationNav));
        removeCustomerNav.addActionListener(e -> showCard("removeCustomer", removeCustomerNav));
        removeReservationNav.addActionListener(e -> showCard("removeReservation", removeReservationNav));
        viewNav.addActionListener(e -> showCard("view", viewNav));
        equipmentNav.addActionListener(e -> showCard("equipment", equipmentNav));
        saveNav.addActionListener(e -> saveData());
        loadNav.addActionListener(e -> loadData());
        displayAllNav.addActionListener(e -> showResult("All Customers & Reservations", system.displayAll()));
        return sidebar;
    }

    /**
     * Creates a sidebar button and adds it, followed by a small gap.
     *
     * @param sidebar the sidebar panel
     * @param text    the button label
     * @return the new button
     */
    private JButton addNavButton(JPanel sidebar, String text) {
        JButton button = createButton(text, HEADER_GREEN);
        button.setFont(PLAIN);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setMargin(new Insets(0, 10, 0, 10));
        Dimension size = new Dimension(165, 32);
        button.setPreferredSize(size);
        button.setMaximumSize(size);
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(button);
        sidebar.add(Box.createVerticalStrut(4));
        return button;
    }

    /**
     * Creates a flat button with white bold text.
     *
     * @param text  the button label
     * @param color the background color
     * @return the new button
     */
    private static JButton createButton(String text, Color color) {
        JButton button = new JButton(text);
        button.setBackground(color);
        button.setForeground(Color.WHITE);
        button.setOpaque(true);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setFont(BOLD);
        return button;
    }

    /**
     * Opens a page and highlights its sidebar button.
     *
     * @param name the card name of the page
     * @param nav  the sidebar button of the page
     */
    private void showCard(String name, JButton nav) {
        cardLayout.show(cards, name);
        selectNav(nav);
    }

    /**
     * Highlights the sidebar button of the open page and restores the previously highlighted one.
     *
     * @param nav the button to highlight
     */
    private void selectNav(JButton nav) {
        if (selectedNav != null) {
            selectedNav.setBackground(HEADER_GREEN);
        }
        selectedNav = nav;
        selectedNav.setBackground(SELECTED_GREEN);
    }

    /**
     * Creates the welcome page.
     *
     * @return the page panel
     */
    private JPanel createHomePanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(BACKGROUND);
        JLabel welcome = new JLabel("Welcome!");
        welcome.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
        welcome.setForeground(HEADER_GREEN);
        JLabel hint = new JLabel("<html><center>Use the menu on the left to manage<br>"
                + "customers and reservations.</center></html>");
        hint.setFont(PLAIN);

        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.insets = new Insets(8, 8, 8, 8);
        panel.add(welcome, c);
        panel.add(hint, c);
        return panel;
    }

    /**
     * Creates an empty page with an underlined green title; rows are added from top to bottom.
     *
     * @param title the page title
     * @return the form panel
     */
    private JPanel createForm(String title) {
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBackground(BACKGROUND);
        form.setBorder(BorderFactory.createEmptyBorder(22, 26, 10, 18));

        JLabel label = new JLabel(title);
        label.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        label.setForeground(HEADER_GREEN);
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setBackground(BACKGROUND);
        titleRow.setBorder(BorderFactory.createMatteBorder(0, 0, 2, 0, HEADER_GREEN));
        titleRow.add(label, BorderLayout.WEST);
        titleRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        titleRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        form.add(titleRow);
        form.add(Box.createVerticalStrut(10));
        return form;
    }

    /**
     * Adds one row made of a label and its input component.
     *
     * @param form  the form to add to
     * @param text  the label text
     * @param input the input component
     */
    private void addRow(JPanel form, String text, JComponent input) {
        JPanel row = createRow();
        JLabel label = new JLabel(text);
        label.setFont(PLAIN);
        label.setPreferredSize(new Dimension(150, 26));
        label.setLabelFor(input);
        row.add(label);
        row.add(input);
        form.add(row);
    }

    /**
     * Creates an empty left-aligned row for a form.
     *
     * @return the row panel
     */
    private JPanel createRow() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        row.setBackground(BACKGROUND);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return row;
    }

    /**
     * Adds a labelled text field to a form.
     *
     * @param form the form to add to
     * @param text the label text
     * @return the new text field
     */
    private JTextField addField(JPanel form, String text) {
        JTextField field = new JTextField(18);
        field.setFont(PLAIN);
        field.setBackground(TEXT_BACKGROUND);
        addRow(form, text, field);
        return field;
    }

    /**
     * Adds a row with the action button of a form. No listener is attached here.
     *
     * @param form the form to add to
     * @param text the button label
     * @return the new button
     */
    private JButton addActionButton(JPanel form, String text) {
        JPanel row = createRow();
        row.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        JButton button = createButton(text, BUTTON_GREEN);
        button.setMargin(new Insets(7, 18, 7, 18));
        row.add(button);
        form.add(row);
        return button;
    }

    /**
     * Adds the status line of a form, initially blank, followed by flexible space.
     *
     * @param form the form to add to
     * @return the status label
     */
    private JLabel addStatus(JPanel form) {
        JPanel row = createRow();
        JLabel status = new JLabel(" ");
        status.setFont(PLAIN);
        row.add(status);
        form.add(row);
        form.add(Box.createVerticalGlue());
        return status;
    }

    /**
     * Creates the "Add Customer" page and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createAddCustomerPanel() {
        JPanel form = createForm("Add New Customer");
        nameField = addField(form, "Customer Name:");
        customerIdField = addField(form, "Customer ID:");
        emailField = addField(form, "Email:");
        addCustomerButton = addActionButton(form, "Add Customer");
        addCustomerStatus = addStatus(form);
        addCustomerButton.addActionListener(e -> addCustomer());
        return form;
    }

    /**
     * Creates the "Add Reservation" page, including the pitch type choice, and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createAddReservationPanel() {
        JPanel form = createForm("Add Reservation");
        resCustomerIdField = addField(form, "Customer ID:");

        footballRadio = new JRadioButton("Football Pitch", true);
        padelRadio = new JRadioButton("Padel Court");
        ButtonGroup group = new ButtonGroup();
        group.add(footballRadio);
        group.add(padelRadio);
        JPanel radios = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        radios.setBackground(BACKGROUND);
        for (JRadioButton radio : new JRadioButton[] {footballRadio, padelRadio}) {
            radio.setBackground(BACKGROUND);
            radio.setFont(PLAIN);
            radio.addActionListener(e -> updatePitchInputs());
            radios.add(radio);
        }
        addRow(form, "Pitch Type:", radios);

        pitchIdField = addField(form, "Pitch ID:");
        rateField = addField(form, "Hourly Rate:");
        capacityField = addField(form, "Capacity:");
        indoorBox = new JCheckBox("Indoor court");
        indoorBox.setBackground(BACKGROUND);
        indoorBox.setFont(PLAIN);
        addRow(form, "Indoor:", indoorBox);
        reservationIdField = addField(form, "Reservation ID:");
        hoursField = addField(form, "Duration (hours):");
        addReservationButton = addActionButton(form, "Add Reservation");
        addReservationStatus = addStatus(form);
        addReservationButton.addActionListener(e -> addReservation());
        updatePitchInputs();
        return form;
    }

    /**
     * Enables the inputs that apply to the selected pitch type: capacity for football,
     * the indoor check box for padel.
     */
    private void updatePitchInputs() {
        capacityField.setEnabled(footballRadio.isSelected());
        indoorBox.setEnabled(padelRadio.isSelected());
    }

    /**
     * Creates the "Remove Customer" page and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createRemoveCustomerPanel() {
        JPanel form = createForm("Remove Customer");
        removeCustomerField = addField(form, "Customer ID:");
        removeCustomerButton = addActionButton(form, "Remove Customer");
        removeCustomerStatus = addStatus(form);
        removeCustomerButton.addActionListener(e -> removeCustomer());
        return form;
    }

    /**
     * Creates the "Remove Reservation" page and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createRemoveReservationPanel() {
        JPanel form = createForm("Remove Reservation");
        removeReservationField = addField(form, "Reservation ID:");
        removeReservationButton = addActionButton(form, "Remove Reservation");
        removeReservationStatus = addStatus(form);
        removeReservationButton.addActionListener(e -> removeReservation());
        return form;
    }

    /**
     * Creates the page for viewing the reservations of a customer and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createViewPanel() {
        JPanel form = createForm("View Customer Reservations");
        viewCustomerField = addField(form, "Customer ID:");
        searchButton = addActionButton(form, "Search");
        viewStatus = addStatus(form);
        searchButton.addActionListener(e -> viewReservations());
        return form;
    }

    /**
     * Creates the equipment fee page and assigns its component fields.
     *
     * @return the page panel
     */
    private JPanel createEquipmentPanel() {
        JPanel form = createForm("Equipment Renting Fee");
        equipmentTypeField = addField(form, "Equipment Type:");
        equipmentRateField = addField(form, "Hourly Rate:");
        equipmentHoursField = addField(form, "Rent Hours:");
        equipmentButton = addActionButton(form, "Calculate Fee");
        equipmentStatus = addStatus(form);
        equipmentButton.addActionListener(e -> calculateEquipmentFee());
        return form;
    }

    // ---------- Actions ----------

    /**
     * Handles the "Add Customer" button: reads and checks the inputs, adds the customer and
     * shows the outcome in the status line. Invalid input and duplicate IDs are reported there.
     */
    private void addCustomer() {
        try {
            String name = readText(nameField, "Customer name");
            int id = readPositiveInt(customerIdField, "Customer ID");
            String email = readText(emailField, "Email");
            if (!email.contains("@")) {
                throw new IllegalArgumentException("Email must contain @.");
            }
            system.addCustomer(new Customer(name, id, email));
            showSuccess(addCustomerStatus, "Customer added successfully!");
        } catch (DuplicateCustomerException | IllegalArgumentException e) {
            showError(addCustomerStatus, e.getMessage());
        }
    }

    /**
     * Handles the "Add Reservation" button: reads the inputs, builds the pitch of the selected type
     * and asks the system to add the reservation. On success it also opens a confirmation window;
     * errors are shown in the status line.
     */
    private void addReservation() {
        try {
            int customerId = readPositiveInt(resCustomerIdField, "Customer ID");
            Customer customer = findCustomer(customerId);
            int pitchId = readPositiveInt(pitchIdField, "Pitch ID");
            double rate = readPositiveDouble(rateField, "Hourly rate");
            Pitch pitch;
            if (footballRadio.isSelected()) {
                int capacity = readPositiveInt(capacityField, "Capacity");
                pitch = new FootballPitch(pitchId, rate, capacity);
            } else {
                pitch = new PadelCourt(pitchId, rate, indoorBox.isSelected());
            }
            int hours = readPositiveInt(hoursField, "Duration");

            // The system checks the reservation ID itself
            Reservation r = system.addReservation(reservationIdField.getText(), customer, pitch, hours);
            if (r == null) {
                showError(addReservationStatus, system.getLastError());
                return;
            }
            showSuccess(addReservationStatus, "Reservation added!  Fee: " + r.calculateFee() + " SAR");
            showResult("Reservation Confirmed",
                    "+ Reservation added successfully!\n\n" + r.getConfirmationText());
        } catch (IllegalArgumentException e) {
            showError(addReservationStatus, e.getMessage());
        }
    }

    /**
     * Handles the "Remove Customer" button: removes the customer with the typed ID and that
     * customer's reservations, without asking for confirmation. Errors are shown in the status line.
     */
    private void removeCustomer() {
        try {
            int id = readPositiveInt(removeCustomerField, "Customer ID");
            findCustomer(id);
            system.removeCustomer(id);
            showSuccess(removeCustomerStatus, "Customer and their reservations removed.");
        } catch (IllegalArgumentException e) {
            showError(removeCustomerStatus, e.getMessage());
        }
    }

    /**
     * Handles the "Remove Reservation" button: removes the reservation with the typed ID and
     * shows the outcome in the status line.
     */
    private void removeReservation() {
        try {
            int id = readPositiveInt(removeReservationField, "Reservation ID");
            if (system.removeReservation(id)) {
                showSuccess(removeReservationStatus, "Reservation removed successfully!");
            } else {
                showError(removeReservationStatus, "Reservation not found.");
            }
        } catch (IllegalArgumentException e) {
            showError(removeReservationStatus, e.getMessage());
        }
    }

    /**
     * Handles the "Search" button: shows the reservations of the customer with the typed ID in
     * a result window. Errors are shown in the status line.
     */
    private void viewReservations() {
        try {
            Customer c = findCustomer(readPositiveInt(viewCustomerField, "Customer ID"));
            showSuccess(viewStatus, "Results shown in the display window.");
            showResult("Customer Reservations", system.getCustomerReservationsText(c));
        } catch (IllegalArgumentException e) {
            showError(viewStatus, e.getMessage());
        }
    }

    /**
     * Handles the "Calculate Fee" button: computes the fee for the typed equipment and shows it.
     * The equipment is not stored. Errors are shown in the status line.
     */
    private void calculateEquipmentFee() {
        try {
            String type = readText(equipmentTypeField, "Equipment type");
            double rate = readPositiveDouble(equipmentRateField, "Hourly rate");
            double hours = readPositiveDouble(equipmentHoursField, "Rent hours");
            Equipment equipment = new Equipment(type, rate, hours);
            if (!Double.isFinite(equipment.calculateFee())) {
                throw new IllegalArgumentException("The numbers are too large.");
            }
            showSuccess(equipmentStatus, "Total fee: " + equipment.calculateFee() + " SAR");
            showResult("Equipment Fee", equipment.toString());
        } catch (IllegalArgumentException e) {
            showError(equipmentStatus, e.getMessage());
        }
    }

    /**
     * Saves the data to the two files and reports success or failure in a dialog. After a failed
     * load, existing files are only overwritten if the person confirms it, and they are copied to
     * backup files first. Nothing is saved if the confirmation is refused or a backup cannot be made.
     */
    void saveData() {
        try {
            StringBuilder backups = new StringBuilder();
            if (loadFailed && savedFileExists()) {
                if (!confirmOverwrite("The saved data could not be loaded, so the data in this window\n"
                        + "does not come from the saved files and may be incomplete.\n"
                        + "Saving replaces these files (backup copies are made first):\n"
                        + customersFile + "\n" + reservationsFile + "\n\nOverwrite them?")) {
                    showMessage("Save cancelled. The saved files were not changed.", "Save Data",
                            JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                for (String file : new String[] {customersFile, reservationsFile}) {
                    if (new File(file).isFile()) {
                        backups.append('\n').append(ReservationSystem.backupFile(file));
                    }
                }
            }
            system.saveToFile(customersFile, reservationsFile);
            loadFailed = false;
            showMessage("Data saved successfully!"
                    + (backups.length() == 0 ? "" : "\nBackup copies of the old files:" + backups),
                    "Save Data", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException e) {
            showMessage("Error saving data: " + e.getMessage(), "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Replaces the current data with the saved files and reports success or failure in a dialog.
     * If loading fails, the current data is kept, and while any saved file exists, saving over it
     * needs confirmation until a load or a confirmed save succeeds.
     */
    void loadData() {
        try {
            system.loadFromFile(customersFile, reservationsFile);
            loadFailed = false;
            showMessage("Data loaded successfully!", "Load Data", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException | ClassNotFoundException | RuntimeException e) {
            // A damaged file can also make deserialization throw an unchecked exception
            loadFailed = savedFileExists();
            showMessage("Error loading data: " + e.getMessage()
                    + (loadFailed ? "\n\nWARNING: the saved data was NOT loaded. The files were not changed.\n"
                            + "Saving now would replace them and will ask for confirmation." : ""),
                    "File Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Tells whether there is saved data that saving could destroy.
     *
     * @return {@code true} if at least one of the two data files exists
     */
    private boolean savedFileExists() {
        return new File(customersFile).exists() || new File(reservationsFile).exists();
    }

    /**
     * Loads saved data when the program starts, if at least one of the two files exists.
     * Nothing happens on first launch.
     */
    void loadOnStartup() {
        if (savedFileExists()) {
            loadData();
        }
    }

    // ---------- Input helpers ----------
    // NumberFormatException is a kind of IllegalArgumentException,
    // so the actions above only need to catch the parent type.

    /**
     * Reads a required text input.
     *
     * @param field the text field
     * @param what  the input name used in the error message
     * @return the text without surrounding whitespace
     * @throws IllegalArgumentException if the field is blank
     */
    private static String readText(JTextField field, String what) {
        String text = field.getText().trim();
        if (text.isEmpty()) {
            throw new IllegalArgumentException(what + " is required.");
        }
        return text;
    }

    /**
     * Reads a required positive whole number.
     *
     * @param field the text field
     * @param what  the input name used in the error message
     * @return the number
     * @throws IllegalArgumentException if the field is blank, not a whole number in the {@code int} range, or not positive
     */
    private static int readPositiveInt(JTextField field, String what) {
        String text = readText(field, what);
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(what + " must be a whole number.");
        }
        if (value <= 0) {
            throw new IllegalArgumentException(what + " must be positive.");
        }
        return value;
    }

    /**
     * Reads a required positive, finite number.
     *
     * @param field the text field
     * @param what  the input name used in the error message
     * @return the number
     * @throws IllegalArgumentException if the field is blank, not a number, not finite, or not positive
     */
    private static double readPositiveDouble(JTextField field, String what) {
        String text = readText(field, what);
        double value;
        try {
            value = Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(what + " must be a number.");
        }
        // parseDouble accepts "NaN" and "Infinity", so check for a finite value
        if (!Double.isFinite(value) || value <= 0) {
            throw new IllegalArgumentException(what + " must be a positive number.");
        }
        return value;
    }

    /**
     * Finds a customer that must exist.
     *
     * @param id the customer ID
     * @return the stored customer
     * @throws IllegalArgumentException if there is no customer with that ID
     */
    private Customer findCustomer(int id) {
        Customer c = system.searchCustomer(id);
        if (c == null) {
            throw new IllegalArgumentException("Customer not found.");
        }
        return c;
    }

    // ---------- Output helpers ----------

    /**
     * Shows a success message in green in a status line.
     *
     * @param status  the status label
     * @param message the message
     */
    private void showSuccess(JLabel status, String message) {
        status.setForeground(OK_GREEN);
        status.setText("+ " + message);
    }

    /**
     * Shows an error message in red in a status line.
     *
     * @param status  the status label
     * @param message the message
     */
    private void showError(JLabel status, String message) {
        status.setForeground(ERROR_RED);
        status.setText("Error: " + message);
    }

    /**
     * Shows a pop-up dialog. Tests override this method.
     *
     * @param message the message
     * @param title   the dialog title
     * @param type    a {@link JOptionPane} message type constant
     */
    protected void showMessage(String message, String title, int type) {
        JOptionPane.showMessageDialog(this, message, title, type);
    }

    /**
     * Asks whether the saved files may be overwritten. Cancelling is the default choice.
     * Tests override this method.
     *
     * @param message the question
     * @return {@code true} only if the person chose to overwrite
     */
    protected boolean confirmOverwrite(String message) {
        Object[] options = {"Overwrite", "Cancel"};
        return JOptionPane.showOptionDialog(this, message, "Confirm Overwrite", JOptionPane.DEFAULT_OPTION,
                JOptionPane.WARNING_MESSAGE, null, options, options[1]) == 0;
    }

    /**
     * Opens a second window showing a result. Tests override this method.
     *
     * @param title the window title
     * @param text  the text to show
     */
    protected void showResult(String title, String text) {
        ResultFrame frame = new ResultFrame(title, text);
        frame.setLocationRelativeTo(this);
        frame.setVisible(true);
    }

    /**
     * Second window that displays results and confirmations as read-only text.
     */
    static class ResultFrame extends JFrame {
        private static final long serialVersionUID = 1L;

        JTextArea textArea;
        JButton closeButton;

        /**
         * Builds the result window with a header, a scrollable text area and a close button.
         * The window is not made visible here.
         *
         * @param title the window and header title
         * @param text  the text to show
         */
        ResultFrame(String title, String text) {
            super(title);
            setSize(720, 440);
            setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

            textArea = new JTextArea(text);
            textArea.setEditable(false);
            textArea.setLineWrap(true);
            textArea.setWrapStyleWord(true);
            textArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            textArea.setBackground(TEXT_BACKGROUND);
            textArea.setMargin(new Insets(12, 14, 12, 14));
            textArea.setCaretPosition(0);

            closeButton = createButton("Close", BUTTON_GREEN);
            closeButton.setMargin(new Insets(7, 24, 7, 24));
            closeButton.addActionListener(e -> dispose());
            JPanel bottom = new JPanel();
            bottom.setBackground(TEXT_BACKGROUND);
            bottom.add(closeButton);

            JScrollPane scrollPane = new JScrollPane(textArea);
            scrollPane.setBorder(BorderFactory.createEmptyBorder());

            add(createHeader(title), BorderLayout.NORTH);
            add(scrollPane, BorderLayout.CENTER);
            add(bottom, BorderLayout.SOUTH);
        }
    }
}
