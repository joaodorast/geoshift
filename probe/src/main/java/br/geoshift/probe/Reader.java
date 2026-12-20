package br.geoshift.probe;

import android.app.Activity;
import android.content.Intent;
import android.location.*;
import android.os.Bundle;
import android.widget.*;
import java.util.Locale;

public class Reader extends Activity implements LocationListener {
    private LocationManager manager;
    private TextView gps, network, fused;
    private String coords;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        manager = getSystemService(LocationManager.class);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(android.view.Gravity.CENTER);
        TextView title = new TextView(this);
        title.setText("Leitor GPS  /  aplicativo externo");
        title.setTextSize(20);
        root.addView(title);
        gps = new TextView(this);
        network = new TextView(this);
        fused = new TextView(this);
        for (TextView row : new TextView[]{gps,network,fused}) {
            row.setTextSize(18);
            row.setPadding(15,40,15,40);
            root.addView(row);
        }
        Button send = new Button(this);
        send.setText("Compartilhar localmente");
        send.setOnClickListener(v -> {
            if (coords != null) startActivity(new Intent(this,Receiver.class)
                .setAction(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT,"geo:" + coords));
        });
        root.addView(send);
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        try {
            for (String provider : new String[]{"gps","network","fused"}) {
                if (manager.getAllProviders().contains(provider))
                    manager.requestLocationUpdates(provider, 0, 0, this);
            }
        } catch (SecurityException denied) { gps.setText("Permissão necessária"); }
    }

    @Override public void onLocationChanged(Location loc) {
        boolean isGps = "gps".equals(loc.getProvider());
        String value = String.format(Locale.US,"%.6f,%.6f",loc.getLatitude(),loc.getLongitude());
        if (isGps) coords = value;
        (isGps ? gps : "fused".equals(loc.getProvider()) ? fused : network).setText(loc.getProvider() + " " + value + " mock=" + loc.isFromMockProvider());
    }
    @Override public void onPause() { manager.removeUpdates(this); super.onPause(); }
    @Override public void onProviderEnabled(String s) {}
    @Override public void onProviderDisabled(String s) {}
    @Override public void onStatusChanged(String s,int code,Bundle b) {}
}
