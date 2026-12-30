"""Test manual and game timer isolation against the V0.7 game loop on macOS/Linux."""
import sys,tempfile,subprocess as sp
from pathlib import Path
base=Path(__file__).resolve().parents[1]
import os,shutil
jdk=Path(os.environ['JAVA_HOME'])/'bin' if 'JAVA_HOME' in os.environ else Path(shutil.which('javac')).parent
sdk=Path(os.environ.get('ANDROID_JAR',Path(os.environ.get('ANDROID_HOME',''))/'platforms/android-35/android.jar'))
if not sdk.is_file():sys.exit("Set ANDROID_HOME or ANDROID_JAR")
with tempfile.TemporaryDirectory() as d:
 p=Path(d)
 def src(name,text): (p/(name+'.java')).write_text(text)
 s=(base/'src/FanService.java').read_text()
 s=s[:s.index('    private static String execute(')] + '''
    private static String execute(String cmd) throws IOException{
        if(cmd.startsWith("dumpsys"))return " u0 com.tencent.tmgp.pubgmhd/com.epicgames.ue4.GameActivity} mRotation=1 ";
        if(cmd.startsWith("getevent"))return "\\"touchpanel\\" max 20351, max 44351,";
        if(cmd.equals(READ))return Os.state;
        if(cmd.equals(ON)||cmd.equals(OFF)){
            Os.state=cmd.equals(ON)?"1":"0";
            Os.writes+=Os.state;
            System.out.println("write "+Os.state+" at "+(now()-Os.start)+" ms");
            return "";
        }
        throw new IOException(cmd);
    }
''' +s[s.index('    public synchronized String status()'):]
 src('FanService',s)
 src('IFan','package cn.t7.pulse; interface IFan { class Stub{} }')
 for name,body in [('Binder',''),('Build','public static String MODEL="PYP110";'),('SystemClock','public static long elapsedRealtime(){return System.nanoTime()/1000000;} public static long elapsedRealtimeNanos(){return System.nanoTime();}')]:
  src(name,'package android.os; public class '+name+'{'+body+'}')
 src('Log','package android.util; public class Log{ public static int w(String a,String b){return 0;} public static int i(String tag,String msg){return 0;} }')
 src('StructPollfd','package android.system; public class StructPollfd {public java.io.FileDescriptor fd; public short events;}')
 src('OsConstants','package android.system; public class OsConstants {public static final int O_RDONLY=0,O_NONBLOCK=0,O_CLOEXEC=0,POLLIN=1;}')
 src('Os','''package android.system;
 import java.io.*;import java.nio.*;
 public class Os{
 public static long start=android.os.SystemClock.elapsedRealtime();
 public static volatile String writes="",state="0";
 public static volatile int phase,wanted;
 public static FileDescriptor open(String path,int flags,int mode){return new FileDescriptor();}
 public static void close(FileDescriptor fd){}
 public static int poll(StructPollfd[] list,int timeout)throws Exception{
   Thread.sleep(12);return phase<wanted?1:0;}
 public static int read(FileDescriptor fd,byte[] buf,int off,int size){
   ByteBuffer b=ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
   long ts=System.nanoTime()/1000;
   int[][] events=(phase++%2)==0?new int[][]{{3,47,0},{3,57,4},{3,53,5000},{3,54,36000},{0,0,0}}:new int[][]{{3,57,-1},{1,330,0},{0,0,0}};
   for(int[] e:events)b.putLong(ts/1000000).putLong(ts%1000000).putShort((short)e[0]).putShort((short)e[1]).putInt(e[2]);
   return b.position();
 }
 }''')
 src("Bundle",'package android.os; public class Bundle{String value; public void putString(String k,String v){value=v;} public String getString(String k){return value;}}')
 src('Race',(base/'tests/fixtures/Race.java').read_text())
 target='Race'
 if '--idle-series' in sys.argv:
  target='IdleSeries'
  src(target,(base/'tests/fixtures/IdleSeries.java').read_text())
 sp.run([jdk/'javac','-cp',sdk,'-d',p,*p.glob('*.java'),base/'src/Zone.java',base/'src/Timing.java'],check=True)
 sp.run([jdk/'java','-cp',str(p)+':'+str(sdk),'cn.t7.pulse.'+target,*sys.argv[1:]],timeout=40,check=True)
