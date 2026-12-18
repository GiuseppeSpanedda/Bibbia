package it.giuseppe.bibbia;

import android.graphics.*;
import android.graphics.pdf.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import static it.giuseppe.bibbia.Surface.*;

final class Original {
    private final MainActivity a;
    private int page, request;
    private Surface.Panel panel;
    private ImageView image;
    private TextView counter;
    private HorizontalScrollView pan;
    private ScrollView scroll;
    private float scale=1;

    Original(MainActivity activity){a=activity;}
    void open(int number){
        page=number;
        panel=a.new Panel("Edizione originale");
        scroll=new ScrollView(a);pan=new HorizontalScrollView(a);image=new ImageView(a);
        image.setAdjustViewBounds(true);
        pan.addView(image);scroll.addView(pan);a.add(panel.root,scroll,ALL,0,1);
        LinearLayout bar=a.box(false);a.pad(bar,6,9);
        a.add(bar,a.button(R.drawable.ic_back,"Pagina precedente",a.green,()->change(-1)),48,48,0);
        counter=a.center("",15,a.ink,BOLD);a.add(bar,counter,0,WRAP,1);
        a.add(bar,a.button(R.drawable.ic_right,"Pagina successiva",a.green,()->change(1)),48,48,0);
        for(int sign:new int[]{-1,1}){
            a.space(bar,5);
            a.add(bar,a.chip(sign==-1?"−":"+",false,()->{
                scale=Math.max(1,Math.min(3,scale+sign*.5f));zoom();
            }),46,48,0);
        }
        a.put(panel.root,bar);panel.setOnDismissListener(d->request++);
        panel.show();scroll.post(()->change(0));
    }
    void zoom(){
        int width=(int)(scroll.getWidth()*scale);
        image.setLayoutParams(new FrameLayout.LayoutParams(width,(int)(width*1.415f)));
    }
    void change(int step){
        page=Math.min(1715,Math.max(1,page+step));
        int n=page,token=++request;
        counter.setText(n+" / 1715");image.setImageDrawable(null);
        scroll.scrollTo(0,0);pan.scrollTo(0,0);
        a.worker.execute(()->{
            File file=new File(a.getCacheDir(),"cei-2008.pdf");
            try {
                if(file.length()!=9571962){
                    try(InputStream in=a.getAssets().open("Bibbia_CEI_2008.pdf"); FileOutputStream out=new FileOutputStream(file)){
                        byte[] bytes=new byte[32768];
                        for(int k;(k=in.read(bytes))>0;)out.write(bytes,0,k);
                    }
                }
                try(PdfRenderer pdf=new PdfRenderer(ParcelFileDescriptor.open(file,ParcelFileDescriptor.MODE_READ_ONLY));
                    PdfRenderer.Page source=pdf.openPage(n-1)){
                    Bitmap bitmap=Bitmap.createBitmap(1620,Math.round(1620f*source.getHeight()/source.getWidth()),Bitmap.Config.ARGB_8888);
                    bitmap.eraseColor(Color.WHITE);
                    source.render(bitmap,null,null,PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                    a.runOnUiThread(()->{
                        if(request==token&&panel.isShowing()){image.setImageBitmap(bitmap);zoom();}
                    });
                }
            }catch(Exception e){a.runOnUiThread(()->a.toast("Pagina non disponibile"));}
        });
    }
}
