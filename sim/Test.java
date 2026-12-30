package g; import android.graphics.*; import android.view.*; import java.util.*;
public class Test{
 public static void main(String[] a){Random r=new Random(1);Main.Game g=new Main.Game(new android.content.Context());Canvas c=new Canvas();RectF full=new RectF(0,0,1280,720);
  g.whip=true;Set<String> bad=new TreeSet<String>();int won=0;
  for(int st=0;st<50;st++){try{g.intro=st>0;g.build(st);
    for(int i=0;i<20000;i++){
     if(g.state==8||g.state==9)g.state=3; if(g.state==12){g.dieT+=.1f;g.drawWorld(c,full);if(g.dieT>1.8f)g.state=5;continue;}
     if(g.state==5){g.drawWorld(c,full);g.retry();} if(g.state==6){won++;break;}
     if(i%11==0){g.L=r.nextInt(8)==0;g.R=r.nextInt(3)>0;g.J=r.nextBoolean();g.A=r.nextBoolean();g.D=r.nextInt(5)==0;g.P=r.nextInt(5)==0;g.B=r.nextInt(5)==0;g.K=r.nextBoolean();g.Wp=r.nextBoolean();}
     if(i<15000&&i%3000!=0){g.hp=9;g.lives=5;} if(i%25==0&&!g.arena&&!g.prologue){g.x+=90;g.y=Math.min(g.y,300);}
     if(g.arena&&g.boss!=null&&i%40==0){g.x=g.boss.x-90*g.face;g.boss.hp-=.2f;g.ammo=3;}
     if(g.prologue)g.x+=3; if(g.cleared){g.x=g.end+1000;}
     g.step(1/60f); if(i%5==0&&g.state!=6)g.drawWorld(c,full);}
    g.drawWorld(c,full);}catch(Throwable e){bad.add("stage "+st+": "+e+" @ "+e.getStackTrace()[0]);}}
  for(int s:new int[]{0,1,2,7,10,11}){try{g.state=s;g.onDraw(c);for(int i=0;i<300;i++){MotionEvent e=new MotionEvent();e.a=new int[]{0,1,2}[r.nextInt(3)];e.x=r.nextInt(1280);e.y=r.nextInt(720);g.onTouchEvent(e);g.onDraw(c);}}catch(Throwable e){bad.add("menu "+s+": "+e+" @ "+e.getStackTrace()[0]);}}
  System.out.println("won="+won+" problems="+bad.size());for(String s:bad)System.out.println(s);}}
