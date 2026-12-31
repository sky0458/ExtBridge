package android.view;
public class KeyCharacterMap{
    public static final int VIRTUAL_KEYBOARD=-1;
    public static KeyCharacterMap load(int id){return new KeyCharacterMap();}
    public KeyEvent[] getEvents(char[] chars){
        KeyEvent[] out=new KeyEvent[chars.length*2];for(int i=0;i<chars.length;i++){
            out[2*i]=new KeyEvent(1,1,0,chars[i],0,0,-1,0,8,257);
            out[2*i+1]=new KeyEvent(1,2,1,chars[i],0,0,-1,0,8,257);
        }return out;
    }
}
