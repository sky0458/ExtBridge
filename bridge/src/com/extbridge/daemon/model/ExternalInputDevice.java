package com.extbridge.daemon.model;
/** External non-virtual device fact; descriptor may be absent; presence count is independent. */
public final class ExternalInputDevice{
    public final String descriptor;
    public ExternalInputDevice(String descriptor){this.descriptor=descriptor;}
}
