
public class FootballPitch extends Pitch{
	private static final long serialVersionUID = 1L;

	// The maximum number of players
	private int capacity;

	// Constructor to create a new football pitch
	public FootballPitch(int facilityId,double hourlyRate,int capacity) {
		super(facilityId,hourlyRate);	
		this.capacity=capacity;
		}

	public int getCapacity() {
		return capacity;
	}

	// Add the football details to the pitch text
	@Override
	public String toString() {
		return super.toString() + " | Type: Football | Capacity: " + capacity;
	}
	
}
