import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;
import javax.imageio.ImageIO;

// Original panorama for the book opening, drawn at build-asset time.
class Paesaggio {
    static Random r=new Random(14);
    static BufferedImage art=new BufferedImage(1600,416,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=art.createGraphics();
    static Color c(String hex){return Color.decode("#"+hex);}
    static double rand(){return r.nextDouble();}
    static double[] hills(String color,double rough,int... y){
        double[] a=new double[1600]; double drift=0;
        Path2D p=new Path2D.Double();p.moveTo(0,420);
        for(int x=0;x<1600;x++){
            double t=x*(y.length-1)/1600.0;
            int k=(int)t;
            drift=.965*drift+(rand()-.5)*rough;
            a[x]=y[k]+(y[k+1]-y[k])*(t-k)+drift;
            p.lineTo(x,a[x]);
        }
        p.lineTo(1600,420);p.closePath();
        g.setColor(c(color));g.fill(p);return a;
    }
    static void tree(double x,double y,double h,String col){
        g.setColor(c(col));g.fill(new Rectangle2D.Double(x-h*.017,y-h*.72,h*.034,h*.75));
        for(int i=0;i<220;i++){
            double t=rand(),width=h*.098*Math.sin(Math.pow(t,.68)*Math.PI);
            double b=h*(.011+rand()*.028);
            g.fill(new Ellipse2D.Double(x+width*(rand()-.5)*1.6-b,y-h+h*.93*t-b,b*2,b*2));
        }
    }
    static void brush(double[] a,String col,int x1,int x2,int count,int size){
        g.setColor(c(col));
        for(int i=0;i<count;i++){
            int x=x1+r.nextInt(x2-x1);double b=rand()*size;
            g.fill(new Ellipse2D.Double(x-b,a[x]-b*rand(),b*2,b*1.6));
        }
    }
    static void bird(int x,int y,int w){
        g.setColor(c("6C6151"));g.setStroke(new BasicStroke(w*.072f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(new CubicCurve2D.Double(x-w*.5,y-w*.15,x-w*.26,y-w*.16,x-w*.12,y-w*.12,x,y));
        g.draw(new CubicCurve2D.Double(x,y,x+w*.14,y-w*.19,x+w*.27,y-w*.27,x+w*.48,y-w*.25));
    }
    public static void main(String[] args)throws Exception{
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        g.setPaint(new GradientPaint(0,0,new Color(255,230,174,0),0,264,c("FBE5B7")));g.fillRect(0,0,1600,416);
        g.setColor(c("EFB95F"));g.fillOval(701,88,198,198);
        g.setColor(new Color(255,244,215,155));
        for(int j=0;j<20;j++){int x=r.nextInt(1600);int y=110+r.nextInt(96);g.fillOval(x-210,y,100+r.nextInt(260),2+r.nextInt(6));}
        bird(1020,87,46);bird(1090,52,31);bird(1130,96,23);bird(499,126,29);bird(543,96,21);
        hills("EBD0A2",3,115,142,151,119,164,186,203,177,200,170,151,164,125,120,99);
        hills("D9BA8A",2.3,136,157,184,199,176,213,225,199,181,189,145,128);
        hills("B9B38C",2,151,162,183,224,241,222,239,211,197,174,157,166);
        hills("95A38A",1.3,193,188,216,231,256,247,233,200,207,166);
        // Stone houses and domes on the ridge.
        for(int j=0;j<36;j++){
            int x=1140+r.nextInt(260),y=202-(x-1140)/7+r.nextInt(32),w=14+r.nextInt(30);
            g.setColor(c("B38B58"));g.fillRect(x,y,w,66);
            g.setColor(c("F0D8A5"));g.fillRect(x,y,w*2/3,66);
            if(j%5==1)g.fillArc(x,y-w/3,w*2/3,w*2/3,0,180);
            g.setColor(c("8A744C"));g.fillRect(x+5,y+7,4,8);
        }
        for(int i=0;i<18;i++)tree(1090+rand()*376,240,40+rand()*60,"697D65");
        double[] a=hills("788F77",1.5,169,186,208,240,255,269,266,259,226,217,198,176);
        brush(a,"788F77",0,1600,420,9);
        hills("EAD49C",0.6,262,252,239,259,277,265,280,263,259,221);
        for(int x=0;x<900;x++){
            int u=r.nextInt(1600),v=266+r.nextInt(150);
            g.setColor(Math.abs(u-800)<rand()*160?c("FFF2BD"):c("CEBF90"));g.fillRect(u,v,8+r.nextInt(54),1);
        }
        a=hills("576F5B",2,152,188,216,248,283,318,322,347,314,285,255,236,227);
        brush(a,"576F5B",0,580,480,20);brush(a,"576F5B",1000,1600,420,17);
        hills("BFA05A",1,270,238,254,286,329,353,316,293,265,233);
        a=hills("394F45",2,194,225,276,310,343,374,396,350,312,301,238);
        for(int x:new int[]{50,144,192,292,364,1288,1380,1460,1524})tree(x,a[x]+4,(x==144||x==1460)?208:95+rand()*81,"364C40");
        brush(a,"394F45",0,1600,1000,17);
        brush(a,"465C43",0,585,480,23);brush(a,"465C43",1100,1600,470,21);
        a=hills("263F39",1,249,284,341,385,407,370,350,307,252);
        brush(a,"263F39",0,1600,1600,25);
        for(int j=0;j<880;j++){
            int x=r.nextInt(1600),y=(int)a[x]+r.nextInt(90);
            g.setColor(new Color(212,177,93,r.nextInt(170)));g.fillOval(x,y,2+r.nextInt(7),2+r.nextInt(5));
        }
        for(int x=0;x<1600;x++)for(int y=0;y<416;y++){
            int v=art.getRGB(x,y);
            int k=(int)(r.nextGaussian()*6);
            int out=v&0xff000000;
            for(int i=0;i<24;i+=8)out|=Math.min(255,Math.max(0,((v>>i)&255)+k))<<i;
            art.setRGB(x,y,out);
        }
        ImageIO.write(art,"png",new File("app/src/main/res/drawable-nodpi/colline.png"));
    }
}
