package cn.t7.pulse;
import android.system.Os;
import java.lang.reflect.*;
public class Race {
 static FanService f=new FanService();
 static void check(boolean b,String why){if(!b)throw new AssertionError(why+" "+Os.writes);}
 static void game(){check(f.begin(5000,36000,7).isEmpty(),"begin");}
 static void reset(){Os.phase=Os.wanted=0;Os.writes="";}
 static void edge(String want)throws Exception{
   Os.wanted++;
   for(int i=0;i<100&&!Os.writes.equals(want);i++)Thread.sleep(5);
   check(Os.writes.equals(want),"touch "+want);
 }
 static long epoch()throws Exception{
   Field e=FanService.class.getDeclaredField("epoch");e.setAccessible(true);return e.getLong(f);
 }
 static void stale(long id)throws Exception{
   Method m=FanService.class.getDeclaredMethod("expire",boolean.class,long.class);
   m.setAccessible(true);m.invoke(f,false,id);
 }
 public static class Provider {
   public android.os.Bundle call(Object attr,String provider,String method,String key,android.os.Bundle args){
     if(!"cooling_fan_custom_shell_switch".equals(key))throw new AssertionError(key);
     if("PUT_system".equals(method)){
       Os.state=args.getString("value"); Os.writes+=Os.state;
       System.out.println("direct "+Os.state+" at "+(android.os.SystemClock.elapsedRealtime()-Os.start)+" ms");
     }
     android.os.Bundle b=new android.os.Bundle();b.putString("value",Os.state);return b;
   }
 }
 static void direct()throws Exception{
   Field provider=FanService.class.getDeclaredField("settingsProvider");
   Field call=FanService.class.getDeclaredField("settingsCall");
   provider.setAccessible(true);call.setAccessible(true);
   provider.set(f,new Provider());
   call.set(f,Provider.class.getMethod("call",Object.class,String.class,String.class,String.class,android.os.Bundle.class));
 }
 static void tests()throws Exception{
   reset();f.setFan(true);Thread.sleep(1250);check(Os.writes.equals("10"),"manual pulse");
   System.out.println("PASS manual timer fires once");
   reset();game();edge("01");Thread.sleep(2350);check(Os.writes.equals("01"),"long press");
   edge("010");Thread.sleep(2200);check(Os.writes.equals("010"),"idle");f.finish();
   System.out.println("PASS game held 2350 ms, idle 2200 ms");
   reset();f.setFan(true);long old=epoch();Thread.sleep(180);f.setFan(false);game();edge("1001");
   check(!f.setFan(true).equals("1"),"external ON blocked");
   for(int i=0;i<10000;i++)stale(old);
   Thread.sleep(1450);check(Os.writes.equals("1001"),"stale expiry");edge("10010");f.finish();
   System.out.println("PASS page change, external ON rejected, 10000 injected stale callbacks");
   reset();f.setFan(true);
   synchronized(f){
     Thread.sleep(1120);
     boolean waiting=Thread.getAllStackTraces().entrySet().stream().anyMatch(e->
       e.getKey().getState()==Thread.State.BLOCKED && java.util.Arrays.stream(e.getValue()).anyMatch(s->s.getMethodName().equals("expire")));
     check(waiting,"timer must be waiting for lock");game();
   }
   edge("101");Thread.sleep(1300);check(Os.writes.equals("101"),"blocked timer");edge("1010");f.finish();
   System.out.println("PASS actual expired callback waiting for service lock during begin");
   reset();f.setFan(true);Thread.sleep(1150);game();edge("1001");Thread.sleep(1170);
   check(Os.writes.equals("1001"),"expiry before begin");edge("10010");f.finish();
   System.out.println("PASS expiry before game");
   reset();game();edge("01");edge("010");Thread.sleep(350);edge("0101");Thread.sleep(1200);
   check(Os.writes.equals("0101"),"650ms retry");edge("01010");f.finish();
   System.out.println("PASS re-press during 650ms verify window");
   reset();game();edge("01");check(f.setFan(false).equals("0"),"external off");Thread.sleep(1200);
   check(Os.writes.equals("010"),"no restart");f.finish();
   System.out.println("CONTROL external explicit OFF can stop a hold, cannot re-arm it");
 }
 public static void main(String[] args){
  try{if(args.length>0)direct();tests();System.exit(0);}catch(Throwable e){e.printStackTrace();System.exit(1);}
 }
}
