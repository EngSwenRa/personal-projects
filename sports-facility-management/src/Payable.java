
/**
 * Something that has a fee which can be calculated.
 */
public interface Payable {
	
	/**
	 * Calculates the fee amount.
	 *
	 * @return the fee
	 */
	double calculateFee();

}
