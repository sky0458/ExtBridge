package android.os;
public class Parcel{
    public String expected="com.extbridge.daemon.IBridgeControl",written;
    public int reads;
    public void enforceInterface(String desc){reads++;if(!desc.equals(expected))throw new SecurityException("bad descriptor");}
    public void writeString(String value){written=value;}
}
