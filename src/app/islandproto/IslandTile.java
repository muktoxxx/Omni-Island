package app.islandproto;
import android.content.Intent;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
public class IslandTile extends TileService {
    public void onStartListening(){update();}
    void update(){Tile t=getQsTile();if(t==null)return;
        t.setState(IslandService.inst!=null?Tile.STATE_ACTIVE:Tile.STATE_INACTIVE);
        t.setLabel("Dynamic Island");t.updateTile();}
    public void onClick(){
        boolean on=IslandService.inst==null;
        getSharedPreferences("island",MODE_PRIVATE).edit().putBoolean("island_enabled",on).apply();
        if(!on)stopService(new Intent(this,IslandService.class));
        else startForegroundService(new Intent(this,IslandService.class));
        getQsTile().setState(IslandService.inst!=null?Tile.STATE_INACTIVE:Tile.STATE_ACTIVE);
        getQsTile().updateTile();}
}
