package edu.auk.sdt202.sat.scheduling;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;


public final class TimeSlot {

    
    public static final String[] PERIOD_LABELS = {
        "09:00–10:30", "10:45–12:15", "13:00–14:30",
        "14:45–16:15", "16:30–18:00", "18:15–19:45", "20:00–21:30"
    };

    public static final String[] DAYS = {"Mon", "Tue", "Wed", "Thu", "Fri"};

    private final int    id;
    private final String label;
    private final String day;     
    private final int    period;  

    
    @JsonCreator
    public TimeSlot(@JsonProperty("id")     int    id,
                    @JsonProperty("label")  String label,
                    @JsonProperty("day")    String day,
                    @JsonProperty("period") Integer period) {
        this.id     = id;
        this.label  = label;
        this.day    = day;
        this.period = period != null ? period : 0;
    }

    
    public TimeSlot(int id, String label) {
        this(id, label, null, 0);
    }

    
    public static TimeSlot of(int dayIndex, int period) {
        String day   = DAYS[dayIndex];
        String label = day + " " + PERIOD_LABELS[period];
        int    id    = dayIndex * PERIOD_LABELS.length + period + 1;
        return new TimeSlot(id, label, day, period);
    }

    @JsonProperty("id")     public int    id()     { return id; }
    @JsonProperty("label")  public String label()  { return label; }
    @JsonProperty("day")    public String day()    { return day; }
    @JsonProperty("period") public int    period() { return period; }

    
    public boolean isAdjacentTo(TimeSlot other) {
        return day != null && day.equals(other.day) && other.period == this.period + 1;
    }

    @Override
    public String toString() { return label; }
}
