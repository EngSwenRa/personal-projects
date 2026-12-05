public class Driver extends Person implements IDriver {
    private String vehiclePlate;
    private VehicleType vehicleType;

    /**
     * Creates a driver. The ID, name and phone number are passed to Person,
     * and the plate is validated by setVehiclePlate.
     */
    public Driver(int driverId, String name, String phoneNumber, String vehiclePlate,
                  VehicleType vehicleType) {
        super(driverId, name, phoneNumber);
        setVehiclePlate(vehiclePlate);
        this.vehicleType = vehicleType;
    }

    /** Returns the driver's vehicle plate. */
    public String getVehiclePlate() {
        return vehiclePlate;
    }

    /**
     * Sets the vehicle plate after checking its format: 3 capital letters then 4 digits (e.g. ABC1234).
     * Throws IllegalArgumentException if the format is wrong.
     */
    public void setVehiclePlate(String vehiclePlate) {
        if (vehiclePlate == null || vehiclePlate.length() != 7)
            throw new IllegalArgumentException("the plate must have 7 characters");
        for (int i = 0; i < 3; i++) {
            char c = vehiclePlate.charAt(i);
            if (c < 'A' || c > 'Z')
                throw new IllegalArgumentException("the plate must start with 3 capitals");
        }
        for (int i = 3; i < 7; i++) {
            char c = vehiclePlate.charAt(i);
            if (c < '0' || c > '9')
                throw new IllegalArgumentException("the plate must end with 4 digits");
        }
        this.vehiclePlate = vehiclePlate;
    }

    /** Returns the driver's vehicle type. */
    public VehicleType getVehicleType() {
        return vehicleType;
    }

    /** Sets the driver's vehicle type. */
    public void setVehicleType(VehicleType vehicleType) {
        this.vehicleType = vehicleType;
    }

    /**
     * Compares two drivers by ID: negative, zero or positive
     * when this ID is smaller than, equal to or larger than the other ID.
     */
    public int compareTo(IDriver other) {
        return getId() - other.getId();
    }

    /** Returns the driver's details (ID, name, phone, plate and vehicle type) as one line. */
    public String toString() {
        return "Driver " + super.toString() + " | Plate: " + vehiclePlate + " | Vehicle: " + vehicleType;
    }

	/** Returns the driver's ID (stored in Person). */
	@Override
	public int getId() {
		
		return super.getId();
	}
}
