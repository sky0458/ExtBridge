package com.extbridge.helper.sky0458.repo;
public interface LocalAddressesRepository {
    String localIpv4();
    boolean ownsNumericAddress(String address);
}
