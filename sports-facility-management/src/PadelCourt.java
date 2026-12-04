
public class PadelCourt extends Pitch {
	private static final long serialVersionUID = 1L;
	
	// Track if the court is indoors or outdoors
	private boolean isIndoor;
	
	// Constructor to create a new Padel court
	public PadelCourt(int facilityId,double hourlyRate,boolean isIndoor) {
	super(facilityId,hourlyRate);
	this.isIndoor=isIndoor;
	}

	public boolean isIndoor() {
		return isIndoor;
	}

	// Add the padel details to the pitch text
	@Override
	public String toString() {
		return super.toString() + " | Type: Padel Court | Indoor: " + isIndoor;
	}

}
