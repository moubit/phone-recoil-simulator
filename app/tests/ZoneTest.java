package cn.t7.pulse;
class ZoneTest {
    static Zone z=new Zone(-1,-1,1400);
    static void frame(int slot,int id,int x,boolean on){
        z.feed(3,47,slot);
        if(id!=-2)z.feed(3,57,id);
        z.feed(3,53,x);z.feed(3,54,4567);z.feed(0,0,0);
        if(z.down!=on)throw new AssertionError();
    }
    public static void main(String[] args){
        frame(0,1,6000,false);frame(0,-1,6000,false);
        frame(0,2,100,false);frame(1,3,6000,true);
        frame(1,-1,6000,false);frame(0,-2,6000,false);
        frame(1,4,6200,true);frame(1,-2,8000,false);
        frame(1,-2,6200,false);frame(1,-1,6200,false);
        frame(2,6,6000,true);z.feed(1,330,0);z.feed(0,0,0);if(z.down)throw new AssertionError();
        if(z.feed(3,47,12)||z.feed(3,47,-1))throw new AssertionError();
        System.out.println("OK");
    }
}
