package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.repo.LocalAddressesRepository;

/** Only loopback and numeric local addresses; arbitrary names never trigger DNS. */
public final class LocalActivationDomain {
    private final LocalAddressesRepository repo;
    public LocalActivationDomain(LocalAddressesRepository repo){this.repo=repo;}
    public String localIpv4(){return repo.localIpv4();}
    public boolean allowed(String input){
        if(input==null)return false;
        String h=input.trim();
        if(h.startsWith("[")&&h.endsWith("]")&&h.length()>2)h=h.substring(1,h.length()-1);
        int zone=h.indexOf('%');if(zone>=0)h=h.substring(0,zone);
        if(h.isEmpty())return false;
        if("127.0.0.1".equals(h)||"localhost".equalsIgnoreCase(h)||"::1".equals(h))return true;
        if(h.contains(":")){
            if(!h.matches("^[0-9a-fA-F.:]+$"))return false;
        }else{
            if(!h.matches("^[0-9]+\\.[0-9]+\\.[0-9]+\\.[0-9]+$"))return false;
            for(String part:h.split("\\."))try{if(Integer.parseInt(part)>255)return false;}catch(NumberFormatException invalid){return false;}
        }
        return repo.ownsNumericAddress(h);
    }
}
