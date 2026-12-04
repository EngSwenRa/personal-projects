
public class Pitch extends SportsFacility {
	private static final long serialVersionUID = 1L;

	// The price per hour

	protected double hourlyRate; 
	

	// constructor to set the id and hourly rate
	
	public Pitch(int facilityID ,double hourlyRate) {
		super(facilityID);
	    this.hourlyRate=hourlyRate;
	    }
	
	// getter method 

	public double getHourlyRate() {
		return hourlyRate;
	}
	
	// Text form of the pitch, subclasses add their own details

	@Override
	public String toString() {
		return "Facility ID: " + facilityID + " | Hourly Rate: " + hourlyRate;
	}

	//Override the parent to print the pitch informations

	@Override
	public void display() {
		System.out.println(this);
	}

}
