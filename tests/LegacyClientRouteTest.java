import com.extbridge.helper.sky0458.repo.LegacyClientRepository;
import com.extbridge.helper.sky0458.domain.LegacyClientDomain;
import com.extbridge.helper.sky0458.service.LegacyClientService;
import com.extbridge.helper.sky0458.model.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.function.Supplier;

public final class LegacyClientRouteTest {
    public static void main(String[] ignored)throws Exception{
        final Object[][] seen={null};final Method[] methodSeen={null};final Object[] resultSeen={null};
        @SuppressWarnings("unchecked") LegacyClientRepository<Object,Object,Object,Object> repo=(LegacyClientRepository<Object,Object,Object,Object>)Proxy.newProxyInstance(
            LegacyClientRepository.class.getClassLoader(),new Class<?>[]{LegacyClientRepository.class},(proxy,m,args)->{
                methodSeen[0]=m;seen[0]=args;
                Class<?> ret=m.getReturnType();
                Object out=null;
                if(ret==int.class)out=-2;else if(ret==boolean.class)out=false;else if(ret==int[].class)out=new int[]{2,3,-1};
                else if(ret==String.class)out="fixture";else if(ret==List.class)out=List.of();else if(ret==Map.class)out=Map.of();
                else if(ret==LegacyApplyRecord.class||ret==LegacyStatusRecord.class||ret==LegacySystemRecord.class||ret==LegacySplitRecord.class||ret==LegacyTelemetryRecord.class)out=args[args.length-1];
                else if(ret==LegacySnapshotRecord.class)out=new LegacySnapshotRecord<>();
                else if(ret==Object.class)out=new Object();
                resultSeen[0]=out;return out;
            });
        LegacyClientService<Object,Object,Object,Object> service=new LegacyClientService<>(new LegacyClientDomain<>(repo));
        int count=0;
        for(Method method:LegacyClientRepository.class.getMethods()){
            Class<?>[] types=method.getParameterTypes();Object[] args=new Object[types.length];
            for(int i=0;i<types.length;i++){
                Class<?> type=types[i];
                if(type==int.class)args[i]=i+7;
                else if(type==float.class)args[i]=i+0.25f;
                else if(type==boolean.class)args[i]=true;
                else if(type==String.class)args[i]="fixture"+i;
                else if(type==Runnable.class)args[i]=(Runnable)()->{};
                else if(type==Supplier.class)args[i]=(Supplier<Object>)Object::new;
                else args[i]=type.getConstructor().newInstance();
            }
            Method route=LegacyClientService.class.getMethod(method.getName(),types);
            seen[0]=null;methodSeen[0]=null;resultSeen[0]=null;
            Object out=route.invoke(service,args);
            if(!method.equals(methodSeen[0])||!Arrays.equals(args,seen[0]==null?new Object[0]:seen[0])||!Objects.equals(out,resultSeen[0]))throw new AssertionError(method.getName());
            count++;
            System.out.println("PASS T5 client typed service route "+method.getName());
        }
        if(count!=42)throw new AssertionError("expected 42, got "+count);
        System.out.println("TOTAL CLIENT ROUTES "+count+" checks");
    }
}
