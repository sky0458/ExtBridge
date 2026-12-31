package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import com.extbridge.helper.sky0458.repo.PairNotificationRepository;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
public final class AndroidPairNotificationRepository implements PairNotificationRepository<Context>{
    private final Consumer<Context> start;
    private final BooleanSupplier connected;
    public AndroidPairNotificationRepository(Consumer<Context> start,BooleanSupplier connected){this.start=start;this.connected=connected;}
    public void keepProcessAlive(Context context){start.accept(context);}
    public boolean connected(){return connected.getAsBoolean();}
}
