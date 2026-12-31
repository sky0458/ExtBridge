package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.PairingInput;

/** Preserve original accepted notification input formats without storing the pairing code. */
public final class PairingInputDomain {
    private PairingInputDomain(){}
    private static int intOr(String text,int fallback){try{return Integer.parseInt(text.trim());}catch(RuntimeException invalid){return fallback;}}
    public static PairingInput parse(String raw,String discoveredHost,int discoveredPort,String defaultHost){
        String cleaned=raw==null?"":raw.trim().replace('：',':');
        String host=discoveredHost!=null&&!discoveredHost.isEmpty()?discoveredHost:defaultHost,code="";
        int port=discoveredPort;
        String[] parts=cleaned.split("[\\s:]+");
        if(parts.length==1)code=parts[0];
        else if(parts.length==2){
            if(parts[0].length()==6&&parts[1].length()!=6){code=parts[0];port=intOr(parts[1],port);}
            else{port=intOr(parts[0],port);code=parts[1];}
        }else if(parts.length>=3){host=parts[0];port=intOr(parts[1],port);code=parts[2];}
        return new PairingInput(host,port,code);
    }
    public static boolean validPort(int port){return port>0&&port<=65535;}
}
