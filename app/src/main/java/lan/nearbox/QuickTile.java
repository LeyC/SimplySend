package lan.nearbox;
import android.app.PendingIntent;
import android.content.*;
import android.os.Build;
import android.service.quicksettings.*;

public class QuickTile extends TileService {
    public void onStartListening(){
        super.onStartListening();Tile t=getQsTile();if(t==null)return;
        t.setState(LanService.active==null?Tile.STATE_INACTIVE:Tile.STATE_ACTIVE);
        t.setLabel(LanService.active==null?Lang.text(this, R.string.app_name):Lang.text(this, R.string.msg_stop_sharing_2));t.updateTile();
    }
    @Override public void onClick(){
        super.onClick();
        if(isLocked())unlockAndRun(this::toggle);else toggle();
    }
    private void toggle(){
        if(LanService.active!=null){stopService(new Intent(this,LanService.class));return;}
        Intent open=new Intent(this,Home.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        SharedPreferences p=getSharedPreferences(LanService.PREFS,0);
        boolean ok=p.getBoolean(LanService.ALL,false)?AllStorage.granted(this):!p.getString(LanService.TREE,"").isEmpty();
        if(ok&&!LanService.starting){
            try{LanService.starting=true;LanService.message="";startForegroundService(new Intent(this,LanService.class));return;}
            catch(Exception denied){LanService.starting=false;}
        }
        if(Build.VERSION.SDK_INT>=34)startActivityAndCollapse(PendingIntent.getActivity(this,5,open,PendingIntent.FLAG_IMMUTABLE));
        else startActivityAndCollapse(open);
    }
}
