package com.extbridge.helper.sky0458.domain;
import com.extbridge.helper.sky0458.model.LegacyStatusRecord;
import com.extbridge.helper.sky0458.repo.BlackoutRepository;
/** Do not strand the local blackout overlay on a denied command. Delayed
 * negative results cannot clear a newer local request. Off remains an explicit
 * serial daemon command, so old accepted remote writes are not silently skipped.
 */
public final class BlackoutDomain {
    private final BlackoutRepository repo;
    private long epoch;
    public BlackoutDomain(BlackoutRepository repo){this.repo=repo;}
    public void set(boolean on){
        if(on&&repo.active()&&repo.viewPresent()){repo.updateUi();return;}
        if(on){
            LegacyStatusRecord st=repo.status();
            if(st==null||!st.connected||st.mirrorMode!=0||st.vdId<=0){
                repo.notifyUnavailable();repo.updateUi();return;
            }
            if(!repo.attachView()){
                repo.setActive(false);repo.updateUi();repo.notifyPermissionRequired();return;
            }
            repo.setActive(true);
        }else{
            repo.setActive(false);repo.removeView();
        }
        repo.updateUi();
        long ticket=++epoch;
        repo.scheduleDim(on,accepted->{
            if(ticket==epoch&&on&&!accepted&&repo.active()){
                repo.setActive(false);repo.removeView();repo.updateUi();
            }
            // Even an obsolete reply can prompt a fresh observation, not mutate current UI directly.
            repo.requestPoll();
        });
    }
}
