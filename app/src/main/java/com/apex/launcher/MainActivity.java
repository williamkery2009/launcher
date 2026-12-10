package com.apex.launcher;
import android.app.*;import android.os.*;import android.content.*;import android.provider.Settings;import android.text.InputType;import android.widget.*;import android.view.*;
public class MainActivity extends Activity {
 static {System.loadLibrary("apex_engine");}
 static native String execute(String dir,int port,String code,int action);
 final String GAME="com.krafton.bgmilite";
 LinearLayout root; EditText pairPort,code,connectPort; TextView status; boolean busy=false; Switch overlay;
 void label(String s){TextView t=new TextView(this);t.setText(s);t.setTextSize(16);root.addView(t);}
 EditText field(String hint){EditText e=new EditText(this);e.setHint(hint);e.setInputType(InputType.TYPE_CLASS_NUMBER);e.setSingleLine();root.addView(e);return e;}
 void button(String s,Runnable r){Button b=new Button(this);b.setText(s);b.setAllCaps(false);root.addView(b);b.setOnClickListener(v->{if(!busy)r.run();});}
 public void onCreate(Bundle b){super.onCreate(b);ScrollView scroll=new ScrollView(this);root=new LinearLayout(this);root.setOrientation(1);root.setPadding(32,48,32,32);scroll.addView(root);setContentView(scroll);
 scroll.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets a=i.getInsets(WindowInsets.Type.systemBars());v.setPadding(a.left,a.top,a.right,a.bottom);}return i;});
 label("APEX X / 90 FPS TARGET");label("Native Rust engine • local wireless debugging • no root");label("Enable wireless debugging. Use split screen to keep the pairing dialog open. Enter only ports, not the IP address.");button("Developer options",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)));
 pairPort=field("Pairing port");code=field("Six digit pairing code");button("Pair locally",()->run(0,pairPort));connectPort=field("Wireless debugging connection port");connectPort.setText(getPreferences(0).getString("port",""));
 button("Inspect native game modes",()->run(1,connectPort));button("Boost & launch BGMI Air",()->run(2,connectPort));button("Set Standard mode",()->run(3,connectPort));button("Set Battery mode",()->run(4,connectPort));
 overlay=new Switch(this);overlay.setText("Show measured FPS overlay");root.addView(overlay);button("Stop FPS overlay",()->stopService(new Intent(this,FpsService.class)));button("Allow FPS overlay",()->startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName()))));
 status=new TextView(this);status.setTextIsSelectable(true);root.addView(status);label("Performance mode is a system request, not an FPS unlock. No game files or thermal limits are changed. Disable wireless debugging when finished.");}
 void run(int action,EditText field){int port;try{port=Integer.parseInt(field.getText().toString());if(port<1||port>65535)throw new Exception();}catch(Exception e){status.setText("Enter a valid port.");return;}if(action==2 && getPackageManager().getLaunchIntentForPackage(GAME)==null){status.setText("BGMI Air not found.");return;}
 if(action==2 && getSystemService(PowerManager.class).getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_SEVERE){status.setText("Device is thermally constrained. Cool before testing.");return;}
 String pin=action==0?code.getText().toString():"";code.setText("");if(action!=0)getPreferences(0).edit().putString("port",String.valueOf(port)).apply();
 busy=true;status.setText("Contacting local Android debugging service…");new Thread(()->{String res=execute(new java.io.File(getFilesDir(),"adb").getAbsolutePath(),port,pin,action);runOnUiThread(()->{busy=false;status.setText(res==null?"Native error":res);if(action==2&&res!=null&&res.startsWith("OK\n")&&!res.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(error|failed|not supported|not available|unsupported|exception).*")){Intent i=getPackageManager().getLaunchIntentForPackage(GAME);if(i!=null){if(overlay.isChecked()&&Settings.canDrawOverlays(this)){startForegroundService(new Intent(this,FpsService.class).putExtra("port",port));}startActivity(i);}}});}).start();}
}
