package dc.gtest.vortex.support;

/**
 * Order #71576: reads the value of a date custom field / step for the date and time pickers. The server stores a System.Date as
 * dd/MM/yyyy (desktop, portal) or dd/MM/yyyy HH:mm, and the pickers used to take split(" ")[1] for the time, so a value without
 * a time closed the app when the field was tapped. A value with or without a time is read; anything that is not a day-first
 * date gives null, and the caller opens the pickers on today / now.
 */
public final class CustomFieldDates {

    private CustomFieldDates() { }

    /**
     * {day, month (1-12), year, hour, minute} of "d/M/yyyy", "d/M/yyyy H:mm" or "d/M/yyyy H:mm:ss" (an older desktop value may
     * add "πμ" / "μμ" / "AM" / "PM"); the time is 00:00 when missing. Null for null, empty or anything else. Never throws.
     */
    public static int[] parse(String value) {
        if (value == null) return null;
        String v = value.trim();
        if (v.isEmpty()) return null;

        String[] parts = v.split("\\s+");
        String[] date = parts[0].split("/");
        if (date.length != 3) return null;

        try {
            int day = Integer.parseInt(date[0].trim());
            int month = Integer.parseInt(date[1].trim());
            int year = Integer.parseInt(date[2].trim());
            int hour = 0;
            int minute = 0;

            if (parts.length > 1) {
                String[] time = parts[1].split(":");
                if (time.length < 2) return null;
                hour = Integer.parseInt(time[0].trim());
                minute = Integer.parseInt(time[1].trim());
                if (parts.length > 2) {
                    String marker = parts[2].trim().toUpperCase();
                    boolean am = marker.equals("ΠΜ") || marker.equals("AM") || marker.equals("Π.Μ.");
                    boolean pm = marker.equals("ΜΜ") || marker.equals("PM") || marker.equals("Μ.Μ.");
                    if (am && hour == 12) hour = 0;
                    if (pm && hour < 12) hour += 12;
                }
            }

            if (day < 1 || day > 31 || month < 1 || month > 12 || year < 1900 || year > 9999) return null;
            if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return null;
            return new int[]{day, month, year, hour, minute};
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
