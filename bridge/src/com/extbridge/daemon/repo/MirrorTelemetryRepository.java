package com.extbridge.daemon.repo;
import com.extbridge.daemon.model.*;
public interface MirrorTelemetryRepository {
    long uptime();
    AudioOutputFacts audio();
    String mediaDump();
    BatteryOutputFacts battery();
    String wifiDetail();
    long epochMillis();
    void visitCalendar(long dayStart,long dayEnd,java.util.function.Predicate<CalendarEntry> next);
}
