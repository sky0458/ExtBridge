package com.extbridge.helper.sky0458.model;
/** Read-only bundled daemon asset bytes (not credentials); matching SHA accompanies payload. */
public final class ArtifactBytes {
    private final byte[] data;
    public final String sha256;
    public ArtifactBytes(byte[] data,String sha256){this.data=data.clone();this.sha256=sha256;}
    public byte[] bytes(){return data.clone();}
    public int size(){return data.length;}
}
