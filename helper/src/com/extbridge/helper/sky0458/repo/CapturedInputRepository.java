package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.CapturedMotionSettings;
public interface CapturedInputRepository {
    CapturedMotionSettings settings();
    int[] send(int action,float a1,float a2,float a3);
}
