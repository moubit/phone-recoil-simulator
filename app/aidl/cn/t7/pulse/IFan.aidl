package cn.t7.pulse;
interface IFan {
    String status() = 1;
    String setFan(boolean on) = 2;
    String begin(int x,int y,int radius) = 3;
    String finish() = 4;
    void destroy() = 16777114;
}
