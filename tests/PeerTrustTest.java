import com.extbridge.common.domain.PeerTrustDomain;
import com.extbridge.daemon.domain.HelperIdentityDomain;
import com.extbridge.daemon.repo.HelperIdentityRepository;
import java.security.MessageDigest;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;

public final class PeerTrustTest {
    static int checks=0;
    static void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;System.out.println("PASS "+name);}
    static class Repo implements HelperIdentityRepository{
        boolean available=true;int uid=12345,lookups;long time=6000;byte[] signer={1,2,3};
        public boolean available(){return available;}
        public int currentUid(){return uid;}
        public long uptimeMillis(){return time;}
        public byte[] soleSigner(){lookups++;return signer;}
    }
    public static void main(String[] args)throws Exception{
        Repo r=new Repo();
        StringBuilder hex=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(r.signer))hex.append(String.format(Locale.US,"%02x",b&0xff));String pin=hex.toString();
        HelperIdentityDomain d=new HelperIdentityDomain(r,pin);
        check(d.verifiedUid()==r.uid&&r.lookups==1,"T5 exact sole signer verified");
        r.time+=4999;check(d.verifiedUid()==r.uid&&r.lookups==1,"T5 existing 5-second same UID cache");
        r.time+=1;r.signer=new byte[]{4};
        check(d.verifiedUid()==-1&&r.lookups==2,"T5 stale certificate reverified and rejected");
        r.signer=null;r.uid=23456;check(d.verifiedUid()==-1,"T5 missing/multi signer no UID");
        r.signer=new byte[]{1,2,3};check(d.verifiedUid()==23456,"T5 different UID requires fresh correct signer");
        r.uid=-1;check(d.verifiedUid()==-1,"T5 missing package denied");
        r.uid=23456;r.available=false;check(d.verifiedUid()==-1,"T5 missing context denied");
        r.available=true;check(new HelperIdentityDomain(r,"").verifiedUid()==-1,"T5 empty owner pin denied");
        AtomicInteger lazy=new AtomicInteger();java.util.function.IntSupplier verified=()->{lazy.incrementAndGet();return 12345;};
        check(PeerTrustDomain.daemonCaller(0,2000,verified)&&PeerTrustDomain.daemonCaller(1000,2000,verified)&&PeerTrustDomain.daemonCaller(2000,2000,verified)&&lazy.get()==0,"T5 system shell owner checks no unnecessary verification");
        check(!PeerTrustDomain.daemonCaller(-1,2000,verified)&&lazy.get()==0,"T5 negative Binder UID denied");
        check(PeerTrustDomain.daemonCaller(12345,2000,verified)&&!PeerTrustDomain.daemonCaller(12346,2000,verified),"T5 only exact verified helper accepted");
        check(PeerTrustDomain.providerCaller(12345,12345)&&!PeerTrustDomain.providerCaller(12346,12345),"T5 provider own UID not arbitrary caller");
        check(PeerTrustDomain.protectedBroadcast(false,false,-1,-1,12345)&&PeerTrustDomain.protectedBroadcast(false,true,-1,-1,12345),"T5 existing signature-permission protected older/unknown identity path");
        check(!PeerTrustDomain.protectedBroadcast(false,true,12346,-1,12345)&&!PeerTrustDomain.daemonBinderPush(false,false,true,12345,-1),"T5 BINDER_PUSH excludes even own non-system UID");
        check(PeerTrustDomain.daemonBinderPush(false,false,true,2000,-1)&&!PeerTrustDomain.daemonBinderPush(true,false,true,2000,-1)&&!PeerTrustDomain.daemonBinderPush(false,true,true,2000,-1),"T5 internal/stopping binder push denied");
        System.out.println("TOTAL PEER TRUST "+checks+" checks");
    }
}
