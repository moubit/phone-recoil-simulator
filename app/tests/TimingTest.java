package cn.t7.pulse;
class TimingTest {
    public static void main(String[] a){
        if(Timing.age(1000,500000000,1111,2222)!=111)throw new AssertionError();
        if(Timing.age(1111,1000,555,555)!=0)throw new AssertionError();
        if(Timing.age(10000,1000,555,555)!=-1)throw new AssertionError();
        Timing t=new Timing();
        for(int i=1;i<=200;i++)t.record(500,i*1000,1500,3300,true);
        if(t.sum!=20200000 || t.min!=1500 || t.max!=200500 || !t.report().contains("101.0 ms") || t.history.length()>4000)throw new AssertionError();
        System.out.println("Timing OK");
    }
}
