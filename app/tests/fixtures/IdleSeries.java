package cn.t7.pulse;
import android.system.Os;
public class IdleSeries extends Race {
 public static void main(String[] args) {
  try {
   direct();reset();game();
   String want="0";
   int[] intervals={113,112,146,129,108,127,113,115,87,117,112,105,99,79,116,121,111,113};
   for(int ms:intervals){
    edge(want+="1");Thread.sleep(ms);edge(want+="0");Thread.sleep(90);
   }
   Thread.sleep(12000);
   check(Os.writes.equals(want),"unexpected idle output");
   System.out.println("PASS 18 synthetic taps, 12s idle, no additional writes");
   edge(want+="1");edge(want+="0");
   Thread.sleep(150);Os.state="1";
   Thread.sleep(2100);
   check(Os.writes.equals(want+="0") && Os.state.equals("0"),"early drift");
   System.out.println("PASS injected external ON at +150ms, one corrective OFF");
   Os.state="1";Thread.sleep(2600);
   check(Os.writes.equals(want)&&Os.state.equals("1"),"late drift");
   System.out.println("OBSERVED injected external ON after check remains ON until exit");
   f.finish();check(Os.state.equals("0"),"exit");
  } catch(Throwable e){e.printStackTrace();System.exit(1);}
  System.exit(0);
 }
}
