package app.islandproto;
import android.content.*;
public class BootReceiver extends BroadcastReceiver{
 public void onReceive(Context c,Intent i){
  if(c.getSharedPreferences("island",Context.MODE_PRIVATE).getBoolean("start_on_boot",true))
   try{c.startForegroundService(new Intent(c,IslandService.class));}catch(Exception ignored){}}}
