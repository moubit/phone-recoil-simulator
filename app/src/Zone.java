package cn.t7.pulse;

final class Zone {
    static class Point { int x=-1,y=-1; boolean live,fresh,hit; }
    final Point[] fingers=new Point[10];
    final int radius;
    int x,y,slot;
    boolean down,armed;
    Zone(int x,int y,int radius){
        this.x=x;this.y=y;this.radius=radius;armed=x>=0;
        for(int i=0;i<10;i++)fingers[i]=new Point();
    }
    boolean feed(int type,int code,int value){
        // BTN_TOUCH up releases every slot, even if a driver omits the last tracking ID.
        if(type==1 && code==330 && value==0)
            for(Point p:fingers)p.live=p.fresh=p.hit=false;
        if(type==3){
            if(code==47)slot=value;
            if(slot<0 || slot>=fingers.length)return false;
            Point p=fingers[slot];
            if(code==57){p.live=p.fresh=value>=0;p.hit=false;}
            if(code==53)p.x=value;
            if(code==54)p.y=value;
        }
        if(type!=0)return false;
        if(code==3)throw new IllegalStateException("touch lost");
        if(code!=0)return false;
        int count=0;Point last=null;
        for(Point p:fingers)if(p.live){count++;last=p;}
        if(!armed){
            if(count==1 && x<0 && last.x>=0 && last.y>=0){x=last.x;y=last.y;}
            if(count==0 && x>=0)armed=true;
            return false;
        }
        boolean next=false;
        for(Point p:fingers)if(p.live && p.x>=0 && p.y>=0){
            p.hit=(p.fresh||p.hit)&&Math.hypot(p.x-x,p.y-y)<=radius;
            p.fresh=false;
            next|=p.hit;
        }
        if(next==down)return false;
        down=next;return true;
    }
}
