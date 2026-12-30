package cn.t7.pulse;
import android.system.*;
import android.os.*;
import java.io.*;
import java.util.concurrent.TimeUnit;

public final class FanService extends IFan.Stub {
    private volatile boolean started;
    public FanService(){}
    private Object settingsProvider;
    private java.lang.reflect.Method settingsCall;
    private android.content.AttributionSource shellAttr;
    private final android.os.Binder providerToken=new android.os.Binder();
    public FanService(android.content.Context ctx){
        initDirect();
    }
    private void initDirect(){
        try{
            Object am=Class.forName("android.app.ActivityManager").getMethod("getService").invoke(null);
            Object holder=am.getClass().getMethod("getContentProviderExternal",String.class,int.class,android.os.IBinder.class,String.class)
                .invoke(am,"settings",0,providerToken,"T7");
            Object p=holder.getClass().getField("provider").get(holder);
            java.lang.reflect.Method m=p.getClass().getMethod("call",
                android.content.AttributionSource.class,String.class,String.class,String.class,android.os.Bundle.class);
            shellAttr=new android.content.AttributionSource.Builder(android.os.Process.myUid())
                .setPackageName("com.android.shell").build();
            settingsProvider=p;
            settingsCall=m;
            android.util.Log.i("T7Latency","initDirect OK");
        }catch(Exception e){
            android.util.Log.w("T7Latency","initDirect: "+e);
            settingsProvider=null;settingsCall=null;
        }
    }
    private long sent,written;
    private boolean direct;
    private static long us(){return System.nanoTime()/1000;}
    private void putSetting(String key,String val) throws Exception{
        android.os.Bundle args=new android.os.Bundle();
        args.putString("value",val);
        settingsCall.invoke(settingsProvider,shellAttr,"settings","PUT_system",key,args);
    }
    private String getSetting(String key) throws Exception{
        android.os.Bundle res=(android.os.Bundle)settingsCall.invoke(
            settingsProvider,shellAttr,"settings","GET_system",key,new android.os.Bundle());
        return res==null?null:res.getString("value");
    }
    private static final String DIY="cooling_fan_custom_shell_switch";
    private boolean put(boolean on) throws Exception{
        putSetting(DIY,on?"1":"0");
        return true;
    }
    // A manual test is a bounded pulse. Game output stays active only while
    // both the input loop and foreground monitor are making progress.
    private volatile long inputBeat,focusBeat;
    private java.util.concurrent.ScheduledFuture<?> guard;
    private synchronized void disarm(){
        if(guard!=null){guard.cancel(false);guard=null;}
    }
    private long epoch;
    private void arm(boolean fromGame){
        disarm();
        final long id=++epoch;
        if(!fromGame){
            guard=guardPool.schedule(()->expire(false,id),1000,TimeUnit.MILLISECONDS);
        }else{
            inputBeat=now();
            guard=guardPool.scheduleWithFixedDelay(()->expire(true,id),100,100,TimeUnit.MILLISECONDS);
        }
    }
    private synchronized void expire(boolean game,long id){
        if(id!=epoch)return;
        if(!started || guard==null || guard.isCancelled())return;
        if(game && !cancel && now()-inputBeat<700 && now()-focusBeat<1200)return;
        if(game)cancel=true;
        setFan(false);
    }
    private volatile boolean cancel;
    private volatile Thread worker;
    private volatile String result="-1,-1,尚未开始";
    private static int focus() throws Exception{
        String s=execute("dumpsys window displays | grep -E 'mCurrentFocus=|^ +mRotation=[0-3] ' || true");
        if(!s.contains(" u0 com.tencent.tmgp.pubgmhd/com.epicgames.ue4.GameActivity}"))return 0;
        return s.contains("mRotation=1 ")?1:s.contains("mRotation=3 ")?3:0;
    }
    private static long now(){return SystemClock.elapsedRealtime();}
    public synchronized String begin(int x,int y,int r){
        if(worker!=null)return "请稍后再试";
        if(!"PYP110".equals(Build.MODEL)||r<3||r>14)return "设备或范围不匹配";
        try{
            String s=execute("getevent -lp /dev/input/event4 | grep -E 'name:|POSITION'");
            if(!s.contains("\"touchpanel\"")||!s.contains("max 20351,")||!s.contains("max 44351,"))return "未找到匹配的触屏";
            if(!setFan(false).startsWith("0"))return "无法关闭DIY 适配";
        }catch(Exception e){return "触屏检查失败";}
        cancel=false;
        worker=new Thread(()->play(x,y,r),"T7-game");
        worker.start();
        return "";
    }
    public String finish(){
        cancel=true;
        Thread t=worker;
        if(t!=null)try{t.join(4500);}catch(InterruptedException ignored){}
        return worker==null?result:"-1,-1,正在结束，请检查DIY 适配";
    }
    private void play(int x,int y,int r){
        Timing timer=new Timing();
        int hits=0,stops=0,rot=0;
        String note="未进入游戏对局";
        long pressed=0,held=0,released=0,verify=0;
        String detail="";
        Zone z=null;
        java.io.FileDescriptor fd=null;

        java.util.concurrent.atomic.AtomicBoolean inGame=new java.util.concurrent.atomic.AtomicBoolean(true);
        Thread watcher=null;
        try{
            try{android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_URGENT_DISPLAY);}catch(Throwable ignored){}
            long end=now()+20000;
            while(!cancel && now()<end && (rot=focus())==0)Thread.sleep(220);
            if(cancel||rot==0)return;
            note="未定位";
            focusBeat=now();
            final int lockedRot=rot;
            watcher=new Thread(()->{
                while(!cancel && inGame.get()){
                    try{
                        Thread.sleep(250);
                        if(cancel||!inGame.get())break;
                        if(focus()!=lockedRot){inGame.set(false);break;}
                        focusBeat=now();
                    }catch(InterruptedException e){break;}
                    catch(Exception e){inGame.set(false);break;}
                }
            },"T7-focus");
            watcher.setDaemon(true);
            watcher.start();
            z=new Zone(x<0?-1:rot==1?x:20351-x,y<0?-1:rot==1?y:44351-y,20352*r/100);
            fd=Os.open("/dev/input/event4",OsConstants.O_RDONLY|OsConstants.O_NONBLOCK|OsConstants.O_CLOEXEC,0);
            StructPollfd poll=new StructPollfd();poll.fd=fd;poll.events=(short)OsConstants.POLLIN;
            StructPollfd[] list={poll};
            byte[] buf=new byte[24*64];
            java.nio.ByteBuffer b=java.nio.ByteBuffer.wrap(buf).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            end=now()+30*60*1000;
            while(!cancel && inGame.get() && now()<end){
                inputBeat=now();
                if(verify!=0 && now()>=verify){
                    verify=0;
                    String state=status();
                    if(!"0".equals(state)) {
                        setFan(false);
                        state=status();
                    }
                    detail+="0".equals(state)?" · DIY 已关":" · 请立即取下背板";
                }
                if(Os.poll(list,60)==0)continue;
                int n=Os.read(fd,buf,0,buf.length);
                if(n<=0||n%24!=0)throw new IOException();
                for(int i=0;i<n&&!cancel&&inGame.get();i+=24){
                    int old=z.x;
                    boolean changed=z.feed(b.getShort(i+16),b.getShort(i+18),b.getInt(i+20));
                    if(old<0&&z.x>=0&&focus()!=rot){z.x=z.y=-1;return;}
                    if(changed){
                        long event=b.getLong(i)*1000000+b.getLong(i+8);
                        long received=us();
                        long age=Timing.age(event,System.currentTimeMillis()*1000,received,SystemClock.elapsedRealtimeNanos()/1000);
                        long stamp=event/1000;
                        if(z.down){pressed=stamp;verify=0;detail="";}
                        else{held=stamp-pressed;released=now();}
                        if(z.down && (!inGame.get()||cancel))return;
                        if(!setFan(z.down).startsWith(z.down?"1":"0")){note="开关异常";return;}
                        if(z.down){
                            hits++;
                            timer.record(age,sent-received,written-sent,us()-sent,direct);
                        }
                        else{
                            stops++;
                            detail="\n按住 "+held+" ms · 关闭耗时 "+(now()-released)+" ms";
                            verify=now()+650;
                        }
                    }
                }
            }
            if(z.x>=0)note=now()>=end?"已满 30 分钟":"已结束";
        }catch(Exception e){note="联动中断 "+e.getClass().getSimpleName();}
        finally{
            inGame.set(false);
            if(watcher!=null)watcher.interrupt();
            if(fd!=null)try{Os.close(fd);}catch(Exception ignored){}
            boolean wasOn=started;
            if(!"0".equals(setFan(false)))note="请取下背板并手动关闭 DIY";
            else if(wasOn)stops++;

            if(z!=null&&z.x>=0){x=rot==1?z.x:20351-z.x;y=rot==1?z.y:44351-z.y;}
            result=x+","+y+","+note+"   ·   开 "+hits+" 次 / 关 "+stops+" 次"+detail+"\n"+timer.report();
            worker=null;
        }
    }
    private static final String OFF="cmd settings put system "+DIY+" 0";
    private static final String ON="cmd settings put system "+DIY+" 1";
    private static final String READ="cmd settings get system "+DIY;
    private static final java.util.concurrent.ScheduledThreadPoolExecutor guardPool=
        new java.util.concurrent.ScheduledThreadPoolExecutor(1);
    private static final java.util.concurrent.ScheduledThreadPoolExecutor watchdog=
        new java.util.concurrent.ScheduledThreadPoolExecutor(1);
    static {guardPool.setRemoveOnCancelPolicy(true);watchdog.setRemoveOnCancelPolicy(true);}
    private static String execute(String s) throws IOException,InterruptedException {
        java.lang.Process p=new ProcessBuilder("/system/bin/sh","-c",s).redirectErrorStream(true).start();
        java.util.concurrent.ScheduledFuture<?> timeout=watchdog.schedule(()->{
            p.destroyForcibly();
        },2,TimeUnit.SECONDS);
        try {
            StringBuilder b=new StringBuilder();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(p.getInputStream()))){
                for(String line;(line=in.readLine())!=null;)b.append(line.trim());
            }
            if(p.waitFor()!=0)throw new IOException("settings");
            return b.toString();
        }finally{timeout.cancel(false);p.destroy();}
    }
    public synchronized String status(){
        try{
            if(settingsProvider!=null)try{
                String v=getSetting(DIY);if("0".equals(v)||"1".equals(v))return v;
            }catch(Exception e){android.util.Log.w("T7Latency","get: "+e);settingsProvider=null;}
            String state=execute(READ);
            return state.matches("[01]")?state:"读取失败";
        }catch(Exception e){return "读取失败";}
    }
    public synchronized String setFan(boolean on){
        if(!"PYP110".equals(Build.MODEL))return "仅支持已测机型";
        try{
            boolean fromGame=Thread.currentThread()==worker;
            if(on && worker!=null && (!fromGame || cancel))return "联动已占用或正在退出";
            disarm();
            started=true;
            direct=false;
            sent=us();
            if(settingsProvider!=null)try{direct=put(on);}catch(Exception e){android.util.Log.w("T7Latency","put: "+e);settingsProvider=null;}
            if(!direct){
                if(!execute(on?ON:OFF).isEmpty())throw new IOException();
            }
            written=us();
            String state=status();
            if(!state.startsWith(on?"1":"0"))throw new IOException();
            started=on;
            if(on)arm(fromGame);
            android.util.Log.i("T7DIY","switch="+state+" direct="+direct+" writeUs="+(written-sent));
            return state;
        }catch(Exception e){
            try{execute(OFF);started=!"0".equals(status());}catch(Exception ignored){}
            return "请检查DIY 开关";
        }
    }
    public void destroy(){ finish();
        if(started)setFan(false);
        System.exit(0);
    }
}
