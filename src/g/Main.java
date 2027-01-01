package g;
import android.app.Activity; import android.os.*; import android.view.*; import android.content.*;
import android.graphics.*; import java.util.*;
public class Main extends Activity {
 Game g;
 public void onCreate(Bundle b){super.onCreate(b);getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);g=new Game(this);setContentView(g);}
 public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)g.setSystemUiVisibility(5894);else g.pause();}
 protected void onPause(){super.onPause();g.pause();}
 public void onBackPressed(){if(g.state==7)g.state=g.back;else if(g.state==3)g.state=4;else if(g.state==0)finish();else g.state=0;}

 static class Foe{float x,y,w,h,vx,t,cd=1.5f,flash,left,right;int kind,max,mode,move,chain;float hp,air;boolean seen;boolean boss;}
 static class Shot{float x,y,vx,vy;boolean mine,arrow;Shot(float a,float b,float c,float d){x=a;y=b;vx=c;vy=d;}}

 static class Plat extends RectF{int type,art=-1;float base,t;Plat(int k,float a,float w){super(a,600,a+w,630);type=k;base=a;}}
 static class Game extends View{
  static final int[][] MOVES={{0,4},{0,2,8},{3,7,5},{0,1,2},{1,4,0},{2,8,3},{5,3,7},{1,2,4,0},{5,4,6,1},{1,3,4,5,6,7,8}};
  static final String[] INTRO={"For a hundred years the Veil has hung over Eldmar. Nothing beneath it truly dies.","Vareth, master of the Shadow Order, raised it. His finest blade was Kael.","One night Vareth took Lira, Kael's sister. Her light now feeds the Veil.","Kael struck his master down and buried him. But the Veil did not fall.","Ten guardians stand between Kael and the tower. Break them. Bring Lira home."};
  static final int[][][] CHUNK={{{3,280,0},{3,500,55},{3,720,110}},{{0,300,0},{4,540,0},{0,790,0}},{{0,300,0},{0,580,0},{6,890,0}},{{2,300,0},{2,430,50},{2,560,100},{2,830,200}},{{5,360,0},{1,740,150}}};
  Bitmap[][][] anim=new Bitmap[20][6][];ArrayList<float[]> corpses=new ArrayList<float[]>();static final int[] BOSSART={0,1,21,20,19,22,23,24,25,18};
  static final int[][] POOL={{30,33,30},{30,31,33},{32,30,33},{31,34,30},{35,32,33},{34,30,31},{35,33,32},{31,34,35},{32,34,33},{35,31,34}};
  /* skeleton, assassin, archer, dog, giant, bat: hp, speed, windup, cooldown, dodge */
  static final float[][] MS={{1,110,.5f,1.3f,.2f},{.9f,220,.35f,.9f,.35f},{.8f,100,.65f,1.7f,.05f},{.7f,240,.35f,1.1f,.25f},{2.4f,65,.85f,2f,.55f},{.6f,160,.45f,1.5f,.3f}};static final int[][] MM={{0,1,4},{1,4,0},{3,10,3},{0,4,1},{0,2,1},{4,3,10}};
  Bitmap[][] mw=new Bitmap[6][3],ma=new Bitmap[6][3];ArrayList<float[]> potions=new ArrayList<float[]>();
  // per kind from 6: health, speed, windup, cooldown, guard chance
  static final float[][] ST={{.8f,190,.45f,1.2f,0},{1.3f,130,.55f,1.3f,.3f},{.9f,230,.35f,1f,.25f},{.8f,100,.7f,1.8f,0},{2.2f,80,.85f,2f,0},{0,0,0,0,0},{.6f,210,.4f,1.4f,.1f},{1,120,.6f,1.7f,.2f},{1.1f,110,.55f,1.4f,.45f},{1.3f,240,.38f,1.1f,.15f},{2.6f,70,.9f,2.2f,.2f},{1,90,.7f,1.6f,.2f}};
  int stage,sel;Bitmap saw,chain,sawbase;Bitmap[] ter=new Bitmap[10],spike=new Bitmap[2];Bitmap[][] spore=new Bitmap[2][4],seal=new Bitmap[2][4],blad=new Bitmap[2][4],pil=new Bitmap[4][3];
  static final int[] TSURF={5,29,20,18,22,23,21,0,18,0},TFILL={0xff090207,0xff0c0410,0xff080304,0xff060505,0xff070305,0xff060308,0xff09050b,0xff0a060f,0xff08040b,0xff100608};static final int[] GLOW={0xff3040,0x40e0ff,0xff8a20,0xb050ff};Bitmap[] sh=new Bitmap[4];float litT;boolean cleared;boolean K,Wp,oK,oW,whip;int knives=3;float knifeT,throwT,whipT,whipCd,fade=1;
  Bitmap knife,khit,kicon,wicon;Bitmap[] wf=new Bitmap[5];ArrayList<float[]> blades=new ArrayList<float[]>(),hits=new ArrayList<float[]>();Bitmap[][] die={new Bitmap[6],new Bitmap[7]};Bitmap[] trap=new Bitmap[44];float dieT;boolean combat;
  static final int[][] TI={{10,200},{2,110},{3,80},{6,90},{0,120},{6,90},{0,120},{5,90},{4,80},{0,120},{0,200},{7,150},{3,90},{9,100},{0,70},{1,220},{8,110},{0,130},{7,170},{2,80},{3,80},{2,80},{6,60},{6,180},{1,190},{1,120},{5,90},{2,110},{2,150},{3,100},{6,60},{0,110},{6,90},{0,120},{6,55},{6,170},{4,100},{10,150},{9,90},{5,90},{6,60},{10,150},{1,170},{0,170}};boolean joy;float stickDx,cine;static final String[] CINE={"Lira: Kael... the sky. Something is coming.","Vareth: Your sister's light belongs to the Veil.","Kael: Get away from her!","Lira: KAEL!","Vareth: Follow me, my finest blade. If you dare."};
  boolean intro,prologue;float land,stance,brk,wallT,kick,camY;int wallDir,kickDir,souls,hpLv,dmLv,arenaAmmo;ArrayList<RectF> walls=new ArrayList<RectF>();
  static final float[] SPD={200,70,120,260,100,160,140,85,230,210},DODGE={.25f,.08f,.15f,.6f,.2f,.35f,.5f,.1f,.4f,.65f},WIND={.45f,.85f,.65f,.35f,.75f,.5f,.55f,.8f,.45f,.38f},REST={.8f,1.3f,1.1f,.45f,1f,.7f,.75f,1.2f,.65f,.4f},LEAD={0,0,.15f,.35f,.2f,.4f,.45f,.1f,.3f,.55f};static final int[] STYLE={2,0,0,1,0,2,1,0,2,1};
  Bitmap lira,sawfloor;float endT;Bitmap[] bb=new Bitmap[10],ar=new Bitmap[6];
  float boostT,bgX,flashP,wall;int ammo,line;boolean[] talked=new boolean[10];
  ArrayList<float[]> packs=new ArrayList<float[]>(),lobs=new ArrayList<float[]>(),booms=new ArrayList<float[]>(),erupt=new ArrayList<float[]>();
  static final String[][] TALK={
   {"Another moth to the Veil. Turn back, Kael.","Not without my sister."},
   {"The roots remember Lira. She screamed your name.","Then they can watch you burn."},
   {"Your master sends his regards, little blade.","Vareth is dead. I buried him.","Did you check the grave?"},
   {"I led armies for Vareth. He still breathes.","Then you will tell me where.","Over my corpse.","Fine."},
   {"I smell her light on you. Delicious.","Choke on it."},
   {"She powers the Veil. Break it and she fades.","You're lying.","Am I?"},
   {"I have seen your ending. You kneel to him.","Look again."},
   {"Kael... it is me, Bram. I cannot stop my hands.","Rest, old friend. I'll end it."},
   {"He waits above. He was always proud of you.","He took everything from me."},
   {"My finest student. I made the Veil so nothing dies again.","You made a cage. Give me my sister.","Then take her from my hands."}};ArrayList<float[]> traps=new ArrayList<float[]>(),boosts=new ArrayList<float[]>();
  static final String[] BOSS={"Gravehound","The Rotwood King","Gromkar the Crusher","Eryndra, Blood Empress","Lord Malphas","The Hollow King","Zephyrion","Infernal Colossus","The Everdark","Vareth"};
  Paint p=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
  Bitmap[] hero=new Bitmap[8],idle=new Bitmap[4],atk=new Bitmap[4],bg=new Bitmap[10];Bitmap menu;
  SharedPreferences save;int state,level,unlocked,jumps,swing;float hp;int potN,startPot,arenaPot,lastStage=-1;boolean H,oH;float healT;Bitmap potPic;Bitmap[] bm=new Bitmap[4],ex=new Bitmap[3],wh=new Bitmap[7];
  float scale=1,ox,oy,x,y,vx,vy,safeX,cam,face=1,time,atkT,dashT,dashCd,inv,acc,end;
  long last;boolean B,oB,ground,arena,L,R,J,A,D,P,oJ,oA,oD,oP;
  int lives,back,drag=-1;float parryT,parryCd,msgT,checkX,sz;String msg="";
  float[][] pad=new float[10][2];static final float[][] DEF={{100,630},{260,630},{880,645},{1180,610},{1035,645},{1180,450},{1035,500},{900,500},{750,600},{450,645}};
  ArrayList<float[]> fires=new ArrayList<float[]>(),hearts=new ArrayList<float[]>(),checks=new ArrayList<float[]>();
  ArrayList<RectF> floor=new ArrayList<RectF>(),spikes=new ArrayList<RectF>();
  ArrayList<float[]> saws=new ArrayList<float[]>();ArrayList<Foe> foes=new ArrayList<Foe>();ArrayList<Shot> shots=new ArrayList<Shot>();Foe boss;

  Game(Context c){super(c);save=c.getSharedPreferences("sv",0);int old=save.getInt("u2",0);unlocked=save.getInt("u3",old/5*3+Math.min(2,old%5));
   for(int i=0;i<8;i++)hero[i]=load("h"+i+".png");
   for(int i=0;i<4;i++){idle[i]=load("m"+i+".png");atk[i]=load("a"+i+".png");}
   for(int t=0;t<6;t++)for(int i=0;i<3;i++){mw[t][i]=load("mw"+t+"_"+i+".png");ma[t][i]=load("ma"+t+"_"+i+".png");}for(int i=0;i<10;i++)bg[i]=load("bg"+i+".jpg");menu=load("menu.jpg");potPic=load("potion.png");for(int i=0;i<4;i++)bm[i]=load("bm"+i+".png");for(int i=0;i<3;i++)ex[i]=load("ex"+i+".png");for(int i=0;i<7;i++)wh[i]=load("wh"+i+".png");potN=startPot=save.getInt("pot",0);sawfloor=load("sawfloor.png");lira=load("lira.png");for(int i=0;i<10;i++)bb[i]=load("boss"+i+".png");for(int i=0;i<6;i++)ar[i]=load("arr"+i+".png");saw=load("saw.png");chain=load("chain.png");sawbase=load("sawbase.png");for(int i=0;i<10;i++)ter[i]=load("ter"+i+".png");for(int i=0;i<2;i++){spike[i]=load("spike_"+i+".png");String v=i==0?"A_":"B_";for(int k=0;k<4;k++){spore[i][k]=load("spore"+v+k+".png");seal[i][k]=load("seal"+v+k+".png");blad[i][k]=load("blade"+v+k+".png");}}for(int i=0;i<4;i++)for(int k=0;k<3;k++)pil[i][k]=load("pil"+i+"_"+k+".png");for(int i=0;i<4;i++)sh[i]=load("sh"+i+".png");knife=load("knife.png");khit=load("khit.png");kicon=load("kicon.png");wicon=load("wicon.png");for(int i=0;i<5;i++)wf[i]=load("w"+i+".png");whip=save.getBoolean("whip",false);fade=save.getFloat("fade",1);for(int i=0;i<6;i++)die[0][i]=load("d0_"+i+".png");for(int i=0;i<7;i++)die[1][i]=load("d1_"+i+".png");for(int i=0;i<44;i++)trap[i]=load("t"+i+".png");
   for(int t=0;t<20;t++)for(int a=0;a<6;a++){ArrayList<Bitmap> l=new ArrayList<Bitmap>();try{for(int i=0;;i++)l.add(BitmapFactory.decodeStream(c.getAssets().open("e"+t+"_"+a+"_"+i+".png")));}catch(java.io.IOException end){}anim[t][a]=l.toArray(new Bitmap[0]);}sz=save.getFloat("sz",1);joy=save.getBoolean("joy",false);souls=save.getInt("souls",0);hpLv=save.getInt("hp",0);dmLv=save.getInt("dm",0);for(int i=0;i<10;i++){pad[i][0]=save.getFloat("x"+i,DEF[i][0]);pad[i][1]=save.getFloat("y"+i,DEF[i][1]);}}
  Bitmap load(String n){try{java.io.InputStream s=getContext().getAssets().open(n);Bitmap b=BitmapFactory.decodeStream(s);s.close();return b;}catch(java.io.IOException e){throw new RuntimeException(e);}}
  void pause(){if(state==3)state=4;L=R=J=A=D=P=B=K=Wp=false;}

  /* per region: 0 spore,1 seal,2 spikes,3 crusher,4 falling pillar,5 half saw,6 pendulum,7 sliding saw,8 bobbing saw,9 cleaver pillar; 100+n is art trap n */
  static final int[][] DECK={{3,2,9,5,115,101,112,107,4},{2,0,124,6,111,101,3,113,7},{9,1,138,129,4,0,5,126,8},{0,118,124,119,6,2,138,136,7},{1,9,3,129,116,3,8,2,139},
   {4,115,101,2,9,120,6,113,3},{0,142,121,7,1,111,3,107,4},{1,138,8,3,9,118,6,125,116},{0,2,136,120,4,124,126,5,119},{3,1,9,4,115,129,6,113,3}};
  static final int[] TERR={9,1,5,3,7,4,2,6,0,8};
  void place(int code,float a){
   if(code>=100){int id=code-100;traps.add(new float[]{20,a,0,0,id});return;}
   int[] kind={2,8,10,3,7,0,4,5,1,11};traps.add(new float[]{kind[code],a,(code%3)*.6f,code==4?0:1});}
  void build(int st){if(st==lastStage)potN=startPot;else startPot=potN;lastStage=st;stage=st;int n=st/3,lv=st%3;level=n;floor.clear();traps.clear();hearts.clear();potions.clear();checks.clear();boosts.clear();foes.clear();shots.clear();arena=false;prologue=false;walls.clear();corpses.clear();camY=0;lives=3;boostT=bgX=0;litT=0;cleared=false;ammo=0;knives=3;knifeT=whipT=whipCd=throwT=0;blades.clear();hits.clear();packs.clear();lobs.clear();booms.clear();erupt.clear();talked[n]=false;
   floor.add(new RectF(0,600,600,900));float px=600;int used=0,total=6+lv,fights=0,start=lv*3;
   for(int i=0;used<total;i++){boolean fight=i%2==1;
    if(i>0){if(i%4==3){for(int q=0;q<3;q++){Plat g=new Plat(0,px+110+q*220,130);g.top=q==1?470:540;g.bottom=g.top+30;floor.add(g);}px+=760;}
     else if(i%4==2){floor.add(new Plat(1,px+185,150));px+=520;}else px+=140+Math.min(n*7,60);}
    float w=1100;floor.add(new RectF(px,600,px+w,900));
    if(!fight){if(i>0){if(potions.size()<3)potions.add(new float[]{px+200,560});}for(int q=0;q<2&&used<total;q++){place(DECK[n][(start+used)%DECK[n].length],px+330+q*470);used++;}}
    else{for(int g=0;g<(n<2&&lv<2?1:2);g++){Foe f=make(POOL[n][(i/2+lv+g)%3],false);f.x=px+w-60-g*170;f.left=px+500;f.right=px+w-30;f.vx=g==0?-1:1;foes.add(f);}
     if(fights%3==2)hearts.add(new float[]{px+w-70,540});else if(fights%3==1)boosts.add(new float[]{px+w-70,540});else packs.add(new float[]{px+w-70,540});
     if((lv+n+fights)%2==0){float[][] l={{260,470},{470,360},{700,360}};for(float[] q:l){Plat g=new Plat(0,px+q[0],140);g.top=q[1];g.bottom=q[1]+26;floor.add(g);}}
     else walls.add(new RectF(px+330,520,px+470,600));
     fights++;}
    px+=w;}
   px+=140;floor.add(new RectF(px,600,px+1100,900));walls.add(new RectF(px+190,-150,px+230,440));walls.add(new RectF(px+450,-300,px+750,600));
   for(int k=0;k<(n<3?2:3);k++)traps.add(new float[]{9,k%2==0?px+450:px+230,k*2.1f,300-k*230});px+=1100;
   end=px+160;floor.add(new RectF(end,600,end+1280,900));
   boss=null;if(lv==2)addBoss();checkX=150;spawn(150);state=3;
   if(n==0&&!intro){intro=prologue=true;cine=0;floor.clear();traps.clear();foes.clear();walls.clear();checks.clear();hearts.clear();packs.clear();boosts.clear();potions.clear();end=99999;floor.add(new RectF(0,600,4200,900));}}
  void addBoss(){boss=make(BOSSART[level],true);boss.x=end+950;boss.left=end+60;boss.right=end+1220;foes.add(boss);}
  Foe make(int k,boolean b){Foe f=new Foe();f.kind=k;f.boss=b;f.h=b?250+level*5:k==10?170:k==6?88:135;f.w=f.h*(b?.7f:.8f);f.y=600;f.hp=f.max=b?18+level*4:3+level/3;f.vx=-1;f.move=-1;if(!b){int t=k-30;f.h=t==4?185:t==3?95:t==5?90:135;f.w=f.h*.8f;f.hp=f.max=(int)((2+level/3)*MS[t][0]*(1+diff()*.015f))+1;}return f;}
  void spawn(float at){x=safeX=at;wall=at-700;y=600;vx=vy=0;hp=5+hpLv;camY=stance=brk=0;inv=1.5f;atkT=dashT=dashCd=parryT=parryCd=flashP=0;cam=Math.max(0,at-450);}
  void retry(){if(lives<=0||!arena){build(stage);return;}potN=arenaPot;
   shots.clear();erupt.clear();lobs.clear();if(arena)ammo=arenaAmmo;float at=checkX;if(arena){arena=false;foes.remove(boss);addBoss();at=end+30;}spawn(at);state=3;}
  void say(String m){msg=m;msgT=.9f;}
  void hurt(){if(inv>0||state!=3)return;hp--;inv=1.2f;vy=-450;if(hp<=0){lives--;state=12;dieT=0;}}
  boolean guard(float from,int cost){if(!P||brk>0||(from-x)*face<0)return false;stance+=cost;flashP=.3f;inv=.4f;
   if(stance>=100){stance=0;brk=1.6f;say("STANCE BROKEN!");}else say("BLOCKED");return true;}
  void struck(Foe f){if(inv>0)return;combat=true;boolean heavy=f.boss&&(f.kind==21||f.kind==24)||f.kind==34;if(heavy&&(f.move==4||!P)&&hp>1)hp--;if(f.move==4||!guard(f.x,f.boss?40:25))hurt();}
  void fire(float a,float b,float vx0,float vy0){shots.add(new Shot(a,b,vx0,vy0));}
  void shoot(float a,float b,float vx0,float vy0){fire(a,b,vx0,vy0);shots.get(shots.size()-1).arrow=true;}
  void arrow(Canvas c,Shot s){Bitmap m=ar[level%6];float h=96f*m.getHeight()/m.getWidth();c.save();c.translate(s.x,s.y);c.rotate((float)Math.toDegrees(Math.atan2(s.vy,s.vx)));pic(c,m,null,new RectF(-48,-h/2,48,h/2));c.restore();}
  void aim(Foe f,float off,float v){float sy=f.y-f.air-f.h*.5f,a=(float)Math.atan2(y-50-sy,x+(f.boss?vx*LEAD[level]:0)-f.x)+off;fire(f.x,sy,(float)Math.cos(a)*v,(float)Math.sin(a)*v);if(!f.boss&&f.kind==32)shots.get(shots.size()-1).arrow=true;}
  float diff(){return stage*5/3f;}
  float per(){return 3.2f/(1+diff()*.008f);}
  float[] spot(float[] t){int id=(int)t[4],b=TI[id][0];float a=t[1],w=TI[id][1];
   if(b==4)return new float[]{a+(float)Math.sin((time*1.4f)*(1.6f+diff()*.02f)+t[2])*130,560};
   if(b==5){double q=Math.sin((time*1.4f)*(1.5f+diff()*.012f)+t[2])*1.1;return new float[]{a+(float)Math.sin(q)*330,220+(float)Math.cos(q)*330};}
   if(b==9)return new float[]{a,480+(float)Math.sin((time*1.4f)*2+t[2])*100};
   float k=Math.max(0,t[3]-.25f);return new float[]{a,Math.min(600,250+2500*k*k)};}
  void sheet(float[] t,float dt){int b=TI[(int)t[4]][0];float a=t[1],w=TI[(int)t[4]][1],dx=Math.abs(x-a),P=per(),c=((time*1.4f)+t[2])%P;
   if(b==0&&c>P*.6f&&dx<w*.3f&&y>530)hurt();
   if(b==1&&dx<Math.min(w,180)*.35f&&y>575)hurt();
   if(b==2){if(t[3]==0&&x>a-140&&x<a+50)t[3]=.001f;if(t[3]>0){t[3]+=dt*1.4f;float by=spot(t)[1];if(t[3]>.25f&&t[3]<1.2f&&dx<w*.4f&&y-95<by&&y>by-80)hurt();if(t[3]>3)t[3]=0;}}
   if(b==3){t[3]-=dt*1.4f;if(t[3]<=0&&x>a-750&&x<a){t[3]=P*.8f;shoot(a-30,560,-650,0);}}
   if(b==4||b==5||b==9){float[] q=spot(t);if(Math.hypot(x-q[0],y-40-q[1])<52)hurt();}
   if(b==6&&c>P*.55f&&dx<Math.min(w,120)*.35f&&y>430)hurt();
   if(b==7&&dx<w*.5f&&y>540)x-=vx*dt*.55f;
   if(b==8){t[3]-=dt*1.4f;if(t[3]<=0&&dx<30&&y>560){x=Math.max(Math.min(x,safeX),x-320);t[3]=4;say("TELEPORTED!");}}}
  void glow(Canvas c,float a,float b,float r,int rgb,int al){}
  void pic(Canvas c,Bitmap m,Rect s,RectF d){p.setStyle(Paint.Style.FILL);p.setColor(0xffffffff);c.drawBitmap(m,s,d,p);}
  void stand(Canvas c,Bitmap m,float a,float h){float w=h*m.getWidth()/m.getHeight();pic(c,m,null,new RectF(a-w/2,606-h,a+w/2,606));}
  void rune(Canvas c,float a,float b,float r,float spin){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(0xffe0b0ff);c.drawCircle(a,b,r,p);c.drawCircle(a,b,r*.72f,p);
   for(int i=0;i<6;i++){double u=spin+i*1.0472,v=u+2.0944;c.drawLine(a+(float)Math.cos(u)*r*.72f,b+(float)Math.sin(u)*r*.72f,a+(float)Math.cos(v)*r*.72f,b+(float)Math.sin(v)*r*.72f,p);}p.setStyle(Paint.Style.FILL);}
  /* kind 0 spore, 1 seal, 2 cleaver pillar, 3 spikes. Everything moves continuously: charge builds 0..1 before act, attack eases in and back out. */
  void cycle(Canvas c,int kind,float a,float m,float warn,float act,float h){int v=level%2;
   float e=m>=act?ease((m-act)/.18f):m<.35f?1-ease(m/.35f):0,q=m>=warn&&m<act?(m-warn)/(act-warn):0,sx=(float)Math.sin(time*70)*3*q;
   int rgb=kind==0?0x80ff30:kind==1?0xb050ff:0xff3040;
   
   if(kind==3){Bitmap s0=spike[0];int bw=s0.getWidth(),bh=s0.getHeight(),cutY=(int)(bh*.62f);float up=h*(.22f+.12f*q+1.0f*e);
    pic(c,s0,new Rect(0,0,bw,cutY),new RectF(a-70+sx,578-up,a+70+sx,580));pic(c,s0,new Rect(0,cutY,bw,bh),new RectF(a-70,578,a+70,606));return;}
   if(kind==0){float wob=.03f*(float)Math.sin(time*4+a),sq=1+wob-.14f*q+.12f*e;Bitmap b=spore[v][0];float ht=v==0?140:120,w=ht*b.getWidth()/b.getHeight()*(2-sq);
    pic(c,b,null,new RectF(a-w/2+sx,606-ht*sq,a+w/2+sx,606));
    if(e>0)for(int i=0;i<22;i++){float k=(time*1.1f+i*.0455f)%1,r=(5+12*k)*e;p.setColor(0xff000000|(i%3==0?0xc8ff60:0x60d020));c.drawCircle(a+(float)Math.sin(i*2.4f+time*3)*(10+34*k),540-k*(h-70)*e,r,p);}}
   else if(kind==1){stand(c,seal[v][0],a+sx,h);float cy=606-h*.52f,r=h*(.12f+.14f*q+.18f*e);
    if(e>0){float w=40*e;p.setColor(0xff7a30c0);c.drawRect(a-w,400,a+w,600,p);p.setColor(0xfff4e0ff);c.drawRect(a-w*.3f,400,a+w*.3f,600,p);}
    if(q>0||e>0)glow(c,a,cy,r*1.1f,rgb,(int)(230*Math.max(q,e)));rune(c,a,cy,r,time*(1+4*q+6*e));}
   else{float out=.12f*q+e*(q>0?1:1);Bitmap open=blad[v][1],bare=blad[v][0];int ow=open.getWidth(),oh=open.getHeight();float sc=h/oh,edge=ow*.34f*sc,half=ow*.16f*sc,reach=edge*1.25f*Math.min(1,out);
    if(reach>1){int y0=(int)(oh*.08f),y1=(int)(oh*.68f);float swing=(float)Math.sin(time*18)*5*e;
     pic(c,open,new Rect(0,y0,(int)(ow*.34f),y1),new RectF(a-half-reach,606-h+y0*sc+swing,a-half,606-h+y1*sc+swing));
     pic(c,open,new Rect((int)(ow*.66f),y0,ow,y1),new RectF(a+half,606-h+y0*sc-swing,a+half+reach,606-h+y1*sc-swing));}
    stand(c,bare,a+sx,h);if(q>0||e>0){float g=Math.max(q,e);glow(c,a,606-h*.6f,7+9*g,rgb,(int)(255*g));}}}
  void turret(Canvas c,float a,float left,float full){float q=left<.6f?1-Math.max(0,left)/.6f:0,kick=left>full-.25f?(left-(full-.25f))/.25f:0;Bitmap m=trap[12];float h=130,w=h*m.getWidth()/m.getHeight();
   c.save();c.scale(-1,1,a,606);c.scale(1+.09f*q,1-.09f*q,a,606);pic(c,m,null,new RectF(a-w/2-14*kick,606-h,a+w/2-14*kick,606));c.restore();if(q>0||kick>0)glow(c,a-w*.3f,560,10+22*Math.max(q,kick),0xff5030,(int)(255*Math.max(q,kick)));}
  /* hanging pillar: ceiling mount, stretching shaft and spiked head whose tips sit at bottom */
  void pillar(Canvas c,float a,float bottom,boolean warn,boolean hit){int th=level%4,len=((int)Math.abs(a)/7)%3;Bitmap m=pil[th][len];int bw=m.getWidth(),bh=m.getHeight();float sx=warn?(float)Math.sin(time*85)*5:0,w=150;
   float scale=w/bw,head=bh*.4f*scale,cap=bh*.2f*scale,top=Math.min(0,camY),headTop=bottom+4-head;
   Rect shaft=new Rect(0,(int)(bh*.4f),bw,(int)(bh*.5f));float step=bh*.1f*scale;
   for(float y0=top+cap-6;y0<headTop;y0+=step){float y1=Math.min(y0+step+1,headTop+1);pic(c,m,new Rect(0,shaft.top,bw,shaft.top+(int)((y1-y0)/scale)),new RectF(a-w/2+sx,y0,a+w/2+sx,y1));}
   if(warn){glow(c,a,bottom-20,70,GLOW[th],230);}
   pic(c,m,new Rect(0,bh-(int)(bh*.4f),bw,bh),new RectF(a-w/2+sx,headTop,a+w/2+sx,bottom+4));
   pic(c,m,new Rect(0,0,bw,(int)(bh*.2f)),new RectF(a-w/2,top,a+w/2,top+cap));
   if(hit&&bottom>596){glow(c,a,600,80,GLOW[th],200);p.setColor(0xff000000|GLOW[th]);for(int i=0;i<14;i++){float k=(time*3+i*.071f)%1,d=(i%2==0?1:-1)*(30+k*(40+i*4));c.drawCircle(a+d,598-(float)Math.sin(k*3.14f)*(20+i*3),5*(1-k)+2,p);}}}
  void art(Canvas c,int id,float a,float bottom,float w){Bitmap m=trap[id];float h=w*m.getHeight()/m.getWidth();pic(c,m,null,new RectF(a-w/2,bottom-h,a+w/2,bottom));}
  void sheetDraw(Canvas c,float[] t){int id=(int)t[4],b=TI[id][0];float a=t[1],w=TI[id][1];
   if(b==8){glow(c,a,540,55+8*(float)Math.sin(time*4),0xb050ff,t[3]>0?60:220);stand(c,seal[level%2][0],a,170+5*(float)Math.sin(time*3+a));rune(c,a,518,t[3]>0?24:38+4*(float)Math.sin(time*5),time*2);}
   else if(b==3){turretArt(c,id,a,t[3],per()*.8f);}
   else if(b==1&&id==42){floorSaw(c,a-42,592+3*(float)Math.sin(time*6),40);floorSaw(c,a+42,592-3*(float)Math.sin(time*6),40);}
   else if(b==1||b==7){glow(c,a,590,Math.min(w,160)*.45f,0xff5030,110+(int)(60*Math.sin(time*5+a)));float k=1+.035f*(float)Math.sin(time*5+a);Bitmap m=trap[id];float h=w*m.getHeight()/m.getWidth();int bw=m.getWidth(),bh=m.getHeight();
     if(id==15)pic(c,m,new Rect((int)(bw*.17f),(int)(bh*.2f),(int)(bw*.79f),(int)(bh*.72f)),new RectF(a-w/2,600-h*.22f,a+w/2,600+h*.3f));
     else{float keep=id==18?.86f:.72f;pic(c,m,new Rect(0,0,bw,(int)(bh*keep)),new RectF(a-w/2,606-h*keep*k,a+w/2,606));}}
   else{float[] q=spot(t);float h=w*trap[id].getHeight()/trap[id].getWidth();
    if(b==5){hang(c,a,220,q[0],q[1]);disc(c,q[0],q[1],w*.55f);}
    else if(b==4&&id==36){disc(c,q[0],q[1],w*.5f);}
    else if(b==4){c.save();c.rotate(time*260,q[0],q[1]);art(c,id,q[0],q[1]+h/2,w);c.restore();}
    else if(b==9){c.save();c.rotate((float)Math.sin(time*3+a)*12,q[0],q[1]);art(c,id,q[0],q[1]+h/2,w);c.restore();}
    else{boolean warn=b==2&&t[3]>0&&t[3]<.25f;if(warn)glow(c,a,590,50,0xff3040,220);art(c,id,q[0]+(warn?(float)Math.sin(time*90)*6:0),q[1],w);}}}
  void turretArt(Canvas c,int id,float a,float left,float full){float kick=left>full-.25f?(left-(full-.25f))/.25f:0,q=left>0&&left<.6f?1-left/.6f:0;c.save();c.scale(-1,1,a,604);c.scale(1+.09f*q,1-.09f*q,a,604);art(c,id,a-14*kick,604,TI[id][1]*1.4f);c.restore();if(q>0||kick>0)glow(c,a-30,560,10+22*Math.max(q,kick),0xff5030,(int)(255*Math.max(q,kick)));}
  float crush(float[] t){float c=((time*1.4f)+t[2])%2.6f;if(c<1.7f)return 380;if(c<1.9f){float k=(c-1.7f)/.2f;return 380+220*k*k;}return c<2.1f?600:600-220*ease((c-2.1f)/.5f);}
  float drop(float[] t){float k=Math.max(0,t[3]-.2f),d=Math.min(600,250+4000*k*k);return t[3]>1.2f?600-350*ease((t[3]-1.2f)/1.4f):d;}
  float[] blade(float[] t){
   if(t[0]==1)return new float[]{t[1],480+(float)Math.sin((time*1.4f)*(1.8f+level*.1f)+t[2])*110,34};
   if(t[0]==4){double a=Math.sin((time*1.4f)*(1.7f+level*.08f)+t[2])*1.1;return new float[]{t[1]+(float)Math.sin(a)*400,150+(float)Math.cos(a)*400,40};}
   return new float[]{t[1],648-rise(t[2])*66,36};}
  float rise(float ph){float m=(time*1.4f+ph)%2.6f;return m<.7f?0:m<.95f?ease((m-.7f)/.25f):m<1.9f?1:m<2.2f?1-ease((m-1.9f)/.3f):0;}
  void floorSaw(Canvas c,float a,float y,float r){c.save();c.clipRect(new RectF(a-r-6,y-r-20,a+r+6,596));disc(c,a,y,r);c.restore();pic(c,sawfloor,null,new RectF(a-r*1.5f,590,a+r*1.5f,608));}

  void step(float dt){combat=false;time+=dt;inv-=dt;atkT-=dt;dashT-=dt;dashCd-=dt;parryT-=dt;parryCd-=dt;msgT-=dt;boostT-=dt;flashP-=dt;
   if(prologue&&cine<7){cine+=dt;L=R=J=A=D=P=B=K=Wp=false;face=1;}
   float dir=(R?1:0)-(L?1:0);if(dir!=0&&atkT<=0)face=dir;vx=dir*(boostT>0?500:340);
   wallT-=dt;kick-=dt;
   if(J&&!oJ){if(wallT>0&&!ground){vy=-820;kick=.16f;kickDir=-wallDir;wallT=0;jumps=1;}else if(jumps<2){vy=-820;jumps++;ground=false;}}
   if(kick>0)vx=kickDir*380;
   if(A&&!oA&&atkT<=(boostT>0?0:-.1f))atkT=.27f;
   if(D&&!oD&&dashCd<=0){dashT=.18f;dashCd=.7f;inv=Math.max(inv,.3f);}
   brk-=dt;if(!P)stance=0;else if(brk<=0){parryT=.05f;vx*=.35f;}
   if(B&&!oB&&ammo>0){ammo--;lobs.add(new float[]{x,y-70,face*520,-420,.9f});}
   knifeT-=dt;throwT-=dt;whipT-=dt;whipCd-=dt;if(knives==0&&knifeT<=0)knives=3;
   if(K&&!oK&&knives>0&&throwT<=0){knives--;throwT=.22f;blades.add(new float[]{x+face*30,y-65,face*950});if(knives==0)knifeT=10;}
   if(H&&!oH&&state==3&&potN>0&&hp<5+hpLv){potN--;hp=Math.min(5+hpLv,hp+.15f*(5+hpLv));healT=.8f;say("+15% HEALTH");}oH=H;healT-=dt;
   if(Wp&&!oW&&whip&&whipCd<=0){whipT=.45f;whipCd=.8f;}
   for(Iterator<float[]> it=blades.iterator();it.hasNext();){float[] q=it.next();q[0]+=q[2]*dt;if(Math.abs(q[0]-x)>900)it.remove();}
   for(Iterator<float[]> it=hits.iterator();it.hasNext();){float[] q=it.next();q[2]-=dt;if(q[2]<=0)it.remove();}
   oK=K;oW=Wp;oJ=J;oA=A;oD=D;oP=P;oB=B;
   for(Iterator<float[]> it=packs.iterator();it.hasNext();){float[] h=it.next();if(Math.abs(x-h[0])<40&&Math.abs(y-48-h[1])<70){ammo=Math.min(5,ammo+2);say("+2 BOMBS");it.remove();}}
   for(Iterator<float[]> it=lobs.iterator();it.hasNext();){float[] q=it.next();q[0]+=q[2]*dt;q[3]+=1500*dt;q[1]+=q[3]*dt;q[4]-=dt;boolean hit=q[4]<=0;
    for(Foe f:foes)if(Math.abs(f.x-q[0])<f.w*.4f&&q[1]>f.y-f.air-f.h*.8f&&q[1]<f.y-f.air)hit=true;
    if(hit){for(Foe f:foes)if(Math.hypot(f.x-q[0],f.y-f.air-f.h*.4f-q[1])<170+f.w*.3f){f.hp-=(f.boss?5/3f:5)*(1+.2f*dmLv);f.flash=.3f;}
     if(Math.hypot(x-q[0],y-48-q[1])<170)hurt();booms.add(new float[]{q[0],q[1],.35f});it.remove();}}
   for(Iterator<float[]> it=booms.iterator();it.hasNext();){float[] q=it.next();q[2]-=dt;if(q[2]<=0)it.remove();}
   for(Iterator<float[]> it=erupt.iterator();it.hasNext();){float[] q=it.next();q[1]+=dt*1.4f;if(q[1]>.7f&&Math.abs(x-q[0])<45&&y>400)hurt();if(q[1]>1.2f)it.remove();}
   if(dashT>0){vx=face*900;vy=0;}else vy=Math.min(vy+2200*dt,1100);
   float oldX=x;x=Math.max(20,x+vx*dt);if(arena)x=Math.max(end+30,Math.min(end+1250,x));
   for(RectF w:walls)if(x+22>w.left&&x-22<w.right&&y>w.top+1&&y-95<w.bottom){int d=x<w.centerX()?1:-1;x=d>0?w.left-22:w.right+22;wallDir=d;wallT=.12f;if(!ground&&dir==d&&vy>70){vy=70;jumps=1;}}
   boolean air=!ground;float oldY=y;y+=vy*dt;ground=false;land-=dt;
   for(RectF f:floor){Plat m=f instanceof Plat?(Plat)f:null;
    if(m!=null&&m.type==2&&m.t>0){m.t+=dt;if(m.t>.55f)m.top=2000;if(m.t>3){m.t=0;m.top=m.art<0?600:480;}}
    boolean on=false;
    if(x+22>f.left&&x-22<f.right){
     if(oldY<=f.top+1&&y>=f.top&&vy>=0){y=f.top;vy=0;ground=on=true;jumps=0;if(m==null&&x>f.left+40&&x<f.right-40)safeX=f.left+60;}
     else if(m==null&&y>f.top+2)x=(x<(f.left+f.right)/2)?f.left-22:f.right+22;}
    if(m!=null&&on&&m.type==2&&m.t==0)m.t=.001f;
    if(m!=null&&m.type==1){float nl=m.base+(float)Math.sin(time*1.4f)*130;if(on)x+=nl-m.left;m.left=nl;m.right=nl+150;}}
   for(RectF w:walls)if(x+21>w.left&&x-21<w.right&&y>w.top&&y-95<w.bottom){if(vy>=0&&oldY<=w.top+2){y=w.top;vy=0;ground=true;jumps=0;}else{y=w.bottom+95;vy=0;}}
   if(prologue&&x>3700){build(0);return;}
   if(air&&ground)land=.14f;
   if(y>850){inv=0;hurt();x=safeX;y=600;vy=0;inv=1.5f;wall=Math.min(wall,x-600);}
   bgX+=Math.max(0,Math.min(20,x-oldX))*.35f;
   RectF me=new RectF(x-22,y-95,x+22,y);
   for(float[] t:traps){if(Math.abs(t[1]-x)>900)continue;int k=(int)t[0];
    if(k==0&&x+18>t[1]-50&&x-18<t[1]+40+level*5&&y>575)hurt();
    if(k==2&&((time*1.4f)+t[2])%3>2.3f&&Math.abs(x-t[1])<48&&y>400)hurt();
    if(k==3&&Math.abs(x-t[1])<68&&y-95<crush(t))hurt();
    if(k==1||k==4||k==5){float[] q=blade(t);if(Math.hypot(x-q[0],y-48-q[1])<q[2]+24)hurt();}
    if(k==10&&((time*1.4f)+t[2])%2.2f>1.5f&&Math.abs(x-t[1])<60&&y>540)hurt();
    if(k==20)sheet(t,dt);
    if(k==9&&Math.hypot(x-t[1],y-48-(t[3]+(float)Math.sin((time*1.4f)*2.6f+t[2])*130))<54)hurt();
    if(k==7){if(t[3]==0&&x>t[1]-130&&x<t[1]+60)t[3]=.001f;
     if(t[3]>0){t[3]+=dt*1.4f;float b=drop(t);if(t[3]>.2f&&t[3]<1.1f&&Math.abs(x-t[1])<62&&y-95<b&&y>b-60)hurt();if(t[3]>3)t[3]=0;}}
    if(k==11&&((time*1.4f)+t[2])%2.8f>1.9f&&Math.abs(x-t[1])<62&&y>450)hurt();
    if(k==8&&((time*1.4f)+t[2])%3>2.75f&&Math.abs(x-t[1])<42)hurt();
    if(k==6){t[3]-=dt*1.4f;if(t[3]<=0&&t[1]>x-100){t[3]=2.2f-level*.08f;shoot(t[1]+60,560,-680,0);}}}
   for(Iterator<float[]> it=potions.iterator();it.hasNext();){float[] q=it.next();if(potN<3&&Math.abs(x-q[0])<40&&Math.abs(y-48-q[1])<70){potN++;say("POTION "+potN+"/3");it.remove();}}
   for(Iterator<float[]> it=hearts.iterator();it.hasNext();){float[] h=it.next();if(Math.abs(x-h[0])<40&&Math.abs(y-48-h[1])<70){lives=Math.min(5,lives+1);say("+1 LIFE");it.remove();}}
   for(Iterator<float[]> it=boosts.iterator();it.hasNext();){float[] h=it.next();if(Math.abs(x-h[0])<40&&Math.abs(y-48-h[1])<70){boostT=10;say("BLOOD FRENZY!");it.remove();}}
   for(float[] q:checks)if(q[1]==0&&x>q[0]){q[1]=1;checkX=q[0];hp=5+hpLv;say("CHECKPOINT");}
   if(!prologue&&(stage%3!=2||cleared)){float sx=end+(stage%3==2?1000:700);if(litT>0||Math.abs(x-sx)<70){if(litT==0)say("SHRINE AWAKENED");litT+=dt;if(litT>1.6f){win();return;}}}
   if(stage%3==2&&!arena&&x>end+40){arena=true;arenaAmmo=ammo;arenaPot=potN;hp=5+hpLv;shots.clear();boss.cd=1.2f;if(!talked[level]){talked[level]=true;line=0;state=8;L=R=J=A=D=P=B=K=Wp=false;return;}}
   RectF cut=new RectF(face>0?x:x-140,y-135,face>0?x+140:x,y+10);
   for(Iterator<Foe> it=foes.iterator();it.hasNext();){Foe f=it.next();
    if(Math.abs(f.x-x)>1200||(f.boss&&!arena))continue;
    f.t+=dt;f.flash-=dt;f.cd-=dt;boolean rage=f.boss&&f.hp<=f.max/2;
    float reach=f.w*.5f+80,dist=Math.abs(f.x-x),spd=f.boss?SPD[level]*(rage?1.3f:1):MS[f.kind-30][1]+level*3;
    boolean flyer=f.boss?(f.kind==20||f.kind==23||f.kind==25):f.kind==35;
    float lift=flyer&&f.mode==0?120:0;if(!(f.mode==2&&f.move==4))f.air+=(lift-f.air)*Math.min(1,dt*5);
    if(f.mode==0){f.seen|=f.boss||dist<750;f.vx=f.seen?(x<f.x?-1:1):f.vx;
     if(!f.seen){f.x+=f.vx*50*dt;if(f.x<=f.left||f.x>=f.right)f.vx=-f.vx;}
     else{boolean back=!f.boss&&(f.kind==32&&dist<230||f.cd>0&&f.hp<=f.max/3&&(f.kind==30||f.kind==33||f.kind==34));if(back)f.x-=f.vx*spd*.7f*dt;else if(dist>reach*.8f&&!(f.kind==32&&dist<420))f.x+=f.vx*spd*dt;
      if(f.cd<=0){int m;
       if(f.boss){int[] list=MOVES[level];int q=(int)(Math.random()*list.length);m=list[q];if(m==f.move)m=list[(q+1)%list.length];
        if(m==0&&dist>reach*1.5f)for(int v2:list)if(v2!=0)m=v2;}
       else{int t=f.kind-30;m=MM[t][(int)(Math.random()*3)];if(dist>reach*2&&(t==0||t==4)&&m==0)m=1;}
       f.move=m;f.mode=1;f.t=0;}}}
    else if(f.mode==1){
     if(f.t>(f.boss?WIND[level]*(rage?.75f:1):MS[f.kind-30][2])){f.mode=2;f.t=0;float v=360+level*15;
      if(f.move==2){fire(f.x,575,-v,0);fire(f.x,575,v,0);}
      if(f.move==3||f.move==10){int c=f.move==10?1:f.boss?(rage?2:1):0;for(int i=-c;i<=c;i++)aim(f,i*.3f,v);}
      if(f.move==4)f.vx=(x-f.x)/.7f;
      if(f.move==5){f.x=Math.max(f.left,Math.min(f.right,x-face*reach*.8f));f.vx=x<f.x?-1:1;f.move=0;f.mode=1;f.t=.3f;}
      if(f.move==6)for(int i=-3;i<=3;i++)fire(x+i*170,-200-Math.abs(i)*90,0,520);
      if(f.move==8)for(int i=-1;i<=1;i++)erupt.add(new float[]{x+i*180,0});
      if(f.move==7)for(int i=0;i<(rage?12:8);i++){double a=i*6.283/(rage?12:8);fire(f.x,f.y-f.air-f.h*.5f,(float)Math.cos(a)*300,(float)Math.sin(a)*300);}}}
    else if(f.mode==2){float front=f.x+Math.signum(f.vx)*reach;
     if(f.move==0&&f.t<.18f&&RectF.intersects(me,new RectF(Math.min(f.x,front),f.y-f.h*.6f,Math.max(f.x,front),f.y)))struck(f);
     if(f.move==1){f.x+=f.vx*(560+level*20)*dt;if(Math.abs(f.x-x)<f.w*.35f&&y>f.y-f.h*.7f)struck(f);}
     if(f.move==4){f.x+=f.vx*dt;f.air=(float)Math.sin(Math.min(1,f.t/.7f)*3.1416f)*260;
      if(f.t>=.7f){f.air=0;f.mode=3;f.t=0;if(Math.abs(f.x-x)<f.w*.6f&&y>540)struck(f);if(f.boss){fire(f.x,575,-420,0);fire(f.x,575,420,0);}}}
     else if(f.mode==2&&f.t>.4f){f.mode=3;f.t=0;}}
    else if(f.t>(f.boss?.45f:.6f)){f.mode=0;f.cd=f.boss?REST[level]*(rage?.6f:1):MS[f.kind-30][3]*(1-diff()*.006f);
     if(f.boss&&level>=3&&f.chain<(rage?2:1)){f.chain++;f.cd=0;}else f.chain=0;}
    f.x=Math.max(f.left,Math.min(f.right,f.x));
    RectF body=new RectF(f.x-f.w*.38f,f.y-f.air-f.h*.8f,f.x+f.w*.38f,f.y-f.air);
    float dmg=(boostT>0?2:1)*(1+.2f*dmLv);
    for(Iterator<float[]> bi=blades.iterator();bi.hasNext();){float[] q=bi.next();if(body.contains(q[0],q[1])){bi.remove();f.hp-=1.5f*(1+.2f*dmLv);f.flash=.2f;f.seen=true;hits.add(new float[]{q[0],q[1],.2f});}}
    if(whipT>.08f&&whipT<.26f&&f.flash<=0&&RectF.intersects(new RectF(face>0?x:x-470,y-150,face>0?x+470:x,y),body)){f.hp-=dmg;f.flash=.3f;f.seen=true;if(!f.boss){f.mode=3;f.t=-.7f;}hits.add(new float[]{f.x,f.y-f.h*.5f,.2f});}
    if(atkT>.08f&&atkT<.22f&&f.flash<=0&&RectF.intersects(cut,body)){f.flash=.3f;
     if(f.mode==0&&Math.random()<(f.boss?DODGE[level]:MS[f.kind-30][4])){int style=f.boss?STYLE[level]:f.kind%3;
      if(style==0)say("BLOCKED!");else{f.x=Math.max(f.left,Math.min(f.right,style==1?f.x+(f.x>x?220:-220):x-face*180));say("EVADED!");}
      f.cd=.15f;}else f.hp-=dmg;f.seen=true;if(!ground){vy=-500;jumps=1;}}
    for(Iterator<Shot> si=shots.iterator();si.hasNext();){Shot sh=si.next();if(sh.mine&&body.contains(sh.x,sh.y)){si.remove();f.hp-=2*(1+.2f*dmLv);f.flash=.3f;}}
    if(f.hp<=0){it.remove();if(!f.boss)for(int i=0;i<3;i++)hits.add(new float[]{f.x+(i-1)*28,f.y-f.air-f.h*(.3f+.2f*i),.2f+.08f*i});if(!f.boss&&f.kind<30&&(f.kind==6||f.kind>=7&&anim[f.kind-7][4].length>0))corpses.add(new float[]{f.x,f.y,f.kind==6?19:f.kind-7,0,f.vx,f.h});souls+=f.boss?20:2;save.edit().putInt("souls",souls).apply();if(f.boss){cleared=true;shots.clear();erupt.clear();say("THE SHRINE AWAITS");}}}
   for(Iterator<Shot> it=shots.iterator();it.hasNext();){Shot s=it.next();s.x+=s.vx*dt;s.y+=s.vy*dt;
    float dx=s.x-x,dy=s.y-(y-48);
    if(!s.mine&&Math.abs(dx)<34&&Math.abs(dy)<58){if(guard(s.x-s.vx*.1f,20))it.remove();else if(dashT<=0){combat=true;hurt();combat=false;it.remove();}}
    else if(Math.abs(dx)>1400||s.y<-700||s.y>800)it.remove();}
   float target=arena?end:Math.max(0,x-450);cam+=(target-cam)*Math.min(1,dt*6);camY+=(Math.min(0,y-430)-camY)*Math.min(1,dt*7);}
  void win(){startPot=potN;lastStage=-1;save.edit().putInt("pot",potN).apply();endT=0;state=6;shots.clear();if(stage+1>unlocked){unlocked=Math.min(29,stage+1);save.edit().putInt("u3",unlocked).apply();}}

  void text(Canvas c,String s,float a,float b,float size,int col){p.setColor(col);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.create(Typeface.SERIF,Typeface.BOLD));c.drawText(s,a,b,p);}
  void button(Canvas c,String s,float a,float b,float w,boolean on){p.setColor(0xcc140a1e);c.drawRoundRect(new RectF(a-w/2,b-38,a+w/2,b+38),14,14,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(on?0xffb03060:0xff55445f);c.drawRoundRect(new RectF(a-w/2,b-38,a+w/2,b+38),14,14,p);p.setStyle(Paint.Style.FILL);text(c,s,a,b+11,32,on?0xfff0e0ff:0xff776680);}
  void sprite(Canvas c,Bitmap b,float cx,float foot,float h,boolean flip,float sy,float rot){float w=h*b.getWidth()/b.getHeight();c.save();c.translate(cx,foot);c.scale(flip?-1:1,sy);c.rotate(rot);c.drawBitmap(b,null,new RectF(-w/2,-h,w/2,0),p);c.restore();}

  protected void onDraw(Canvas c){
   long now=System.nanoTime();float el=last==0?0:Math.min(.05f,(now-last)/1e9f);last=now;
   if(state==3){float rem=el;while(rem>.0001f&&state==3){float d=Math.min(rem,1/90f);step(d);rem-=d;}}else time+=el;if(state==12&&(dieT+=el)>1.8f)state=5;
   scale=Math.min(getWidth()/1280f,getHeight()/720f);ox=(getWidth()-1280*scale)/2;oy=(getHeight()-720*scale)/2;
   c.drawColor(0xff000000);c.save();c.translate(ox,oy);c.scale(scale,scale);c.clipRect(0,0,1280,720);
   RectF full=new RectF(0,0,1280,720);
   if(state==11){text(c,"REGION "+(sel+1),640,140,52,0xffe8d0ff);for(int i=0;i<3;i++){int v=sel*3+i;button(c,v<=unlocked?(i==2?"BOSS":"Stage "+(i+1)):"Locked",400+i*240,340,210,v<=unlocked);}button(c,"Back",640,620,220,true);}
   else if(state==10){c.drawColor(0xff0c0614);text(c,"SOUL SHOP",640,130,56,0xffe8d0ff);text(c,"Souls: "+souls+"    Lv "+(hpLv+dmLv)+"/10",640,200,36,0xff80e0ff);
    button(c,hpLv<5?"Vitality "+hpLv+"/5  -  "+15*(hpLv+1):"Vitality MAX",640,320,520,hpLv<5&&souls>=15*(hpLv+1));button(c,dmLv<5?"Blade "+dmLv+"/5  -  "+15*(dmLv+1):"Blade MAX",640,430,520,dmLv<5&&souls>=15*(dmLv+1));button(c,whip?"Thorn Whip  -  OWNED":"Thorn Whip  -  100",640,540,520,!whip&&souls>=100);button(c,"Back",640,650,220,true);}
   else if(state==9){c.drawColor(0xff07040c);pic(c,menu,null,full);p.setColor(0xd007040c);c.drawRect(full,p);String t=INTRO[line];int cut=t.indexOf(' ',t.length()/2);text(c,t.substring(0,cut),640,340,34,0xfff0e0ff);text(c,t.substring(cut+1),640,395,34,0xfff0e0ff);text(c,"tap to continue",640,650,24,0xff887799);button(c,"Skip",1150,60,180,true);}
   else if(state==7){c.drawColor(0xff100818);text(c,"DRAG BUTTONS TO MOVE THEM",640,120,40,0xffe8d0ff);button(c,"Size "+Math.round(sz*100)+"%",420,230,260,true);button(c,"Reset",700,230,220,true);button(c,"Done",940,230,200,true);button(c,"Opacity "+Math.round(fade*100)+"%",160,230,240,true);button(c,joy?"Movement: Joystick":"Movement: Buttons",640,330,420,true);drawPads(c);}
   else if(state<3||state==11){pic(c,menu,null,full);p.setColor(state==0?0x22000000:0xcc08040e);c.drawRect(full,p);
    for(int i=0;i<30;i++){p.setColor(0x66d05080);c.drawCircle((i*137+time*20)%1280,720-(i*71+time*(25+i%5*9))%720,2+i%3,p);}
    if(state==0){button(c,unlocked>0?"Continue":"Begin",1050,390,300,true);button(c,"Soul Shop",1050,305,300,true);button(c,"Levels",1050,475,300,true);button(c,"Settings",1050,560,300,true);button(c,"How to Play",1050,645,300,true);}
    if(state==1){text(c,"CHOOSE YOUR DESCENT",640,110,50,0xffe8d0ff);for(int i=0;i<10;i++)button(c,i*3<=unlocked?"Region "+(i+1):"Locked",160+i%5*240,280+i/5*150,210,i<=unlocked);button(c,"Back",640,620,220,true);}
    if(state==2){String[] h={"◀ ▶ move    ▲ jump (tap twice to double jump)","SLASH attacks. Hit a foe mid-air to bounce.","Hold shield to block. !! attacks cannot be blocked.","No checkpoints, only lives. Grab the bolt for a 10s Frenzy."};for(int i=0;i<4;i++)text(c,h[i],640,200+i*80,34,0xffe8d0ff);button(c,"Back",640,620,220,true);}
   }else drawWorld(c,full);
   c.restore();postInvalidateOnAnimation();}

  void drawWorld(Canvas c,RectF full){
   float off=(cam*.35f)%2560;for(int k=0;k<3;k++){c.save();c.translate(k*1280-off+(k==1?1280:0),0);c.scale(k==1?-1:1,1);pic(c,bg[level],null,full);c.restore();}p.setColor(0x55080410);c.drawRect(full,p);
   c.save();c.translate(-cam,-camY);
   for(RectF w:walls){wallDraw(c,w);}
   for(float[] t:traps)if(t[0]==9){float v=t[3]+(float)Math.sin((time*1.4f)*2.6f+t[2])*130;disc(c,t[1],v,44);}
   if(!prologue&&end<9e4){float sx=end+(stage%3==2?1000:700);if(stage%3!=2||cleared){Bitmap m=sh[litT<=0?0:1+Math.min(2,(int)(litT/.4f))];float w=270,h=w*m.getHeight()/m.getWidth();
     if(litT>0){p.setColor(0x55ff2050);c.drawCircle(sx,600-h*.35f,90+litT*60+(float)Math.sin(time*9)*8,p);}pic(c,m,null,new RectF(sx-w/2,603-h,sx+w/2,603));}}
   if(prologue)scene(c);
   for(RectF f:floor){if(f.top>900)continue;Plat m=f instanceof Plat?(Plat)f:null;float sh=m!=null&&m.type==2&&m.t>0?(float)Math.sin(time*80)*4:0;c.save();c.translate(sh,0);ground(c,f,m!=null);c.restore();}
   for(float[] t:traps){int k=(int)t[0];float a=t[1];
    if(k==0){float r=34+level;c.save();c.clipRect(new RectF(a-70,480,a+70,600));disc(c,a-5,598-(float)Math.abs(Math.sin((time*1.4f)*3+t[2]))*8,r+16);c.restore();pic(c,sawbase,null,new RectF(a-58,586,a+48,606));}
    if(k==2){float m=((time*1.4f)+t[2])%3;cycle(c,0,a,m,1.6f,2.3f,210);}
    if(k==11){float m=((time*1.4f)+t[2])%2.8f;cycle(c,2,a,m,1.2f,1.9f,200);}
    if(k==8){float m=((time*1.4f)+t[2])%3;cycle(c,1,a,m,1.9f,2.75f,200);}
    if(k==10){float m=((time*1.4f)+t[2])%2.2f;cycle(c,3,a,m,1.0f,1.5f,90);}
    if(k==7){float q=t[3];float bt=drop(t),sx=q>0&&q<=.2f?(float)Math.sin(time*85)*5:0;p.setColor(0xff776080);p.setStrokeWidth(5);c.drawLine(a-45,camY,a-45+sx,bt-90,p);c.drawLine(a+45,camY,a+45+sx,bt-90,p);pillar(c,a,bt,false,false);if(q>.45f&&q<.85f)glow(c,a,600,70,0xff5040,210);}
    if(k==20)sheetDraw(c,t);
    if(k==3){float m=((time*1.4f)+t[2])%2.6f;pillar(c,a,crush(t),m>1.2f&&m<1.7f,m>1.88f&&m<2.2f);}
    if(k==5){float[] q=blade(t);float m=((time*1.4f)+t[2])%2.6f;floorSaw(c,a,q[1],q[2]+14);if(m>.3f&&m<1.2f){p.setColor(0xffff3050);for(int i=0;i<6;i++){float u=((time*1.4f)*3+i*.17f)%1;c.drawCircle(a+(i-2.5f)*18*(1+u),590-40*u,3,p);}}}
    if(k==1||k==4){float[] q=blade(t);hang(c,a,k==4?150:0,q[0],q[1]);disc(c,q[0],q[1],q[2]+14);}
    if(k==6)turret(c,a+72,t[3],2.2f-level*.08f);}
   p.setAlpha(255);for(float[] q:checks){p.setColor(0xff776080);c.drawRect(q[0]-3,510,q[0]+3,600,p);if(q[1]==1)flame(c,q[0],40);p.setColor(q[1]==1?0xffffb040:0xff443350);c.drawCircle(q[0],505,13,p);}
   for(float[] q:potions){float b=q[1]+(float)Math.sin(time*3+q[0])*7,pw=60f*potPic.getWidth()/potPic.getHeight();pic(c,potPic,null,new RectF(q[0]-pw/2,b-30,q[0]+pw/2,b+30));}
   if(healT>0){float b=y-150-(.8f-healT)*50,pw=44f*potPic.getWidth()/potPic.getHeight();pic(c,potPic,null,new RectF(x-pw/2,b-22,x+pw/2,b+22));p.setColor(0xffff4060);for(int i=0;i<8;i++){float u=(time*1.5f+i*.125f)%1;c.drawCircle(x+(float)Math.sin(i*2.4f)*40,y-u*120,4*(1-u)+1,p);}}
   for(float[] h:hearts)text(c,"\u2665",h[0],h[1]+(float)Math.sin(time*4)*8,52,0xffff4070);
   for(float[] h:boosts)text(c,"\u26A1",h[0],h[1]+(float)Math.sin(time*4)*8,56,0xffffd040);
   for(float[] q:erupt){if(q[1]>.7f){float g=ease((q[1]-.7f)/.12f);pic(c,spike[1],null,new RectF(q[0]-55,606-215*g,q[0]+55,606));}else{glow(c,q[0],598,55,0xff3040,90+(int)(q[1]*200));pic(c,spike[0],null,new RectF(q[0]-50+(float)Math.sin(time*60)*4*q[1],588-q[1]*20,q[0]+50+(float)Math.sin(time*60)*4*q[1],606));}}
   for(float[] h:packs){bomb(c,h[0],h[1],20);}
   for(float[] q:lobs)bomb(c,q[0],q[1],14);
   for(float[] q:blades){c.save();c.translate(q[0],q[1]);c.scale(q[2]<0?-1:1,1);pic(c,knife,null,new RectF(-55,-14,35,14));c.restore();}
   for(float[] q:hits)pic(c,khit,null,new RectF(q[0]-40,q[1]-40,q[0]+40,q[1]+40));
   for(float[] q:corpses){q[3]+=.016f;Bitmap[] d=anim[(int)q[2]][4];int i=Math.min(d.length-1,(int)(q[3]/.22f));p.setAlpha(q[3]<2?255:Math.max(0,(int)(255*(3-q[3]))));sprite(c,d[i],q[0],q[1],q[5]*d[i].getHeight()/anim[(int)q[2]][0][0].getHeight(),q[4]<0,1,0);p.setAlpha(255);}
   for(Foe f:foes){p.setAlpha(255);if(!f.boss){monster(c,f);continue;}float bob=f.mode==0?(float)Math.abs(Math.sin(f.t*7))*9:0,rot=0,sq=1+.025f*(float)Math.sin(time*4),lunge=0,mix=0;
    if(f.mode==1){float k=ease(f.t/.45f);rot=-14*k;sq=1-.12f*k;lunge=-f.vx*25*k;mix=ease((f.t-.3f)/.2f);}
    else if(f.mode==2){float k=ease(f.t/.14f);rot=-14+30*k;sq=.88f+.17f*k;lunge=f.vx*(-25+80*k);mix=1;}
    else if(f.mode==3){float k=1-ease(f.t/.4f);rot=16*k;sq=1+.05f*k;lunge=f.vx*55*k;mix=k;}
    if(f.flash>.18f)p.setColorFilter(new LightingColorFilter(0xffffff,0x888888));
    else if(f.mode==1)p.setColorFilter(new LightingColorFilter(0xffffff,0x500000));
    
    float fx=f.x+lunge,fy=f.y-bob-f.air;
    if(f.boss){sprite(c,bb[level],fx,fy,f.h,f.vx<0,sq,rot);}
    else{if(f.mode==2){p.setAlpha(70);sprite(c,atk[f.kind],fx-f.vx*45,fy,f.h,f.vx<0,sq,rot);p.setAlpha(255);}
    if(mix<1)sprite(c,idle[f.kind],fx,fy,f.h,f.vx<0,sq,rot);
    if(mix>0){p.setAlpha((int)(255*mix));sprite(c,atk[f.kind],fx,fy,f.h,f.vx<0,sq,rot);p.setAlpha(255);}}
    p.setColorFilter(null);
    if(f.mode==1)text(c,f.move==4?"!!":"!",f.x,f.y-f.h-10,56,f.move==4?0xffff2040:0xffffc040);
    if(f.mode==2&&f.move==0&&f.t<.25f){float r=f.w*.5f+80;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(18);p.setColor(0xccff4060);c.drawArc(new RectF(f.x-r,f.y-f.h*.7f,f.x+r,f.y),f.vx>0?-70+f.t*300:250-f.t*300,60,false,p);p.setStyle(Paint.Style.FILL);}}
   for(float[] q:booms){float k=Math.max(0,Math.min(.99f,1-q[2]/.35f)),r=90+90*k;Bitmap m=ex[(int)(k*3)];float h=r*m.getHeight()/m.getWidth();pic(c,m,null,new RectF(q[0]-r,q[1]-h,q[0]+r,q[1]+h));}
   for(Shot s:shots){if(s.arrow){arrow(c,s);continue;}p.setColor(0x66c040ff);c.drawCircle(s.x,s.y,22,p);p.setColor(0xffffd0ff);c.drawCircle(s.x,s.y,10,p);}
   int fr=parryT>0||flashP>0?4:atkT>.18f?4:atkT>.09f?5:atkT>0?6:dashT>0?2:!ground?3:vx!=0?2+(int)(time*9)%2:(int)(time*2)%2;
   boolean run=ground&&vx!=0;float rot=fr==4?-10:fr==5?8:fr==6?14*Math.max(0,atkT/.09f):run?5:!ground?Math.max(-9,Math.min(12,vy*.012f)):0;
   float bob=run?(float)Math.abs(Math.sin(time*14))*6:0,sq=land>0?1-land:vx==0?1+.015f*(float)Math.sin(time*3):1;
   if(dashT>0||boostT>0)for(int i=2;i>0;i--){p.setAlpha(90-i*30);sprite(c,hero[fr],x-face*i*(dashT>0?45:18),y-bob,120,face<0,sq,rot);}p.setAlpha(255);
   if(state==12||state==5){Bitmap[] d=die[combat?1:0];Bitmap m=d[Math.min(d.length-1,(int)(dieT/1.3f*d.length))];sprite(c,m,x,y,125f*m.getHeight()/d[0].getHeight(),face<0,1,0);}
   else if(wallT>0&&!ground){boolean up=vy<0;c.save();c.translate(x+wallDir*22,y-45);c.rotate(-(up?78:52)*wallDir);sprite(c,hero[up?2+(int)(time*14)%2:7],0,0,up?115:95,wallDir<0,1,0);c.restore();
    p.setColor(0xccd0b8c8);for(int i=0;i<6;i++){float k=(time*3+i*.17f)%1;c.drawCircle(x+wallDir*(20-k*(10+i*4)),y-(up?-k*60:20+k*70),5*(1-k)+1,p);}}
   else if(whipT>0){sprite(c,hero[4],x,y,135,face<0,1,0);int fi=Math.min(6,(int)((.45f-whipT)/.45f*7));float[][] o={{80,82},{85,125},{98,172},{133,102},{112,150},{105,115},{62,75}};Bitmap m=wh[fi];
    c.save();c.translate(x+face*34,y-72);c.scale(face,1);pic(c,m,null,new RectF(-o[fi][0],-o[fi][1],m.getWidth()-o[fi][0],m.getHeight()-o[fi][1]));c.restore();}
   else if(throwT>0)sprite(c,hero[throwT>.12f?4:6],x,y,throwT>.12f?135:120,face<0,1,0);
   else if(inv<=0||(int)(time*16)%2==0||dashT>0)sprite(c,hero[fr],x+(fr==5?face*25:0),y-bob,fr==4?135:120,face<0,sq,rot);
   if(parryT>0||flashP>0){float g=flashP>0?(.3f-flashP)*400:0;p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(10);p.setColor(0xee80e0ff);c.drawArc(new RectF(x+face*20-55-g,y-120-g,x+face*20+55+g,y-10+g),face>0?-75:105,150,false,p);
    if(flashP>0){p.setStrokeWidth(5);p.setColor(0xffffe080);for(int i=0;i<10;i++){double a=i*.628;float cx=x+face*55,cy=y-65;c.drawLine(cx+(float)Math.cos(a)*g*.4f,cy+(float)Math.sin(a)*g*.4f,cx+(float)Math.cos(a)*(g+20),cy+(float)Math.sin(a)*(g+20),p);}}p.setStyle(Paint.Style.FILL);}
   for(Shot q:shots)if(q.vx==0&&q.y<450){p.setColor(0x44ff3050);c.drawRect(q.x-22,590,q.x+22,600,p);}
   c.restore();
   p.setColor(0xff1a0c14);c.drawRoundRect(new RectF(30,28,344,64),10,10,p);p.setColor(hp>2?0xffc02848:0xffff5030);if(hp>0)c.drawRoundRect(new RectF(36,34,36+302*hp/(5f+hpLv),58),7,7,p);p.setColor(0x55ffffff);if(hp>0)c.drawRect(40,37,32+302*hp/(5f+hpLv),43,p);
   text(c,""+(hpLv+dmLv),374,58,34,0xff80e0ff);text(c,"Region "+(level+1)+"-"+(stage%3+1)+"   Lives "+lives,640,40,28,0xffd8c0e8);if(msgT>0)text(c,msg,640,180,44,0xffffd070);button(c,"II",1220,55,80,true);
   if(arena&&boss.hp>0){text(c,BOSS[level],640,90,30,0xfff0d0e0);p.setColor(0xff30101c);c.drawRect(340,105,940,119,p);p.setColor(0xffd02848);c.drawRect(340,105,340+600f*boss.hp/boss.max,119,p);}
   if(prologue){String t=cine<7?CINE[Math.min(4,(int)(cine/1.4f))]:INTRO[Math.min(4,(int)(x/740))];int cut=t.indexOf(' ',t.length()/2);p.setColor(0xcc000000);c.drawRect(0,120,1280,260,p);text(c,t.substring(0,cut),640,175,32,0xfff0e0ff);text(c,t.substring(cut+1),640,225,32,0xfff0e0ff);button(c,"Skip",1060,55,160,true);}
   
   if(state==3)drawPads(c);
   else if(state==12){}
   else if(state==8){boolean me=line%2==1;p.setColor(0x88000000);c.drawRect(full,p);p.setColor(0xee140a1e);c.drawRoundRect(new RectF(80,480,1200,690),20,20,p);
    sprite(c,me?hero[0]:bb[level],me?220:1060,480,300,!me,1,0);text(c,me?"Kael":BOSS[level],640,535,34,0xffd05080);text(c,TALK[level][line],640,610,32,0xfff0e0ff);text(c,"tap to continue",1080,672,22,0xff887799);}
   else{p.setColor(0xbb000000);c.drawRect(full,p);
    if(state==6&&stage==29)ending(c);
    text(c,state==4?"PAUSED":state==5?(lives>0?"YOU DIED":"NO LIVES LEFT"):stage==29?"THE VEIL IS BROKEN":stage%3!=2?"STAGE CLEAR":"BOSS SLAIN",640,220,72,state==5?0xffc02040:0xffe8d0ff);
    button(c,state==4?"Resume":state==5?(arena&&lives>0?"Retry Boss":"Restart Level"):stage==29?"Level Select":"Next Level",640,380,320,true);button(c,"Main Menu",640,490,320,true);if(state==4)button(c,"Button Layout",640,600,320,true);}}
  float ease(float k){k=Math.max(0,Math.min(1,k));return k*k*(3-2*k);}
  void flameSmall(Canvas c,float a,float b){p.setColor(0xddffa030);c.drawCircle(a,b-6,7+(float)Math.sin(time*20+a)*2,p);p.setColor(0xfffff0a0);c.drawCircle(a,b-5,3,p);}
  void bomb(Canvas c,float a,float b,float r){Bitmap m=bm[(int)(time*12)%4];float h=r*4,w=h*m.getWidth()/m.getHeight();pic(c,m,null,new RectF(a-w/2,b-h*.65f,a+w/2,b+h*.35f));}
  void flame(Canvas c,float a,float h){for(int i=0;i<36;i++){float k=(time*2.2f+i*.137f)%1,w=(1-k)*26+4;p.setColor(k<.25f?0xccfff0a0:k<.6f?0xaaff8a20:0x66c02010);c.drawCircle(a+(float)Math.sin(i*7+time*9)*18*k,596-k*h,w*Math.min(1,h/100),p);}}
  void tri(Canvas c,float a,float b,float dx,float dy,float r){Path q=new Path();q.moveTo(a+dx*r,b+dy*r);q.lineTo(a-dx*r*.6f+dy*r,b-dy*r*.6f+dx*r);q.lineTo(a-dx*r*.6f-dy*r,b-dy*r*.6f-dx*r);q.close();c.drawPath(q,p);}
  void scene(Canvas c){Bitmap[] li={lira};
   if(cine>=7)return;
   float t=cine,gone=ease((t-4.6f)/2.4f),vx0=950-330*ease((t-1.2f)/1.6f),a=vx0+gone*800,b=600-gone*620;
   if(t>.5f&&t<2.4f){p.setColor(0xaa8020c0);float r=ease((t-.5f)/.6f)*(1-ease((t-1.9f)/.5f));c.drawOval(new RectF(950-80*r,600-320*r,950+80*r,600),p);}
   float lx=t<3.6f?480-40*ease((t-3f)/.3f):440+(a-90-440)*ease((t-3.6f)/.8f),ly=t<3.6f?600:600-90*ease((t-3.6f)/.8f)-gone*620;
   int al=(int)(255*(1-ease((t-6.4f)/.6f)));
   if(t>1){p.setAlpha(al);Bitmap v=anim[11][0][0];
    sprite(c,v,a-(t>2.8f&&t<3.6f?90*(float)Math.sin((t-2.8f)*3.9f):0),b-(float)Math.sin(time*5)*6,330,true,1,t>2.8f&&t<3.6f?-12:gone*-14);p.setAlpha(255);}
   p.setAlpha(al);sprite(c,li[0],lx,ly,150,false,1,t>3&&t<3.6f?-14:-70*ease((t-3.6f)/.8f));p.setAlpha(255);
   if(t>2.9f&&t<3.4f){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(26*(3.4f-t)*2);p.setColor(0xeeff3050);c.drawArc(new RectF(400,350,660,610),100+(t-2.9f)*300,120,false,p);p.setStyle(Paint.Style.FILL);}}
  void room(int kind,float px,float w){if(kind==0)return;
   if(kind==3){float[][] l={{260,470},{470,350},{700,350}};for(float[] q:l){Plat g=new Plat(0,px+q[0],140);g.top=q[1];g.bottom=q[1]+26;floor.add(g);}
    packs.add(new float[]{px+770,300});return;}
   for(Iterator<float[]> it=traps.iterator();it.hasNext();){float[] t=it.next();if(t[1]>px&&t[1]<px+w)it.remove();}
   if(kind==1){walls.add(new RectF(px+260,500,px+440,600));walls.add(new RectF(px+440,390,px+720,600));walls.add(new RectF(px+720,500,px+860,600));
    traps.add(new float[]{4,px+580,1,1});traps.add(new float[]{10,px+970,0,1});}
   else{floor.remove(floor.size()-1);floor.add(new RectF(px,600,px+200,900));floor.add(new RectF(px+900,600,px+w,900));
    walls.add(new RectF(px+320,560,px+420,900));walls.add(new RectF(px+530,500,px+630,900));walls.add(new RectF(px+740,560,px+840,900));
    traps.add(new float[]{level%2==0?4:7,px+580,0,level%2==0?1:0});}}
  void sparks(Canvas c,float a,float b,float spread,int col,int n){p.setStyle(Paint.Style.FILL);p.setColor(col);for(int i=0;i<n;i++){float u=(endT*.6f+i*.137f)%1;double q=i*2.4;c.drawCircle(a+(float)Math.cos(q)*spread*u,b+(float)Math.sin(q)*spread*.5f*u-90*u,5*(1-u)+1,p);}}
  void ending(Canvas c){endT+=1/60f;float t=endT;pic(c,bg[9],null,new RectF(0,0,1280,720));
   float sun=ease((t-3)/4);if(t>3){p.setStyle(Paint.Style.FILL);p.setColor(0xffffe0a0);c.drawCircle(640,640-470*sun,30+50*sun,p);sparks(c,640,640-470*sun,420,0xffffd070,30);}
   p.setColor(0xff120816);c.drawRect(0,600,1280,720,p);
   if(t<4){float k=ease((t-1)/3),sx=(float)Math.sin(t*50)*6;c.save();c.clipRect(new RectF(0,0,1280,602));sprite(c,bb[9],640+sx,600+420*k,360,true,1-.2f*k,0);c.restore();sparks(c,640,480,360,0xffff3050,60);}
   if(t>5){float k=ease((t-5)/2);c.save();c.clipRect(new RectF(0,0,1280,606));sprite(c,lira,430,600+330*(1-k)+(float)Math.sin(t*2)*3,320,false,1,0);c.restore();sparks(c,430,420,160,0xffffe8b0,20);}
   if(t>8){float k=ease((t-8)/3),kx=1320-740*k;sprite(c,hero[k<1?(int)(t*6)%2:0],kx,600-(k<1?Math.abs((float)Math.sin(t*9))*8:0),230,true,1,0);}
   String line=t<4?"Vareth falls.":t<8?"The Veil breaks. Dawn returns to Eldmar.":t<11?"Lira: Kael...? Is that you?":t<14?"Kael: I'm here. Let's go home.":"THE END";
   text(c,line,640,120,t<14?38:64,0xffffffff);if(t>14)text(c,"tap to continue",640,680,24,0xffd8c0e8);}
  void disc(Canvas c,float a,float b,float r){c.save();c.rotate(time*430,a,b);pic(c,saw,null,new RectF(a-r,b-r,a+r,b+r));c.restore();}
  void hang(Canvas c,float a,float b,float u,float v){float len=(float)Math.hypot(u-a,v-b);c.save();c.translate(a,b);c.rotate((float)-Math.toDegrees(Math.atan2(u-a,v-b)));for(float k=0;k<len-20;k+=60)pic(c,chain,null,new RectF(-8,k,8,Math.min(k+64,len)));c.restore();pic(c,sawbase,null,new RectF(a-36,b-6,a+36,b+20));}
  void ground(Canvas c,RectF f,boolean ledge){float l=Math.max(f.left,cam-100),r=Math.min(f.right,cam+1380);if(l>=r)return;Bitmap m=ter[TERR[level]];int th=m.getHeight();float top=f.top-TSURF[TERR[level]],bot=ledge?f.top+46:Math.min(f.bottom,camY+740);
   c.save();c.clipRect(new RectF(f.left,top,f.right,bot));
   if(bot>top+th){p.setColor(TFILL[TERR[level]]);c.drawRect(f.left,top+th-2,f.right,bot,p);}
   for(float u=(float)Math.floor(l/768)*768;u<r;u+=768)pic(c,m,null,new RectF(u,top,u+769,top+th));
   c.restore();}
  void wallDraw(Canvas c,RectF f){float l=Math.max(f.left,cam-100),r=Math.min(f.right,cam+1380),bot=Math.min(f.bottom,camY+740);if(l>=r)return;Bitmap m=ter[TERR[level]];int th=m.getHeight(),from=TSURF[TERR[level]]+14;float seg=th-from-4;
   c.save();c.clipRect(new RectF(f.left,f.top,f.right,bot));p.setColor(TFILL[TERR[level]]);c.drawRect(f.left,f.top,f.right,bot,p);
   for(float v=f.top;v<bot;v+=seg)if(v+seg>camY)for(float u=(float)Math.floor(l/768)*768;u<r;u+=768)pic(c,m,new Rect(0,from,768,th-4),new RectF(u,v,u+769,v+seg+1));
   c.restore();ground(c,new RectF(f.left,f.top,f.right,Math.min(f.bottom,f.top+40)),true);
   }
  void ghost(Canvas c,float a,int col){float b=520+(float)Math.sin(time*2)*10;p.setColor(col);c.drawCircle(a,b-60,24,p);Path q=new Path();q.moveTo(a-20,b-40);q.lineTo(a+20,b-40);q.lineTo(a+45,b+70);for(int i=2;i>=-2;i--)q.lineTo(a+i*20,b+55+(float)Math.sin(time*6+i)*12);c.drawPath(q,p);}
  void monster(Canvas c,Foe f){int t=f.kind-30;Bitmap m;
   if(f.mode==1)m=ma[t][0];else if(f.mode==2)m=ma[t][f.t<.14f?1:2];else if(f.mode==3)m=ma[t][2];else m=mw[t][(int)(time*(t==5?10:7))%3];
   float air=f.air+(t==5?55+(float)Math.sin(time*5+f.x*.01f)*14:0),dh=f.h*m.getHeight()/mw[t][0].getHeight();
   if(f.flash>.1f)p.setColorFilter(new LightingColorFilter(0xffffff,0x888888));else if(f.mode==1)p.setColorFilter(new LightingColorFilter(0xffffff,0x380000));
   sprite(c,m,f.x,f.y-air,dh,f.vx<0,1,0);p.setColorFilter(null);
   if(f.mode==1)text(c,"!",f.x,f.y-air-f.h-10,44,0xffffc040);
   if(f.hp<f.max){p.setColor(0xff30101c);c.drawRect(f.x-30,f.y-air-f.h-8,f.x+30,f.y-air-f.h-2,p);p.setColor(0xffd02848);c.drawRect(f.x-30,f.y-air-f.h-8,f.x-30+60f*Math.max(0,f.hp)/f.max,f.y-air-f.h-2,p);}}
  void soldier(Canvas c,Foe f){int t=f.kind==6?19:f.kind-7;int a=0;float k=time*5;
   if(f.flash>.1f){a=3;k=(.3f-f.flash)*10;}
   else if(f.mode==0){a=f.seen&&Math.abs(f.x-x)<=f.w*.5f+66?0:1;k=time*(a==1?9:5);}
   else if(anim[t][5].length>0&&(f.move==1||f.move==4||f.move==2)){a=5;k=f.mode==1?0:f.t*7;}
   else{a=2;int n=anim[t][2].length;k=f.mode==1?0:f.mode==2?1+f.t/.14f:n-1;k=Math.min(k,n-1);}
   Bitmap[] l=anim[t][a].length>0?anim[t][a]:anim[t][0];int i=a==2||a==5||a==3?Math.min(l.length-1,Math.max(0,(int)k)):(int)k%l.length;
   if(f.mode==1)p.setColorFilter(new LightingColorFilter(0xffffff,0x380000));
   float e=ease(f.t/(f.mode==1?.45f:.16f)),rot=f.mode==1?-10*e:f.mode==2?-10+22*e:f.mode==3?12*(1-ease(f.t/.4f)):a==1?4:0,sq=f.mode==1?1-.08f*e:1+.025f*(float)Math.sin(time*5+f.x*.02f),lunge=f.mode==2&&f.move==0?f.vx*55*(float)Math.sin(Math.min(1,f.t/.3f)*3.14f):0;
   float dh=f.h*Math.min(1.4f,l[i].getHeight()/(float)anim[t][0][0].getHeight());
   if(f.mode==2){p.setAlpha(70);sprite(c,l[i],f.x+lunge-f.vx*40,f.y-f.air,dh,f.vx<0,sq,rot);p.setAlpha(255);}
   sprite(c,l[i],f.x+lunge,f.y-f.air,dh,f.vx<0,sq,rot);p.setColorFilter(null);
   if(f.mode==1)text(c,f.move==4?"!!":"!",f.x,f.y-f.air-f.h-10,48,f.move==4?0xffff2040:0xffffc040);}
  void critter(Canvas c,Foe f){float a=f.x,b=f.y-f.air-55,w=(float)Math.sin(time*11+f.x*.01f);int col=f.flash>.18f?0xffffffff:f.mode==1?0xff801830:0xff24102e;p.setColor(col);
   if(f.kind==4){for(int d=-1;d<=1;d+=2){Path q=new Path();q.moveTo(a,b);q.lineTo(a+d*75,b-30-w*35);q.lineTo(a+d*55,b+10);q.lineTo(a+d*28,b+2);c.drawPath(q,p);}c.drawCircle(a,b,24,p);}
   else if(f.kind==5)ghost(c,a,col);
   else{p.setStrokeWidth(7);for(int i=-3;i<=3;i++)if(i!=0){c.drawLine(a,b+15,a+i*22,b-8+w*i*3,p);c.drawLine(a+i*22,b-8+w*i*3,a+i*28,f.y,p);}c.drawOval(new RectF(a-45,b-12,a+45,b+38),p);}
   p.setColor(0xffff3050);float e=f.kind==5?465+(float)Math.sin(time*2)*10:b-2;c.drawCircle(a-9,e,5,p);c.drawCircle(a+9,e,5,p);
   if(f.mode==1)text(c,f.move==4?"!!":"!",a,b-70,48,f.move==4?0xffff2040:0xffffc040);}
  void poly(Canvas c,float a,float b,float u,float... v){Path q=new Path();q.moveTo(a+v[0]*u,b+v[1]*u);for(int i=2;i<v.length;i+=2)q.lineTo(a+v[i]*u,b+v[i+1]*u);q.close();c.drawPath(q,p);}
  void drawPads(Canvas c){boolean[] on={L,R,D,A,J,P,B,K,Wp,H};if(fade<1)c.saveLayerAlpha(0,0,1280,720,(int)(255*fade),Canvas.ALL_SAVE_FLAG);
   if(joy){float a=(pad[0][0]+pad[1][0])/2,b=(pad[0][1]+pad[1][1])/2,r=105*sz;p.setColor(0x88200c2a);c.drawCircle(a,b,r,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);p.setColor(0xffa08060);c.drawCircle(a,b,r,p);p.setStyle(Paint.Style.FILL);
    float k=a+Math.max(-r*.6f,Math.min(r*.6f,L||R?stickDx:0));p.setShader(new RadialGradient(k-10,b-14,r*.6f,0xffa03060,0xff200818,Shader.TileMode.CLAMP));c.drawCircle(k,b,r*.48f,p);p.setShader(null);}
   for(int i=joy?2:0;i<10;i++){if(i==8&&!whip)continue;float a=pad[i][0],b=pad[i][1],r=66*sz,u=r*.55f;
    p.setColor(0xaa000000);c.drawCircle(a,b+9,r,p);if(on[i])b+=6;
    p.setShader(new RadialGradient(a,b,r,0xee501030,0xee0c0612,Shader.TileMode.CLAMP));c.drawCircle(a,b,r,p);p.setShader(null);
    p.setColor(0xffa08060);for(int k=0;k<8;k++){c.save();c.rotate(k*45,a,b);poly(c,a,b,r,-.1f,-.95f,0,-1.18f,.1f,-.95f,0,-.86f);c.restore();}
    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawCircle(a,b,r-4,p);p.setStyle(Paint.Style.FILL);p.setColor(0xfff0e4d8);
    if(i<2){float d=i==0?-1:1;poly(c,a,b,u*d,.9f,0,-.3f,-.7f,0,0,-.3f,.7f);}
    else if(i==2){for(int k=0;k<3;k++)poly(c,a+(k-1)*u*.5f,b,u,.4f,0,-.3f,-.7f,0,0,-.3f,.7f);}
    else if(i==3){poly(c,a,b,u,-.7f,.55f,.1f,-.1f,.9f,-.9f,.55f,.05f,-.5f,.75f);poly(c,a,b,u,-.85f,.2f,-.25f,.8f,-.45f,.9f,-.95f,.4f);}
    else if(i==4){for(int d=-1;d<=1;d+=2)poly(c,a,b,u,0,.5f,d*.95f,-.8f,d*.7f,-.1f,d*.85f,.05f,d*.45f,.15f,d*.55f,.45f);}
    else if(i==5){poly(c,a,b,u,-.75f,-.75f,0,-.5f,.75f,-.75f,.6f,.3f,0,.95f,-.6f,.3f);p.setColor(0xffc02040);poly(c,a,b,u,0,-.3f,.25f,.1f,0,.5f,-.25f,.1f);}
    else if(i==7){pic(c,kicon,null,new RectF(a-u,b-u,a+u,b+u));text(c,""+knives,a+r*.65f,b+r*.7f,30*sz,0xffffd070);}
    else if(i==8)pic(c,wicon,null,new RectF(a-u,b-u,a+u,b+u));
    else if(i==9){float pw=u*1.7f*potPic.getWidth()/potPic.getHeight();pic(c,potPic,null,new RectF(a-pw/2,b-u*.85f,a+pw/2,b+u*.85f));text(c,potN+"/3",a+r*.7f,b+r*.8f,26,0xffffffff);}
    else{c.drawCircle(a,b-4,u*.6f,p);c.drawRect(a-u*.35f,b+u*.25f,a+u*.35f,b+u*.7f,p);p.setColor(0xff200818);c.drawCircle(a-u*.23f,b,u*.17f,p);c.drawCircle(a+u*.23f,b,u*.17f,p);text(c,""+ammo,a+r*.65f,b+r*.7f,30*sz,0xffffd070);}
    float cd=i==2?dashCd/.7f:i==5?(brk>0?1:stance/100):i==3?boostT/10:i==7&&knives==0?knifeT/10:i==8?whipCd/.8f:0;
    if(cd>0){p.setColor(i==3?0x88ffb020:brk>0&&i==5?0xaaff2030:0x99000000);c.drawArc(new RectF(a-r,b-r,a+r,b+r),-90,360*Math.min(1,cd),true,p);}
    if(i==3&&boostT>0)text(c,""+(int)Math.ceil(boostT),a,b+14,40*sz,0xffffffff);if(i==7&&knives==0)text(c,""+(int)Math.ceil(knifeT),a,b+14,40*sz,0xffffffff);}
   if(fade<1)c.restore();}

  boolean in(float a,float b,float cx,float cy,float w){return Math.abs(a-cx)<w/2&&Math.abs(b-cy)<42;}
  public boolean onTouchEvent(MotionEvent e){int act=e.getActionMasked(),idx=e.getActionIndex();
   boolean down=act==MotionEvent.ACTION_DOWN||act==MotionEvent.ACTION_POINTER_DOWN;
   float a=(e.getX(idx)-ox)/scale,b=(e.getY(idx)-oy)/scale;
   if(state==3){
    if(down&&in(a,b,1220,55,100)){pause();return true;}
    if(down&&prologue&&in(a,b,1060,55,160)){build(0);return true;}
    boolean[] k=new boolean[10];
    if(act!=MotionEvent.ACTION_UP&&act!=MotionEvent.ACTION_CANCEL)for(int i=0;i<e.getPointerCount();i++){
     if(act==MotionEvent.ACTION_POINTER_UP&&i==idx)continue;
     float u=(e.getX(i)-ox)/scale,v=(e.getY(i)-oy)/scale,best=80*sz;int hit=-1;
     for(int j=0;j<10;j++){if(j==8&&!whip)continue;float d=(float)Math.hypot(u-pad[j][0],v-pad[j][1]);if(d<best){best=d;hit=j;}}
     if(joy&&hit<2){float cx=(pad[0][0]+pad[1][0])/2,cy=(pad[0][1]+pad[1][1])/2;if(Math.hypot(u-cx,v-cy)<200*sz){stickDx=u-cx;k[0]=stickDx<-22;k[1]=stickDx>22;}}
     else if(hit>=0)k[hit]=true;}
    L=k[0];R=k[1];D=k[2];A=k[3];J=k[4];P=k[5];B=k[6];K=k[7];Wp=k[8];H=k[9];return true;}
   if(state==11){if(down){for(int i=0;i<3;i++)if(sel*3+i<=unlocked&&in(a,b,400+i*240,340,210)){build(sel*3+i);return true;}if(in(a,b,640,620,220))state=1;}return true;}
   if(state==10){if(down){if(in(a,b,640,320,520)&&hpLv<5&&souls>=15*(hpLv+1))souls-=15*++hpLv;else if(in(a,b,640,430,520)&&dmLv<5&&souls>=15*(dmLv+1))souls-=15*++dmLv;else if(in(a,b,640,540,520)&&!whip&&souls>=100){souls-=100;whip=true;save.edit().putBoolean("whip",true).apply();}else if(in(a,b,640,650,220))state=0;save.edit().putInt("souls",souls).putInt("hp",hpLv).putInt("dm",dmLv).apply();}return true;}
   if(state==9){if(down){if(in(a,b,1150,60,180)||++line>=INTRO.length)state=3;}return true;}
   if(state==8){if(down&&++line>=TALK[level].length)state=3;return true;}
   if(state==7){
    if(down){drag=-1;
     if(in(a,b,420,230,260))sz=sz>1.25f?.8f:sz+.2f;
     else if(in(a,b,700,230,220)){sz=1;for(int i=0;i<10;i++){pad[i][0]=DEF[i][0];pad[i][1]=DEF[i][1];}}
     else if(in(a,b,940,230,200))state=back;
     else if(in(a,b,160,230,240)){fade=fade<.4f?1:fade-.2f;save.edit().putFloat("fade",fade).apply();}
     else if(in(a,b,640,330,420)){joy=!joy;save.edit().putBoolean("joy",joy).apply();}
     else for(int i=0;i<10;i++)if((!joy||i>1)&&(i!=8||whip)&&Math.hypot(a-pad[i][0],b-pad[i][1])<68*sz)drag=i;
     if(joy&&Math.hypot(a-(pad[0][0]+pad[1][0])/2,b-(pad[0][1]+pad[1][1])/2)<105*sz)drag=99;}
    else if(act==MotionEvent.ACTION_MOVE&&drag==99){float u=Math.max(140,Math.min(1140,(e.getX()-ox)/scale)),v=Math.max(420,Math.min(610,(e.getY()-oy)/scale));pad[0][0]=u-80;pad[1][0]=u+80;pad[0][1]=pad[1][1]=v;}
    else if(act==MotionEvent.ACTION_MOVE&&drag>=0){pad[drag][0]=Math.max(60,Math.min(1220,(e.getX()-ox)/scale));pad[drag][1]=Math.max(150,Math.min(660,(e.getY()-oy)/scale));}
    SharedPreferences.Editor ed=save.edit().putFloat("sz",sz);for(int i=0;i<10;i++)ed.putFloat("x"+i,pad[i][0]).putFloat("y"+i,pad[i][1]);ed.apply();return true;}
   if(!down||state==12)return true;
   if(state==0){if(in(a,b,1050,305,300))state=10;else if(in(a,b,1050,390,300))build(unlocked);else if(in(a,b,1050,475,300))state=1;else if(in(a,b,1050,560,300)){back=0;state=7;}else if(in(a,b,1050,645,300))state=2;}
   else if(state==1){for(int i=0;i<10;i++)if(i*3<=unlocked&&in(a,b,160+i%5*240,280+i/5*150,210)){sel=i;state=11;return true;}if(state==1&&in(a,b,640,620,220))state=0;}
   else if(state==2){if(in(a,b,640,620,220))state=0;}
   else{if(in(a,b,640,380,320)){if(state==4)state=3;else if(state==5)retry();else if(stage==29)state=1;else build(stage+1);L=R=J=A=D=P=B=K=Wp=false;}
    else if(in(a,b,640,490,320))state=0;else if(state==4&&in(a,b,640,600,320)){back=4;state=7;}}
   return true;}
 }
}
