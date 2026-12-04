// File: Reservation.java
import java.io.Serializable;

public class Reservation implements Payable, Serializable {
	private static final long serialVersionUID = 1L;
	
	private int reservationId;
	private Customer reservationCustomer;
	private Pitch reservedPitch;
	private int time;
	
	public Reservation(int reservationId, Customer reservationCustomer, Pitch reservedPitch, int time){
		this.reservationId = reservationId;
		this.reservationCustomer = reservationCustomer;
		this.reservedPitch = reservedPitch;
		this.time = time;
	}
	public Reservation(Reservation r) {
		this.reservationId =r.reservationId;
		this.reservationCustomer = r.reservationCustomer;
		this.reservedPitch = r.reservedPitch;
		this.time = r.time;
	}

	@Override
	public double calculateFee() {
		return reservedPitch.getHourlyRate() * time;
	}

	public int getReservationId() {
		return reservationId;
	}

	public Customer getReservationCustomer() {
		return reservationCustomer;
	}
	
	public Pitch getReservedPitch() {
		return reservedPitch;
	}

	public int getTime() {
		return time;
	}

	// One line summary used in the lists
	@Override
	public String toString() {
		return "Res ID: " + reservationId + " | Customer: " + reservationCustomer.getName()
				+ " | " + reservedPitch + " | Hours: " + time + " | Fee: " + calculateFee() + " SAR";
	}

	// Detailed text shown after a booking is confirmed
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
	
	public void display() {
		System.out.println(this);
	}
}
