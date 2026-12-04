
/**
 * The kinds of vehicle a driver can have.
 * Used by Driver, DriverList.findByVehicleType / removeByVehicleType,
 * and read from the drivers CSV file with VehicleType.valueOf().
 */
public enum VehicleType {
    SEDAN,
    LUXURY_SEDAN,
    SUV,
    VAN
}
