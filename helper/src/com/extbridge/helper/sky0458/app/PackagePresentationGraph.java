package com.extbridge.helper.sky0458.app;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import com.extbridge.helper.sky0458.service.PackagePresentationService;
import com.extbridge.helper.sky0458.domain.PackagePresentationDomain;
import com.extbridge.helper.sky0458.repo.manager.AndroidPackagePresentationRepository;
public final class PackagePresentationGraph{
    private PackagePresentationGraph(){}
    public static PackagePresentationService<PackageManager,Drawable> create(Context c){
        return new PackagePresentationService<>(new PackagePresentationDomain<>(new AndroidPackagePresentationRepository(c)));
    }
}
