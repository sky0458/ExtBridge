package com.extbridge.helper.sky0458.repo.manager;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;

/** Original transaction 15 raw field order and optional tails; pure reader for host goldens. */
public final class LegacyStatusCodec {
    public interface Reader { int readInt(); String readString(); int dataAvail(); }
    private LegacyStatusCodec(){}
    public static boolean decode(LegacyStatusRecord st,Reader reader){
        st.connected=false;
        try{
            if(reader.dataAvail()<52)return false;
                st.extId = reader.readInt();
                st.vdId = reader.readInt();
                st.physW = reader.readInt();
                st.physH = reader.readInt();
                st.physFps = reader.readInt() / 100f;
                st.virtW = reader.readInt();
                st.virtH = reader.readInt();
                st.virtDpi = reader.readInt();
                st.virtFps = reader.readInt() / 100f;
                st.inputToExt = reader.readInt();
                st.cursorX = reader.readInt();
                st.cursorY = reader.readInt();
                st.extInputCnt = reader.readInt();
                if(reader.dataAvail()<4)return false;
                String mr = reader.readString();
                st.modesRaw = mr != null ? mr : "";
                if(reader.dataAvail()<4)return false;
                String rm = reader.readString();
                st.renderMode = (rm != null && !rm.isEmpty()) ? rm : "NONE";
                if (reader.dataAvail() >= 8) {
                    st.mirrorMode = reader.readInt();
                    st.fullscreenPolicy = reader.readInt();
                }
                if (reader.dataAvail() >= 4) {
                    st.virtRot = reader.readInt();
                }
                if (reader.dataAvail() >= 4) {
                    st.injectStatus = reader.readInt();
                }
                if (reader.dataAvail() >= 8) {
                    st.splitActive = reader.readInt();
                    st.splitRatioPct = reader.readInt();
                    if(reader.dataAvail()<4)return false;
                    String s0 = reader.readString();
                    if(reader.dataAvail()<4)return false;
                    String s1 = reader.readString();
                    st.splitSlot0Pkg = s0 != null ? s0 : "";
                    st.splitSlot1Pkg = s1 != null ? s1 : "";
                }
                if (reader.dataAvail() >= 32) {
                    st.mirrorSideMode = reader.readInt();
                    st.sideVdId = reader.readInt();
                    st.d0W = reader.readInt();
                    st.d0H = reader.readInt();
                    st.mirX = reader.readInt();
                    st.mirY = reader.readInt();
                    st.mirW = reader.readInt();
                    st.mirH = reader.readInt();
                }
            st.connected=true;return true;
        }catch(RuntimeException malformed){return false;}
    }
}
