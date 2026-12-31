package com.extbridge.daemon.model;
/** Single calendar instance read from the legacy provider, never stored or transmitted beyond status. */
public final class CalendarEntry {
    public final String title;public final long begin;public final int allDay;
    public CalendarEntry(String title,long begin,int allDay){this.title=title;this.begin=begin;this.allDay=allDay;}
}
