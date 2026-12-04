
/**
 * A padel court: a {@link Pitch} that is either indoors or outdoors.
 */
public class PadelCourt extends Pitch {
	private static final long serialVersionUID = 1L;
	
	// Track if the court is indoors or outdoors
	private boolean isIndoor;
	
	/**
	 * Creates a padel court. The values are stored as given, without validation.
	 *
	 * @param facilityId the facility ID
	 * @param hourlyRate the price per hour
	 * @param isIndoor   {@code true} for an indoor court, {@code false} for an outdoor one
	 */
	public PadelCourt(int facilityId,double hourlyRate,boolean isIndoor) {
	super(facilityId,hourlyRate);
	this.isIndoor=isIndoor;
	}

	/**
	 * Tells whether the court is indoors.
	 *
	 * @return {@code true} if the court is indoors
	 */
	public boolean isIndoor() {
		return isIndoor;
	}

	/**
	 * Returns the pitch text followed by the padel type and the indoor flag.
	 *
	 * @return the description
	 */
	@Override
	public String toString() {
		return super.toString() + " | Type: Padel Court | Indoor: " + isIndoor;
	}

}
