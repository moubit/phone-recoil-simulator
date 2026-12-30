package cn.t7.pulse;
import java.util.*;
final class Timing {
    int n;
    long sum,min=Long.MAX_VALUE,max;
    String last="",history="";
    // evdev defaults to realtime. Reject impossible or discontinuous samples.
    static long age(long eventUs,long wallUs,long upUs,long bootUs){
        for(long clock:new long[]{wallUs,upUs,bootUs}){
            long delta=clock-eventUs;
            if(delta>=-1000 && delta<5000000)return Math.max(0,delta);
        }
        return -1;
    }
    static String ms(long us){return String.format(Locale.US,"%.1f",us/1000.0);}
    void record(long age,long check,long write,long read,boolean direct){
        if(age<0){last="触屏时钟异常，本次不计";return;}
        long send=age+check;
        n++;sum+=send;min=Math.min(min,send);max=Math.max(max,send);
        last="按下到发令 "+ms(send)+" ms · 写完 "+ms(send+write)+" ms";
        String line="#"+n+(direct?" 直写":" 命令")+"  "+ms(age)+"  +  "+ms(check)+"  =  "+ms(send)+"  /  "+ms(send+write)+"  /  "+ms(send+read);
        android.util.Log.i("T7Latency",line);
        history=line+"\n"+history;
        if(history.length()>4000)history=history.substring(0,history.lastIndexOf('\n',4000)+1);
    }
    String report(){
        if(n==0)return last;
        return last+"\n发令均值 "+ms(sum/n)+" ms · "+n+" 次｜点此看明细"+
          "|发令范围 "+ms(min)+" 至 "+ms(max)+" ms\n单位为毫秒，最近一次在最上面\n上报到处理 + 发令准备 = 发令 / 写入 DIY / 读回确认\n"+history;
    }
}
