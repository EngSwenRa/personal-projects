// A single rider: adds an email and a home city to the data inherited from Person
public class Rider extends Person implements IRider {
    private String email;
    private String homeCity;

    // email comes BEFORE phoneNumber, the same order as the columns of riders_100.csv
    public Rider(int id, String name, String email, String phoneNumber, String homeCity) {
        super(id, name, phoneNumber);
        this.email = email;
        this.homeCity = homeCity;
    }

    @Override
    public String getEmail() {
        return email;
    }

    @Override
    public String getHomeCity() {
        return homeCity;
    }

    // Strictly by ID. Written as two comparisons rather than a subtraction,
    // which overflows for very large IDs
    @Override
    public int compareTo(IRider other) {
        if (this.getId() < other.getId())
            return -1;
        if (this.getId() > other.getId())
            return 1;
        return 0;
    }

    @Override
    public String toString() {
        return super.toString() + ", Email: " + email + ", City: " + homeCity;
    }
}
