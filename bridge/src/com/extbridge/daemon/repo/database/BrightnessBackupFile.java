package com.extbridge.daemon.repo.database;
import com.extbridge.daemon.repo.BrightnessBackupRepository;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Durable fork-owned backup; no predictable temp file or unsafe replacement fallback. */
public final class BrightnessBackupFile implements BrightnessBackupRepository {
    private final Path path;
    public BrightnessBackupFile(Path path){this.path=path;}
    public boolean exists(){return Files.isRegularFile(path,LinkOption.NOFOLLOW_LINKS);}
    public String read(){
        if(!exists())return null;
        try(BufferedReader r=Files.newBufferedReader(path,StandardCharsets.UTF_8)){return r.readLine();}
        catch(IOException e){return null;}
    }
    public boolean write(String line){
        if(Files.isSymbolicLink(path))return false;
        Path tmp=null;
        try{
            tmp=Files.createTempFile(path.toAbsolutePath().getParent(),".skybridge-dim-", ".tmp");
            try(FileOutputStream f=new FileOutputStream(tmp.toFile())){
                f.write(line.getBytes(StandardCharsets.UTF_8));f.flush();f.getFD().sync();
            }
            Files.move(tmp,path,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
            return exists()&&Files.size(path)>0;
        }catch(IOException e){return false;}
        finally{if(tmp!=null)try{Files.deleteIfExists(tmp);}catch(IOException ignored){}}
    }
    public boolean clear(){
        if(!exists())return false;
        try{return Files.deleteIfExists(path);}catch(IOException e){return false;}
    }
}
