package com.extbridge.helper.sky0458.repo.manager;

/** An old death/failed ping cannot clear a replacement transport instance. */
public final class OwnedConnection<T> {
    private T current;
    private long generation;
    public synchronized void install(T value){if(current!=value){current=value;generation++;}}
    public synchronized boolean clear(T expected){if(current!=expected)return false;current=null;generation++;return true;}
    public synchronized T current(){return current;}
    public synchronized long generation(){return generation;}
}
