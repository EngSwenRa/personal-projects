
/**
 * A football pitch: a {@link Pitch} with a maximum number of players.
 */
public class FootballPitch extends Pitch{
	private static final long serialVersionUID = 1L;

	// The maximum number of players
	private int capacity;

	/**
	 * Creates a football pitch. The values are stored as given, without validation.
	 *
	 * @param facilityId the facility ID
	 * @param hourlyRate the price per hour
	 * @param capacity   the maximum number of players
	 */
	public FootballPitch(int facilityId,double hourlyRate,int capacity) {
		super(facilityId,hourlyRate);	
		this.capacity=capacity;
		}

	/**
	 * Returns the maximum number of players.
	 *
	 * @return the capacity
	 */
	public int getCapacity() {
		return capacity;
	}

	/**
	 * Returns the pitch text followed by the football type and capacity.
	 *
	 * @return the description
	 */
	@Override
	public String toString() {
		return super.toString() + " | Type: Football | Capacity: " + capacity;
	}
	
}
