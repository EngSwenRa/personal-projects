public abstract class Person implements IPerson {

    private final int id;
    private String name;
    private String phoneNumber;
    private LinkedList<IRide> rideHistory;

    /**
     * Creates a person with an ID, a name and a phone number.
     * The phone number is validated by setPhoneNumber, and the ride history starts empty.
     */
    public Person(int id, String name, String phoneNumber) {
        this.id = id;
        this.name = name;
        setPhoneNumber(phoneNumber);
        rideHistory = new LinkedList<IRide>();
    }

    /** Returns the person's unique ID. */
    public int getId() {
        return id;
    }

    /** Returns the person's full name. */
    public String getName() {
        return name;
    }

    /** Sets the person's full name. */
    public void setName(String name) {
        this.name = name;
    }

    /** Returns the person's phone number. */
    public String getPhoneNumber() {
        return phoneNumber;
    }

    /**
     * Sets the phone number after checking that it is exactly 10 digits.
     * Throws IllegalArgumentException if the format is wrong.
     */
    public void setPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() != 10)
            throw new IllegalArgumentException("the phone must have exactly 10 digits");
        for (int i = 0; i < 10; i++) {
            char c = phoneNumber.charAt(i);
            if (c < '0' || c > '9')
                throw new IllegalArgumentException("the phone must have digits only");
        }
        this.phoneNumber = phoneNumber;
    }

    /** Returns the person's ride history (the real list, not a copy). */
    public LinkedList<IRide> getRideHistory() {
        return rideHistory;
    }

    /** Returns the ID, name and phone number as one line of text. */
    public String toString() {
        return "ID: " + id + " | Name: " + name + " | Phone: " + phoneNumber;
    }
}
