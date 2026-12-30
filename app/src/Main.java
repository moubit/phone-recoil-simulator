package cn.t7.pulse;
import android.app.Activity;
import android.os.*;
import android.view.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.content.*;
import android.widget.*;
import java.util.concurrent.*;
import rikka.shizuku.Shizuku;

public class Main extends Activity {
    final int bg=0xff0b1d28,panel=0xff162f3e,mint=0xff6cebc0,white=0xfff0f6ff,muted=0xffaec1cc;
    final Handler ui=new Handler(Looper.getMainLooper());
    final ExecutorService queue=Executors.newSingleThreadExecutor();
    Pad pad;
    View fan;
    TextView state,detail,link,fanTab,padTab,holdButton;
    boolean active,binding,owned,reading,inPad;
    int version;
    volatile IFan remote;
    Shizuku.UserServiceArgs args;
    int dp(int i){return Math.round(getResources().getDisplayMetrics().density*i);}
    GradientDrawable box(int color){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(14));return d;
    }
    LinearLayout row(boolean vertical){
        LinearLayout l=new LinearLayout(this);l.setOrientation(vertical?1:0);l.setGravity(Gravity.CENTER_VERTICAL);return l;
    }
    TextView label(String s,int sz,int color){
        TextView v=new TextView(this);v.setText(s);v.setTextSize(sz);v.setTextColor(color);
        v.setGravity(Gravity.CENTER_VERTICAL);return v;
    }
    TextView button(String s,int color,int fg,View.OnClickListener action){
        TextView v=label(s,16,fg);v.setGravity(Gravity.CENTER);v.setTypeface(Typeface.DEFAULT_BOLD);
        v.setBackground(box(color));v.setOnClickListener(action);return v;
    }
    void add(LinearLayout parent,View v,int w,int h,float weight,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w>0?dp(w):w,h>0?dp(h):h,weight);
        if(parent.getOrientation()==1)p.topMargin=dp(gap);else p.leftMargin=dp(gap);
        parent.addView(v,p);
    }
    protected void onCreate(Bundle b){
        super.onCreate(b);
        args=new Shizuku.UserServiceArgs(new ComponentName(this,FanService.class)).daemon(false).processNameSuffix("fan").version(13);
        LinearLayout base=row(true);base.setBackgroundColor(bg);base.setPadding(dp(26),dp(10),dp(26),dp(10));
        LinearLayout header=row(false);
        add(header,label("T7   /   触觉助手   0.7",16,mint),0,-1,1,0);
        fanTab=button("DIY 控制",panel,white,v->tab(false));
        padTab=button("触控测试",panel,white,v->tab(true));
        add(header,fanTab,112,-1,0,0);add(header,padTab,112,-1,0,6);
        add(base,header,-1,44,0,0);
        FrameLayout stack=new FrameLayout(this);
        add(base,stack,-1,0,1,8);
        LinearLayout content=row(false);fan=content;stack.addView(fan);
        LinearLayout left=row(true);left.setPadding(dp(18),dp(12),dp(18),dp(12));left.setBackground(box(panel));
        add(content,left,0,-1,1,0);
        add(left,label("DIY 背壳    /    系统反馈",14,muted),-1,-2,0,0);
        state=label("正在连接",28,white);state.setTypeface(Typeface.DEFAULT_BOLD);
        add(left,state,-1,-2,0,8);
        detail=label("正在检查 Shizuku",14,muted);add(left,detail,-1,-2,0,6);
        link=button("连接 Shizuku",0xff254657,mint,v->connect(true));
        add(left,link,-1,46,0,14);
        LinearLayout right=row(true);add(content,right,0,-1,1,16);
        LinearLayout buttons=row(false);add(right,buttons,-1,0,1,0);
        add(buttons,button("点测 1 秒",mint,bg,v->send(true)),0,-1,1,0);
        add(buttons,button("立即关闭",0xff314858,white,v->send(false)),0,-1,1,10);
        holdButton=button("按住测试",0xff21483f,mint,null);
        holdButton.setOnTouchListener((v,e)->{
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN){if(send(true)){holding=true;v.setBackground(box(mint));holdButton.setTextColor(bg);holdButton.setText("松手关闭");}}
            else if(a==MotionEvent.ACTION_UP || a==MotionEvent.ACTION_CANCEL || a==MotionEvent.ACTION_POINTER_UP ||
                    (a==MotionEvent.ACTION_MOVE && (e.getX()<0||e.getY()<0||e.getX()>=v.getWidth()||e.getY()>=v.getHeight()))){
                if(holding){resetButton();send(false);}
            }
            return true;
        });
        add(right,holdButton,-1,0,1,10);
        add(right,label("本页单次最长 1 秒。松手或滑出即关。",13,muted),-1,-2,0,10);
        pad=new Pad(this);stack.addView(pad);
        initGame(header,stack);setContentView(base);openGame();
        Shizuku.addBinderReceivedListenerSticky(received);
        Shizuku.addBinderDeadListener(dead);
        Shizuku.addRequestPermissionResultListener(permission);
    }
    boolean holding;
    View game;
    TextView gameTab,position,summary,reuse;
    SharedPreferences prefs;
    boolean playing,busy;
    void initGame(LinearLayout header,FrameLayout stack){
        prefs=getSharedPreferences("game",0);
        gameTab=button("游戏联动",bg,muted,v->openGame());
        add(header,gameTab,112,-1,0,6);
        LinearLayout g=row(false);game=g;stack.addView(g);
        LinearLayout a=row(true),b=row(true);
        a.setPadding(dp(16),dp(10),dp(16),dp(10));a.setBackground(box(panel));
        add(g,a,0,-1,1.2f,0);add(g,b,0,-1,1,14);
        add(a,label("和平精英    /    开火键",19,mint),-1,-2,0,0);
        add(a,label("先进入训练场，再切回助手。点右侧定位，回到游戏等 2 秒，单指点一下开火键中心并松手。",14,white),-1,-2,0,8);
        add(a,label("按下开启 DIY，松手或滑出关闭。切出游戏或满 30 分钟结束。",13,muted),-1,-2,0,6);
        position=label("",14,mint);add(a,position,-1,-2,0,10);
        SeekBar slider=new SeekBar(this);slider.setMax(11);slider.setProgress(prefs.getInt("radius",7)-3);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar s){}
            public void onStopTrackingTouch(SeekBar s){}
            public void onProgressChanged(SeekBar s,int p,boolean user){
                prefs.edit().putInt("radius",p+3).apply();refreshPosition();
            }
        });
        add(a,slider,-1,36,0,2);
        summary=label("",13,white);report(prefs.getString("last_diy",prefs.getInt("x",-1)>=0?"已保留开火位置，可直接沿用":"首次使用请选择定位"));add(b,summary,-1,-2,0,0);
        add(b,button("定位并进入游戏",mint,bg,v->launch(true)), -1,0,1,10);
        reuse=button("沿用位置进入游戏",panel,mint,v->launch(false));add(b,reuse,-1,0,1,10);
        add(b,label("仅在游戏前台联动。若未释放，请立即取下背板。",12,muted),-1,-2,0,8);
        refreshPosition();
    }
    void report(String s){
        int i=s.indexOf('|');
        summary.setText(i<0?s:s.substring(0,i));
        summary.setOnClickListener(i<0?null:v->new android.app.AlertDialog.Builder(this)
            .setTitle("开火延迟 · 从触屏上报开始").setMessage(s.substring(i+1))
            .setPositiveButton("关闭",null).show());
    }
    void refreshPosition(){
        int x=prefs.getInt("x",-1),y=prefs.getInt("y",-1);
        reuse.setEnabled(x>=0);reuse.setAlpha(x>=0?1f:0.42f);
        position.setText((x<0?"尚未定位":"左起 "+Math.round(y/443.51f)+"%   顶部 "+Math.round((20351-x)/203.51f)+"%")+"    半径 "+prefs.getInt("radius",7)+"% 屏高");
    }
    void openGame(){
        tab(false);stopOwned();fan.setVisibility(View.INVISIBLE);game.setVisibility(View.VISIBLE);
        fanTab.setBackground(box(bg));fanTab.setTextColor(muted);gameTab.setBackground(box(panel));gameTab.setTextColor(mint);
    }
    void launch(boolean locate){
        if(busy||playing)return;
        IFan f=remote;
        if(f==null){tab(false);connect(true);return;}
        Intent intent=getPackageManager().getLaunchIntentForPackage("com.tencent.tmgp.pubgmhd");
        if(intent==null){summary.setText("找不到和平精英");return;}
        Intent go=Intent.makeMainActivity(intent.getComponent()).addFlags(0x10200000);
        busy=true;summary.setText("正在检查触屏与 DIY…");
        queue.execute(()->{
            try{
                String err=f.begin(locate?-1:prefs.getInt("x",-1),locate?-1:prefs.getInt("y",-1),prefs.getInt("radius",7));
                ui.post(()->{
                    busy=false;
                    if(!err.isEmpty()){summary.setText(err);return;}
                    playing=true;
                    if(!active||game.getVisibility()!=View.VISIBLE){endGame();return;}
                    try{startActivity(go);}catch(Exception e){endGame();}
                });
            }catch(Exception e){ui.post(()->{busy=false;summary.setText("请重新连接 Shizuku");});}
        });
    }
    void endGame(){
        if(!playing||isDestroyed())return;
        playing=false;busy=true;summary.setText("正在关闭 DIY 适配…");
        queue.execute(()->{
            try{
                String[] parts=remote.finish().split(",",3);
                int x=Integer.parseInt(parts[0]),y=Integer.parseInt(parts[1]);
                SharedPreferences.Editor edit=prefs.edit().putString("last_diy",parts[2]);
                if(x>=0)edit.putInt("x",x).putInt("y",y);
                edit.apply();
                ui.post(()->{refreshPosition();report(parts[2]);});
            }catch(Exception e){ui.post(()->summary.setText("连接中断，请检查 DIY 设置"));}
            finally{ui.post(()->busy=false);}
        });
    }
    void resetButton(){holding=false;holdButton.setText("按住测试");holdButton.setTextColor(mint);holdButton.setBackground(box(0xff21483f));}
    void tab(boolean touch){
        game.setVisibility(View.INVISIBLE);gameTab.setBackground(box(bg));gameTab.setTextColor(muted);
        inPad=touch;
        if(touch)stopOwned();else pad.set(false);
        fan.setVisibility(touch?View.INVISIBLE:View.VISIBLE);pad.setVisibility(touch?View.VISIBLE:View.INVISIBLE);
        fanTab.setBackground(box(touch?bg:panel));padTab.setBackground(box(touch?panel:bg));
        fanTab.setTextColor(touch?muted:mint);padTab.setTextColor(touch?mint:muted);
        if(!touch && active)connect(false);
    }
    void show(String title,String info,String action){
        state.setText(title);detail.setText(info);link.setText(action);
    }
    final Shizuku.OnBinderReceivedListener received=()->connect(false);
    final Shizuku.OnBinderDeadListener dead=this::lost;
    final Shizuku.OnRequestPermissionResultListener permission=(code,result)->{
        if(code!=3||isDestroyed())return; if(result==0)connect(false);else show("未授权","请在 Shizuku 的应用管理中允许触觉助手。","重新检查");
    };
    void lost(){
        remote=null;binding=false;version++;resetButton();
        show("连接已断开","请检查系统 DIY 开关，再启动 Shizuku。","重新连接");
    }
    final ServiceConnection connection=new ServiceConnection(){
        public void onServiceConnected(ComponentName n,IBinder b){
            ui.post(()->{if(isDestroyed())return;remote=IFan.Stub.asInterface(b);binding=false;poll();});
        }
        public void onServiceDisconnected(ComponentName n){ui.post(()->lost());}
    };
    void connect(boolean ask){
        if(isDestroyed())return;
        try{
            if(!Shizuku.pingBinder()){
                show("等待 Shizuku","请先启动 Shizuku。手机重启后需再次启动。","打开 Shizuku");
                if(ask){
                    Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");
                    if(i!=null)startActivity(i);else detail.setText("请先安装 Shizuku。");
                }return;
            }
            if(Shizuku.checkSelfPermission()!=0){
                show("需要授权","允许触觉助手通过 Shizuku 操作 DIY 开关。","授权触觉助手");
                if(ask)Shizuku.requestPermission(3);
                return;
            }
            if(remote!=null){poll();return;}
            if(binding)return;
            binding=true;show("正在连接","正在连接手机上的控制服务。","连接中");
            Shizuku.bindUserService(args,connection);
            ui.postDelayed(()->{if(binding&&remote==null){binding=false;show("连接超时","请检查 Shizuku 的调试权限。","重新连接");}},6500);
        }catch(Exception e){binding=false;show("连接失败",e.getClass().getSimpleName(),"重试");}
    }
    void display(String s){
        if(!s.matches("[01]")){show(s,"请检查 Shizuku 和 DIY 背壳适配。","刷新状态");return;}
        boolean enabled="1".equals(s);
        String hint=enabled?"DIY 已开启":"DIY 已关闭";
        String info="Shizuku 已连接 · 仅显示系统开关状态";
        show(hint,info,"刷新状态");
    }
    void poll(){
        IFan f=remote;if(f==null||reading||!active||inPad)return;
        int id=version;reading=true;
        queue.execute(()->{
            try{String s=f.status();ui.post(()->{if(id==version)display(s);});}
            catch(Exception e){ui.post(()->lost());}
            finally{ui.post(()->reading=false);}
        });
    }
    final Runnable tick=new Runnable(){public void run(){if(active){poll();ui.postDelayed(this,1300);}}};
    boolean send(boolean on){
        IFan f=remote;
        if(f==null){if(active)connect(true);return false;}
        int id=++version;owned=on;
        state.setText(on?"正在开启":"正在关闭");
        queue.execute(()->{
            try{String s=f.setFan(on);ui.post(()->{if(id==version)display(s);});}
            catch(Exception e){ui.post(()->lost());}
        });
        return true;
    }
    void stopOwned(){resetButton();if(owned&&remote!=null)send(false);}
    protected void onResume(){super.onResume();active=true;endGame();connect(false);ui.post(tick);}
    public void onWindowFocusChanged(boolean yes){
        super.onWindowFocusChanged(yes);
        if(yes)getWindow().getDecorView().setSystemUiVisibility(5894);
        else if(pad!=null){pad.set(false);stopOwned();}
    }
    protected void onPause(){active=false;ui.removeCallbacks(tick);stopOwned();pad.set(false);super.onPause();}
    protected void onDestroy(){
        Shizuku.removeBinderReceivedListener(received);Shizuku.removeBinderDeadListener(dead);
        Shizuku.removeRequestPermissionResultListener(permission);
        queue.execute(()->{try{if(remote!=null||binding)Shizuku.unbindUserService(args,connection,true);}catch(Exception ignored){}});
        queue.shutdown();super.onDestroy();
    }
    final class Pad extends View {
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        float x,y,r,u;boolean on,move;int hits;long since,duration;
        Pad(Context c){super(c);}
        protected void onSizeChanged(int w,int h,int a,int b){
            u=h/360f;r=49*u;x=w*.76f;y=h*.55f;set(false);
        }
        void set(boolean b){
            if(on==b)return;
            on=b;
            if(b){
                hits++;since=SystemClock.elapsedRealtime();
                Vibrator v=getSystemService(Vibrator.class);
                if(v!=null&&v.hasVibrator())v.vibrate(VibrationEffect.createOneShot(28,-1));
            }else duration=SystemClock.elapsedRealtime()-since;
            invalidate();
        }
        void text(Canvas c,String s,float a,float b,float size,int color){
            p.setColor(color);p.setTextSize(size*u);c.drawText(s,a,b,p);
        }
        protected void onDraw(Canvas c){
            int mint=0xff6cebc0,white=0xfff0f6ff,muted=0xffaec1cc;
            c.drawColor(0xff0b1d28);
            p.setTextAlign(Paint.Align.LEFT);
            text(c,"T7    /    触控测试    0.7",34*u,42*u,15,mint);
            text(c,on?"模拟通电":"模拟断电",34*u,117*u,34,on?mint:white);
            text(c,"触发   "+hits+" 次",34*u,163*u,20,white);
            text(c,(on?"本次   ":"上次   ")+(on?SystemClock.elapsedRealtime()-since:duration)+" ms",34*u,194*u,16,muted);
            p.setColor(0xff234353);c.drawRoundRect(32*u,228*u,176*u,276*u,12*u,12*u,p);
            text(c,move?"点右侧选位置":"移动触发区",49*u,258*u,16,white);
            text(c,"仅本页有效   /   松手或滑出即断   /   不控制 DIY",34*u,330*u,13,muted);
            p.setColor(on?mint:0xff21483f);c.drawCircle(x,y,r,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2*u);p.setColor(mint);c.drawCircle(x,y,r,p);p.setStyle(Paint.Style.FILL);
            p.setTextAlign(Paint.Align.CENTER);text(c,on?"松开":"按住",x,y+6*u,18,on?0xff0b1d28:mint);
            if(on)postInvalidateDelayed(30);
        }
        public boolean onTouchEvent(MotionEvent e){
            int a=e.getActionMasked();
            if(a==MotionEvent.ACTION_DOWN && e.getX()>=32*u && e.getX()<=176*u && e.getY()>=228*u && e.getY()<=276*u){
                move=!move;invalidate();return true;
            }
            if(move){
                if(a==MotionEvent.ACTION_DOWN && e.getX()>getWidth()*.5f){
                    x=Math.min(getWidth()-r,e.getX());y=Math.max(r,Math.min(getHeight()-r,e.getY()));move=false;invalidate();
                }
                return true;
            }
            boolean inside=false;
            if(a!=MotionEvent.ACTION_CANCEL && a!=MotionEvent.ACTION_UP)
                for(int i=0;i<e.getPointerCount();i++){
                    if(a==MotionEvent.ACTION_POINTER_UP && i==e.getActionIndex())continue;
                    if(Math.hypot(e.getX(i)-x,e.getY(i)-y)<=r)inside=true;
                }
            set(inside);return true;
        }
    }
}
