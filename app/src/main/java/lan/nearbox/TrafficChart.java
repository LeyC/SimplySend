package lan.nearbox;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class TrafficChart extends View {
    final ShareServer s;
    final float scale;
    final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    final int[] colors;
    TrafficChart(Context c,ShareServer srv,boolean dark){
        super(c);s=srv;scale=getResources().getDisplayMetrics().density;
        colors=new int[]{dark?0xff83adff:0xff285be8,dark?0xff32dfc1:0xff069c87};
        setContentDescription(Lang.text(c, R.string.msg_send_and_receive_speeds_over_the));
    }
    @Override protected void onDraw(Canvas canvas){
        float w=getWidth(),h=getHeight()-4*scale;
        long max=1024;for(long[] a:s.chart)for(long v:a)max=Math.max(v,max);
        brush.setStrokeWidth(scale);brush.setColor(0x226880ac);
        for(int j=0;j<4;j++)canvas.drawLine(0,h*j/3,w,h*j/3,brush);
        for(int k=0;k<2;k++){
            Path line=new Path();
            for(int i=0;i<60;i++){
                float y=h-h*.93f*s.chart[k][i]/max;
                if(i==0)line.moveTo(0,y);else line.lineTo(w*i/59,y);
            }
            brush.setStyle(Paint.Style.STROKE);brush.setStrokeJoin(Paint.Join.ROUND);
            brush.setStrokeWidth(2.1f*scale);brush.setColor(colors[k]);canvas.drawPath(line,brush);
            line.lineTo(w,h);line.lineTo(0,h);line.close();
            brush.setStyle(Paint.Style.FILL);brush.setShader(new LinearGradient(0,0,0,h,(colors[k]&0xffffff)|0x38000000,colors[k]&0xffffff,Shader.TileMode.CLAMP));
            canvas.drawPath(line,brush);brush.setShader(null);
        }
    }
}
