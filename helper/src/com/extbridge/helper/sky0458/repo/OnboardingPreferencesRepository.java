package com.extbridge.helper.sky0458.repo;
import com.extbridge.helper.sky0458.model.OnboardingFlag;
public interface OnboardingPreferencesRepository<C>{boolean get(C ctx,OnboardingFlag flag);void mark(C ctx,OnboardingFlag flag);}
