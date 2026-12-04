
/**
 * Base class of every facility, identified by a facility ID.
 */
public abstract class SportsFacility implements java.io.Serializable {
	private static final long serialVersionUID = 1L;
	
	// special id for the facility and it is accessible by  subclasses

	protected  int facilityID;
	
	/**
	 * Sets up the facility ID.
	 *
	 * @param facilityID the facility ID
	 */
	public SportsFacility(int facilityID) {
		this.facilityID=facilityID;
	}

	/**
	 * Returns the facility ID.
	 *
	 * @return the facility ID
	 */
	public int getFacilityID() {
		return facilityID;
	}

	/**
	 * Prints the details of the facility.
	 */
	public abstract void display();


}
