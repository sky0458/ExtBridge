package com.extbridge.helper.sky0458.repo.manager;
import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.util.LruCache;
/** Existing 48-icon/64-label cache and Drawable clone ownership. */
public final class AndroidPackagePresentationRepository implements com.extbridge.helper.sky0458.repo.PackagePresentationRepository<PackageManager,Drawable> {
    private final Context context;
    public AndroidPackagePresentationRepository(Context context){this.context=context;}
    private final LruCache<String, Drawable> mIconCache = new LruCache<>(48);
    private final LruCache<String, String> mLabelCache = new LruCache<>(64);

    public Drawable cloneDrawable(Drawable d) {
        if (d == null) return null;
        try {
            Drawable.ConstantState cs = d.getConstantState();
            if (cs != null) {
                return cs.newDrawable(context.getResources()).mutate();
            }
        } catch (Throwable ignored) {}
        return d;
    }

    public Drawable getCachedIcon(PackageManager pm, String pkg) {
        Drawable d = mIconCache.get(pkg);
        if (d != null) return cloneDrawable(d);
        try {
            d = pm.getApplicationIcon(pkg);
            if (d != null) {
                mIconCache.put(pkg, d);
                return cloneDrawable(d);
            }
        } catch (Throwable ignored) {}
        return null;
    }

    public String getCachedLabel(PackageManager pm, String pkg) {
        String lbl = mLabelCache.get(pkg);
        if (lbl != null) return lbl;
        try {
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence cs = pm.getApplicationLabel(ai);
            if (cs != null) {
                lbl = cs.toString();
                mLabelCache.put(pkg, lbl);
                return lbl;
            }
        } catch (Throwable ignored) {}
        return pkg;
    }

    public String resolvePkgLabel(String pkg) {
        if (pkg == null || pkg.isEmpty()) return "";
        String cached = mLabelCache.get(pkg);
        if (cached != null) return cached;
        try {
            PackageManager pm = context.getPackageManager();
            ApplicationInfo ai = pm.getApplicationInfo(pkg, 0);
            CharSequence lbl = pm.getApplicationLabel(ai);
            String res = lbl != null ? lbl.toString() : pkg;
            mLabelCache.put(pkg, res);
            return res;
        } catch (Throwable ignored) {
            return pkg;
        }
    }
}
