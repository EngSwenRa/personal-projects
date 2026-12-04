public abstract class Person implements IPerson {
    private int id;
    private String name;
    private String phoneNumber;
    private IBST<ITimeSlot, IRide> schedule;          // ← تعديل ١

    public Person(int id, String name, String phoneNumber) {
        this.id = id;
        this.name = name;                              // ← تعديل ٢
        this.schedule = new BST<ITimeSlot, IRide>();   // ← تعديل ٣
        setPhoneNumber(phoneNumber);
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public String getName() {
        return name;
    }

    // ← تعديل ٤: setName انحذفت كاملة من هنا

    @Override
    public String getPhoneNumber() {
        return phoneNumber;
    }

    // Must be exactly 10 digits. The null check comes first because
    // null.length() would throw the wrong exception, and the assignment
    // happens only after both checks pass
    @Override
    public void setPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.length() != 10)
            throw new IllegalArgumentException("Phone number must be exactly 10 digits: " + phoneNumber);

        for (int i = 0; i < phoneNumber.length(); i++) {
            char c = phoneNumber.charAt(i);
            if (c < '0' || c > '9')
                throw new IllegalArgumentException("Phone number must contain digits only: " + phoneNumber);
        }
        this.phoneNumber = phoneNumber;
    }

    /** The person's rides, keyed by time slot. Returns the real BST: the system
        inserts into it and removes from it whenever a ride is scheduled or cancelled. */
    @Override
    public IBST<ITimeSlot, IRide> getSchedule() {       // ← تعديل ٥
        return schedule;
    }

    @Override
    public String toString() {
        return "ID: " + id + ", Name: " + name + ", Phone: " + phoneNumber;
    }
}
