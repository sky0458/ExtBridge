package android.os;
public class Binder implements IBinder{
    public static int uid,superCalls;
    public String descriptor;
    public void attachInterface(Object unused,String desc){descriptor=desc;}
    public static int getCallingUid(){return uid;}
    protected boolean onTransact(int c,Parcel d,Parcel r,int f)throws RemoteException{superCalls++;return false;}
    public boolean simulate(int c,Parcel d,Parcel r,int f)throws RemoteException{return onTransact(c,d,r,f);}
}
