package com.extbridge.daemon.domain;
import java.util.*;
import java.util.function.Predicate;

/** Track only successful changes made by this process. Failed restores remain pending. */
public final class InputAssociationLease {
    private final Set<String> owned=new LinkedHashSet<>();
    public synchronized boolean bind(String descriptor,Predicate<String> add){
        if(descriptor==null||owned.contains(descriptor))return false;
        if(!add.test(descriptor))return false;
        owned.add(descriptor);return true;
    }
    public synchronized void clear(Predicate<String> remove){
        Iterator<String> it=owned.iterator();
        while(it.hasNext()){
            String descriptor=it.next();
            if(remove.test(descriptor))it.remove();
        }
    }
    public synchronized boolean pending(String descriptor){return owned.contains(descriptor);}
    public synchronized int ownedCount(){return owned.size();}
}
