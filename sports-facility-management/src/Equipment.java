import java.io.Serializable;

public class Equipment implements Payable, Serializable {
    private static final long serialVersionUID = 1L;
	
    private String type; // Type of equipment
    private double hourlyRate;  // Cost per hour
    private double rentHours; // Number of hours rented

    // Constructor to initialize equipment object

    public Equipment(String type, double hourlyRate, double rentHours) {
        this.type = type;
        this.hourlyRate = hourlyRate;
        this.rentHours = rentHours;
    }

    public String getType() {
        return type;
    }

    public double getHourlyRate() {
        return hourlyRate;
    }

    public double getRentHours() {
        return rentHours;
    }

    // Method from Payable interface to calculate total fee

    @Override
    public double calculateFee() {
        return hourlyRate * rentHours;
    }

    @Override
    public String toString() {
        return "Equipment Type: " + type + " | Hourly Rate: " + hourlyRate
                + " | Rent Hours: " + rentHours + " | Total Fee: " + calculateFee() + " SAR";
    }

    // Method to display equipment details
   
    public void display() {
        System.out.println(this);
    }


}
