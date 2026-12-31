package com.extbridge.helper.sky0458.model;
/** Secret input is transient; never stringify the code for logs. */
public final class PairingInput {
    public final String host,code;
    public final int port;
    public PairingInput(String host,int port,String code){this.host=host;this.port=port;this.code=code;}
}
