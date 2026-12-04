
public class Rider  extends Person implements IRider {
	private String email;
    private String homeCity;
    
    
    /**
     * Creates a rider. The ID, name and phone number are passed to Person,
     * and the email and home city are stored here.
     */
    public Rider(String email,String homeCity,int ID,String PhoneNumber,String name) {
    	super(ID,name,PhoneNumber);
    	this.email=email;
    	this.homeCity=homeCity;
    }
	/** Returns the rider's email address. */
	@Override
	public String getEmail() {
		
		return email;
	}

	/** Sets the rider's email address. */
	@Override
	public void setEmail(String email) {
		this.email=email;
		
	}

	/** Returns the rider's home city. */
	@Override
	public String getHomeCity() {
		
		return homeCity;
	}

	/** Sets the rider's home city. */
	@Override
	public void setHomeCity(String homeCity) {
		this.homeCity=homeCity;
		
	}

	/**
	 * Compares two riders by ID: negative, zero or positive
	 * when this ID is smaller than, equal to or larger than the other ID.
	 * RiderList uses this to keep riders sorted and to reject duplicate IDs.
	 */
	@Override
	public int compareTo(IRider other) {
		return getId() - other.getId();
	}
	/** Returns the rider's ID (stored in Person). */
	@Override
	public int getId() {
		
		return super.getId();
	}
	/** Returns the rider's full name (stored in Person). */
	@Override
	public String getName() {
		// TODO Auto-generated method stub
		return super.getName();
	}
	/** Sets the rider's full name (stored in Person). */
	@Override
	public void setName(String name) {
		super.setName(name);
		
	}
	/** Returns the rider's phone number (stored in Person). */
	@Override
	public String getPhoneNumber() {
		
		return super.getPhoneNumber();
	}
	/** Sets the rider's phone number; Person checks that it is 10 digits. */
	@Override
	public void setPhoneNumber(String phoneNumber) {
		super.setPhoneNumber(phoneNumber);
		
	}
	/** Returns the rider's ride history (the list kept in Person, not a copy). */
	@Override
	public LinkedList<IRide> getRideHistory() {
		return super.getRideHistory();
	}
	 /** Returns the rider's details (ID, name, phone, email and home city) as one line. */
	 public String toString() {
	        return "Rider " + super.toString() + " | " + email + " | " + homeCity;
	    }
}
