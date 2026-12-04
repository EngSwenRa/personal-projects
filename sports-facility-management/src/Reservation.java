// File: Reservation.java
import java.io.Serializable;

/**
 * A booking of a pitch by a customer for a number of hours. It has a duration only,
 * with no date or start time.
 */
public class Reservation implements Payable, Serializable {
	private static final long serialVersionUID = 1L;
	
	private int reservationId;
	private Customer reservationCustomer;
	private Pitch reservedPitch;
	private int time;
	
	/**
	 * Creates a reservation. The values are stored as given; validation is done by
	 * {@link ReservationSystem#addReservation}.
	 *
	 * @param reservationId       the reservation ID
	 * @param reservationCustomer the customer who books
	 * @param reservedPitch       the booked pitch
	 * @param time                the duration in hours
	 */
	public Reservation(int reservationId, Customer reservationCustomer, Pitch reservedPitch, int time){
		this.reservationId = reservationId;
		this.reservationCustomer = reservationCustomer;
		this.reservedPitch = reservedPitch;
		this.time = time;
	}
	/**
	 * Creates a shallow copy of a reservation: the customer and pitch objects are shared with the original.
	 *
	 * @param r the reservation to copy
	 * @throws NullPointerException if {@code r} is {@code null}
	 */
	public Reservation(Reservation r) {
		this.reservationId =r.reservationId;
		this.reservationCustomer = r.reservationCustomer;
		this.reservedPitch = r.reservedPitch;
		this.time = r.time;
	}

	/**
	 * Calculates the fee as the hourly rate of the pitch multiplied by the duration.
	 *
	 * @return the total fee
	 */
	@Override
	public double calculateFee() {
		return reservedPitch.getHourlyRate() * time;
	}

	/**
	 * Returns the reservation ID.
	 *
	 * @return the reservation ID
	 */
	public int getReservationId() {
		return reservationId;
	}

	/**
	 * Returns the customer who made the reservation.
	 *
	 * @return the customer
	 */
	public Customer getReservationCustomer() {
		return reservationCustomer;
	}
	
	/**
	 * Returns the booked pitch.
	 *
	 * @return the pitch
	 */
	public Pitch getReservedPitch() {
		return reservedPitch;
	}

	/**
	 * Returns the duration.
	 *
	 * @return the duration in hours
	 */
	public int getTime() {
		return time;
	}

	/**
	 * Returns a one-line summary, used in the reservation lists.
	 *
	 * @return the summary
	 */
	@Override
	public String toString() {
		return "Res ID: " + reservationId + " | Customer: " + reservationCustomer.getName()
				+ " | " + reservedPitch + " | Hours: " + time + " | Fee: " + calculateFee() + " SAR";
	}

	/**
	 * Builds the multi-line text shown after a booking is confirmed.
	 *
	 * @return the confirmation text, framed by separator lines
	 */
	public String getConfirmationText() {
		String line = "-----------------------------------\n";
		return line
				+ "Reservation ID : " + reservationId + "\n"
				+ "Customer       : " + reservationCustomer.getName() + "\n"
				+ "Customer ID    : " + reservationCustomer.getId() + "\n"
				+ "Pitch          : " + reservedPitch + "\n"
				+ "Duration       : " + time + " hours\n"
				+ "Total Fee      : " + calculateFee() + " SAR\n"
				+ line;
	}
	
	/**
	 * Prints the text of {@link #toString()} to standard output.
	 */
	public void display() {
		System.out.println(this);
	}
}
