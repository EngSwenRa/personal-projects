
public abstract class SportsFacility implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	
	// special id for the facility and it is accessible by  subclasses

	protected  int facilityID;
	
	// constructor to Set up the facility ID

	public SportsFacility(int facilityID) {
		this.facilityID=facilityID;
	}

	// getter method

	public int getFacilityID() {
		return facilityID;
	}

	// Abstract method to print details 

	public abstract void display();


}
