/** A driver: adds a vehicle plate and a vehicle type to the data inherited from Person. */
public class Driver extends Person implements IDriver {
    private final String vehiclePlate;
    private final VehicleType vehicleType;

    /**
     * Creates a driver. Throws IllegalArgumentException if the phone number or the
     * plate has the wrong format, or if the vehicle type is null.
     */
    public Driver(int id, String name, String phoneNumber, String vehiclePlate, VehicleType vehicleType) {
        super(id, name, phoneNumber);
        if (!isValidPlate(vehiclePlate))
            throw new IllegalArgumentException(
                    "Plate must be 3 uppercase letters followed by 4 digits: " + vehiclePlate);
        if (vehicleType == null)
            throw new IllegalArgumentException("Vehicle type is required");
        this.vehiclePlate = vehiclePlate;
        this.vehicleType = vehicleType;
    }

    /** Returns true if the text is 3 uppercase letters (A-Z) followed by 4 digits (0-9). */
    public static boolean isValidPlate(String plate) {
        if (plate == null || plate.length() != 7)
            return false;
        for (int i = 0; i < 3; i++) {
            char c = plate.charAt(i);
            if (c < 'A' || c > 'Z')
                return false;
        }
        for (int i = 3; i < 7; i++) {
            char c = plate.charAt(i);
            if (c < '0' || c > '9')
                return false;
        }
        return true;
    }

    @Override
    public String getVehiclePlate() {
        return vehiclePlate;
    }

    @Override
    public VehicleType getVehicleType() {
        return vehicleType;
    }

    /** By ID. Two comparisons rather than a subtraction, which can overflow. */
    @Override
    public int compareTo(IDriver other) {
        if (getId() < other.getId())
            return -1;
        if (getId() > other.getId())
            return 1;
        return 0;
    }

    @Override
    public String toString() {
        return super.toString() + ", Plate: " + vehiclePlate + ", Vehicle: " + vehicleType;
    }
}
