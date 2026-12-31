package com.extbridge.daemon.repo.database;

import com.extbridge.daemon.repo.SettingsRepository;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Fork-local files. Replace atomically in the same directory; never follow a symlink. */
public final class FileSettingsRepository implements SettingsRepository {
    private final Path config,rules;
    public FileSettingsRepository(Path config,Path rules){this.config=config;this.rules=rules;}
    @Override public String readConfig(){
        if(!Files.isRegularFile(config,LinkOption.NOFOLLOW_LINKS))return null;
        try(java.io.BufferedReader reader=Files.newBufferedReader(config,StandardCharsets.UTF_8)){
            return reader.readLine();
        }catch(IOException e){return null;}
    }
    @Override public List<String> readAppRules(){
        if(!Files.exists(rules,LinkOption.NOFOLLOW_LINKS))return null;
        if(!Files.isRegularFile(rules,LinkOption.NOFOLLOW_LINKS))return Collections.emptyList();
        try {return Files.readAllLines(rules,StandardCharsets.UTF_8);}
        catch(IOException e){return Collections.emptyList();}
    }
    @Override public void writeConfig(String data){write(config,data);}
    @Override public void writeAppRules(String data){write(rules,data);}
    private static void write(Path target,String data){
        Path temp=null;
        try{
            if(Files.isSymbolicLink(target))return;
            temp=Files.createTempFile(target.toAbsolutePath().getParent(),".skybridge-", ".tmp");
            Files.write(temp,data.getBytes(StandardCharsets.UTF_8),StandardOpenOption.TRUNCATE_EXISTING);
            try{Files.move(temp,target,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);}
            catch(AtomicMoveNotSupportedException e){ /* preserve existing contents rather than risk partial overwrite */ }
        }catch(IOException ignored){}
        finally{if(temp!=null)try{Files.deleteIfExists(temp);}catch(IOException ignored){}}
    }
}
