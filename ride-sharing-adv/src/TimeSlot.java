/**
 * A half-open time interval [start, end): start is the pickup date/time and
 * end is the drop-off date/time. Immutable.
 *
 * compareTo returns 0 when two slots overlap, so a schedule BST keyed by
 * TimeSlot finds any overlapping ride with one findKey. A slot that starts
 * exactly when another ends does not overlap it.
 */
public class TimeSlot implements ITimeSlot {
    private final IDateTime start;
    private final IDateTime end;

    /** Creates the slot; throws IllegalArgumentException unless start is before end. */
    public TimeSlot(IDateTime start, IDateTime end) {
        if (start == null || end == null || start.compareTo(end) >= 0)
            throw new IllegalArgumentException("Start must be before end");
        this.start = start;
        this.end = end;
    }

    @Override
    public IDateTime getStart() {
        return start;
    }

    @Override
    public IDateTime getEnd() {
        return end;
    }

    /** Negative if this slot ends at or before other starts, positive if it starts at or after other ends, 0 if they overlap. */
    @Override
    public int compareTo(ITimeSlot other) {
        if (end.compareTo(other.getStart()) <= 0)
            return -1;
        if (start.compareTo(other.getEnd()) >= 0)
            return 1;
        return 0;
    }

    @Override
    public String toString() {
        return start.format() + " - " + end.format();
    }
}
