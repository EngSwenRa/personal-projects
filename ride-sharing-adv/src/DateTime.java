
public class DateTime implements IDateTime {
	private final int year;
    private final int month;
    private final int day;
    private final int hour;
    private final int minute;
    
    /**
     * Creates a date/time after checking month 1-12, day 1-31, hour 0-23 and minute 0-59.
     * Throws IllegalArgumentException if a value is out of range.
     */
    public DateTime(int year,int month,int day,int hour,int minute) {
    	 if (month < 1 || month > 12 || day < 1 || day > 31)
             throw new IllegalArgumentException("Date is invalid");
         if (hour < 0 || hour > 23 || minute < 0 || minute > 59)
             throw new IllegalArgumentException("Time is invalid");
    	
    	this.year=year;
    	this.month=month;
    	this.day=day;
    	this.hour=hour;
    	this.minute=minute;
    }
	/** Returns the year. */
	@Override
	public int getYear() {
		
		return year;
	}

	/** Returns the month (1-12). */
	@Override
	public int getMonth() {
		
		return month;
	}

	/** Returns the day of the month (1-31). */
	@Override
	public int getDay() {
		
		return day;
	}

	/** Returns the hour (0-23). */
	@Override
	public int getHour() {
		
		return hour;
	}

	/** Returns the minute (0-59). */
	@Override
	public int getMinute() {
		
		return minute;
	}
	/** Helper: writes a number with at least two digits (7 becomes "07"). */
	private String twoDigits(int x) {
        if (x < 10)
            return "0" + x;
        return "" + x;
    }

	/** Returns the date/time as text in the form MM/DD/YYYY HH:MM. */
	@Override
	public String format() {
        return twoDigits(month) + "/" + twoDigits(day) + "/" + year + " "
                + twoDigits(hour) + ":" + twoDigits(minute);
    }

	/**
	 * Compares two date/times in time order: year, then month, day, hour and minute.
	 * Returns a negative number if this one is earlier, 0 if equal, positive if later.
	 */
	@Override
	 public int compareTo(IDateTime other) {
        if (year != other.getYear())
            return year - other.getYear();
        if (month != other.getMonth())
            return month - other.getMonth();
        if (day != other.getDay())
            return day - other.getDay();
        if (hour != other.getHour())
            return hour - other.getHour();
        return minute - other.getMinute();
    }
	/**
	 * Builds a DateTime from text in the form MM/DD/YYYY HH:MM.
	 * Throws an exception if the text does not follow that format.
	 */
	public static DateTime parse(String text) {
        String[] parts = text.trim().split(" ");
        String[] date = parts[0].split("/");
        String[] time = parts[1].split(":");
        int month = Integer.parseInt(date[0]);
        int day = Integer.parseInt(date[1]);
        int year = Integer.parseInt(date[2]);
        int hour = Integer.parseInt(time[0]);
        int minute = Integer.parseInt(time[1]);
        return new DateTime(year, month, day, hour, minute);
    }

	}


