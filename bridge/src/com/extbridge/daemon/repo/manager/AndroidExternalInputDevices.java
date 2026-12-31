package com.extbridge.daemon.repo.manager;
import android.hardware.input.InputManager;
import android.view.InputDevice;
import java.lang.reflect.Method;
import java.util.*;
import java.util.function.Supplier;
import com.extbridge.daemon.model.ExternalInputDevice;
/** Actual original external/nonvirtual Android input observation and association reflection. */
public final class AndroidExternalInputDevices {
    private final Supplier<InputManager> im;private final Supplier<Method> add,remove;
    public AndroidExternalInputDevices(Supplier<InputManager> im,Supplier<Method> add,Supplier<Method> remove){this.im=im;this.add=add;this.remove=remove;}
    public boolean available(){return im.get()!=null;}
    public boolean addAvailable(){return add.get()!=null;}
    public boolean removeAvailable(){return remove.get()!=null;}
    public void visitDevices(java.util.function.Consumer<ExternalInputDevice> visitor){
        InputManager manager=im.get();if(manager==null)return;
        for(int id:manager.getInputDeviceIds()){
            InputDevice dev=manager.getInputDevice(id);
            if(dev==null||!dev.isExternal()||dev.isVirtual())continue;
            visitor.accept(new ExternalInputDevice(dev.getDescriptor()));
        }
    }
    public boolean cursorDevicePresent(){
        InputManager manager=im.get();if(manager==null)return false;
        for(int id:manager.getInputDeviceIds()){
            InputDevice dev=manager.getInputDevice(id);
            if(dev!=null&&dev.isExternal()&&!dev.isVirtual()){
                int src=dev.getSources();
                if((src&InputDevice.SOURCE_MOUSE)==InputDevice.SOURCE_MOUSE||(src&InputDevice.SOURCE_TOUCHPAD)==InputDevice.SOURCE_TOUCHPAD)return true;
            }
        }
        return false;
    }
    public boolean bind(String descriptor,String uniqueId){
        try{add.get().invoke(im.get(),descriptor,uniqueId);return true;}
        catch(Throwable failed){System.err.println("EXTBRIDGE_ASSOC_ERR "+failed.getClass().getSimpleName());return false;}
    }
    public boolean unbind(String descriptor){
        try{remove.get().invoke(im.get(),descriptor);return true;}
        catch(Throwable failed){System.err.println("EXTBRIDGE_ASSOC_RESTORE_REQUIRED");return false;}
    }
}
