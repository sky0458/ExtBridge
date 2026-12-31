package com.extbridge.helper.sky0458.repo.manager.activation;
import android.content.Context;
import android.util.Log;
import java.io.*;
import java.security.MessageDigest;
import java.util.Locale;
/** Only reads the paired APK's bundled daemon asset and writes fork-private stage. */
public final class DaemonArtifactRepository {
    private static final String TAG="ExtBridgeAdb";
    private DaemonArtifactRepository(){}
    public static String computeAssetJarSha256(Context ctx) {
        if (ctx == null) return "";
        try (InputStream in = ctx.getAssets().open("extbridge.jar")) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
            }
            byte[] dig = md.digest();
            StringBuilder hex = new StringBuilder(64);
            for (byte b : dig) {
                hex.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            return hex.toString();
        } catch (Throwable t) {
            return "";
        }
    }

    public static String[] stageBridgeJarWithSha256(Context ctx) {
        File outFile = new File(ctx.getFilesDir(), "extbridge_stage.jar");
        try (InputStream in = ctx.getAssets().open("extbridge.jar");
             OutputStream out = new FileOutputStream(outFile, false)) {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) {
                md.update(buf, 0, n);
                out.write(buf, 0, n);
            }
            out.flush();
            outFile.setReadable(false, false);
            outFile.setReadable(true, true);
            outFile.setWritable(false, false);
            outFile.setWritable(true, true);
            byte[] dig = md.digest();
            StringBuilder hex = new StringBuilder(64);
            for (byte b : dig) {
                hex.append(String.format(Locale.US, "%02x", b & 0xff));
            }
            return new String[]{outFile.getAbsolutePath(), hex.toString()};
        } catch (Throwable t) {
            Log.w(TAG, "stageBridgeJar failed", t);
            return null;
        }
    }

    public static com.extbridge.helper.sky0458.model.ArtifactBytes readBytes(Context ctx){
        try(InputStream in=ctx.getAssets().open("extbridge.jar");ByteArrayOutputStream out=new ByteArrayOutputStream(96*1024)){
            MessageDigest md=MessageDigest.getInstance("SHA-256");byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))>0){md.update(buf,0,n);out.write(buf,0,n);}
            StringBuilder hex=new StringBuilder(64);for(byte b:md.digest())hex.append(String.format(Locale.US,"%02x",b&0xff));
            return new com.extbridge.helper.sky0458.model.ArtifactBytes(out.toByteArray(),hex.toString());
        }catch(Throwable failure){return null;}
    }
}
