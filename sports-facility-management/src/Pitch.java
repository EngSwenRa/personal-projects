
/**
 * A sports facility that is rented by the hour. Base class of {@link FootballPitch} and {@link PadelCourt}.
 */
public class Pitch extends SportsFacility {
	private static final long serialVersionUID = 1L;

	// The price per hour

	protected double hourlyRate; 
	

	/**
	 * Creates a pitch. The values are stored as given, without validation.
	 *
	 * @param facilityID the facility ID
	 * @param hourlyRate the price per hour
	 */
	public Pitch(int facilityID ,double hourlyRate) {
		super(facilityID);
	    this.hourlyRate=hourlyRate;
	    }
	
	/**
	 * Returns the price per hour.
	 *
	 * @return the hourly rate
	 */
	public double getHourlyRate() {
		return hourlyRate;
	}
	
	/**
	 * Returns the facility ID and hourly rate. Subclasses append their own details.
	 *
	 * @return the description
	 */
	@Override
	public String toString() {
		return "Facility ID: " + facilityID + " | Hourly Rate: " + hourlyRate;
	}

	/**
	 * Prints the text of {@link #toString()} to standard output.
	 */
	@Override
	public void display() {
		System.out.println(this);
	}

}
