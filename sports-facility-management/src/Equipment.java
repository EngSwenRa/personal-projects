import java.io.Serializable;

/**
 * Rented equipment with a type, a cost per hour and a number of rented hours.
 */
public class Equipment implements Payable, Serializable {
    private static final long serialVersionUID = 1L;
	
    private String type; // Type of equipment
    private double hourlyRate;  // Cost per hour
    private double rentHours; // Number of hours rented

    /**
     * Creates an equipment rental. The values are stored as given, without validation.
     *
     * @param type       the type of equipment
     * @param hourlyRate the cost per hour
     * @param rentHours  the number of hours rented, may be fractional
     */
    public Equipment(String type, double hourlyRate, double rentHours) {
        this.type = type;
        this.hourlyRate = hourlyRate;
        this.rentHours = rentHours;
    }

    /**
     * Returns the type of equipment.
     *
     * @return the type
     */
    public String getType() {
        return type;
    }

    /**
     * Returns the cost per hour.
     *
     * @return the hourly rate
     */
    public double getHourlyRate() {
        return hourlyRate;
    }

    /**
     * Returns the number of hours rented.
     *
     * @return the rented hours
     */
    public double getRentHours() {
        return rentHours;
    }

    /**
     * Calculates the rental fee as the hourly rate multiplied by the rented hours.
     *
     * @return the total fee
     */
    @Override
    public double calculateFee() {
        return hourlyRate * rentHours;
    }

    /**
     * Returns a one-line description with the type, hourly rate, rented hours and total fee in SAR.
     *
     * @return the description
     */
    @Override
    public String toString() {
        return "Equipment Type: " + type + " | Hourly Rate: " + hourlyRate
                + " | Rent Hours: " + rentHours + " | Total Fee: " + calculateFee() + " SAR";
    }

    /**
     * Prints the text of {@link #toString()} to standard output.
     */
    public void display() {
        System.out.println(this);
    }


}
