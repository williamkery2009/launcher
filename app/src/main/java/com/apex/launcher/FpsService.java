package com.apex.launcher;
import android.app.*;import android.content.*;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;import android.graphics.PixelFormat;
public class FpsService extends Service{
 WindowManager wm;TextView badge;volatile boolean running;Thread worker;String host;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){
 if(i!=null&&"stop".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}if(running)return START_NOT_STICKY;if(i==null||!Settings.canDrawOverlays(this)){stopSelf();return START_NOT_STICKY;}
 NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("fps","FPS overlay",NotificationManager.IMPORTANCE_LOW));
 PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,FpsService.class).setAction("stop"),PendingIntent.FLAG_IMMUTABLE);
 startForeground(4,new Notification.Builder(this,"fps").setSmallIcon(android.R.drawable.ic_menu_info_details).setContentTitle("APEX FPS measurement").setContentText("Return to APEX or stop the overlay").addAction(new Notification.Action.Builder(null,"Stop",stop).build()).build());
 wm=getSystemService(WindowManager.class);badge=new TextView(this);badge.setText("FPS --");badge.setTextColor(0xff80ffad);badge.setBackgroundColor(0xbb000000);badge.setTextSize(13);badge.setPadding(12,6,12,6);
 WindowManager.LayoutParams p=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.RIGHT;p.x=12;p.y=32;p.alpha=.75f;try{wm.addView(badge,p);}catch(Exception e){stopSelf();return START_NOT_STICKY;}
 host=i.getStringExtra("host");if(host==null||!MainActivity.isLocalAddress(host)){stopSelf();return START_NOT_STICKY;}int port=i.getIntExtra("port",0);running=true;worker=new Thread(()->measure(port));worker.start();return START_NOT_STICKY;}
 void show(String s){new Handler(Looper.getMainLooper()).post(()->{if(running&&badge!=null)badge.setText(s);});}
 String call(int port,String layer,int action){return MainActivity.execute(new java.io.File(getFilesDir(),"adb").getAbsolutePath(),host,port,layer,action);}
 void measure(int port){String layer=null;long previous=0;int misses=0;while(running){try{
 if(layer==null){String list=call(port,"",5);if(list!=null&&list.startsWith("OK\n"))for(String l:list.split("\n")){if(l.contains("com.krafton.bgmilite")&&l.contains("SurfaceView")&&!l.contains("Background")){layer=l.trim();break;}}}
 if(layer==null){show("FPS --");}else{String out=call(port,layer,6);java.util.TreeSet<Long> times=new java.util.TreeSet<>();if(out!=null&&out.startsWith("OK\n"))for(String line:out.split("\n")){String[] a=line.trim().split("\\s+");if(a.length==3)try{long t=Long.parseLong(a[1]);if(t>0&&t<Long.MAX_VALUE)times.add(t);}catch(NumberFormatException ignored){}}
 if(times.size()>1){long last=times.last();if(last!=previous){long first=times.first();long duration=last-first;double fps=(times.size()-1)*1e9/duration;show(duration>0&&fps<=300?String.format(java.util.Locale.US,"%.0f FPS",fps):"FPS --");previous=last;misses=0;}else{show("FPS --");if(++misses>=2){layer=null;previous=0;}}}else{show("FPS --");layer=null;previous=0;}}
 Thread.sleep(1500);}catch(Exception e){show("FPS --");break;}}}
 @Override public void onDestroy(){running=false;if(worker!=null)worker.interrupt();if(wm!=null&&badge!=null)try{wm.removeView(badge);}catch(Exception ignored){}super.onDestroy();}
}
