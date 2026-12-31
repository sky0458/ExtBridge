package com.extbridge.helper.sky0458.repo;
public interface PairNotificationRepository<C>{
    void keepProcessAlive(C context);
    boolean connected();
}
