package es.filtro.rojo;

import android.content.SharedPreferences;
import android.service.quicksettings.TileService;

public class Tile extends TileService {
    private void paint() {
        boolean on = getSharedPreferences("f", MODE_PRIVATE).getBoolean("on", false);
        getQsTile().setState(on ? android.service.quicksettings.Tile.STATE_ACTIVE
                : android.service.quicksettings.Tile.STATE_INACTIVE);
        getQsTile().updateTile();
    }
    @Override public void onStartListening() { paint(); }
    @Override public void onClick() {
        SharedPreferences p = getSharedPreferences("f", MODE_PRIVATE);
        p.edit().putBoolean("on", !p.getBoolean("on", false)).apply();
        FilterService.sync(this);
        paint();
    }
}
