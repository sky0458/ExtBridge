package com.extbridge.helper.sky0458.repo;
public interface BridgeRuntimeRepository<C>{void start(C context);default void toggleRemoteBlackout(){} default void fallbackAssign(int slot,String pkg,String cls,Runnable refresh){}}
