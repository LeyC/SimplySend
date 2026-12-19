package lan.nearbox;

import android.app.*;
import android.content.res.ColorStateList;
import android.graphics.*;
import android.graphics.drawable.*;
import android.os.Build;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;
import java.util.function.IntConsumer;

/** Shared, theme-aware surface for the app's dialogs. System dialogs keep the OS appearance. */
abstract class SheetHost extends Activity {
    int INK=0xff172742,GREY=0xff566883,card=Color.WHITE,back=0xfff2f6fd;
    static final int BLUE=0xff285be8,WHITE=Color.WHITE;
    boolean night;
    int accent(){return night?0xffa4c2ff:0xff2254d6;}
    int tint(){return night?0xff263e66:0xffe6eeff;}
    int soft(){return night?0xff142139:0xfff2f6fd;}
    int rule(){return night?0xff35435b:0xffe2e9f4;}
    int positive(){return night?0xff61e2bd:0xff06775e;}
    int goodBg(){return night?0xff153f3d:0xffdff7ed;}
    static final int STOP_NIGHT_BG=0xff58333e,STOP_NIGHT_TEXT=0xffffc1c2;
    int danger(){return night?0xffffa69f:0xffb93936;}
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    <T extends View>T add(LinearLayout parent,T v,int width,int height,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(width,height);lp.topMargin=dp(margin);
        parent.addView(v,lp);return v;
    }
    LinearLayout panel(LinearLayout parent,int top,int pad){
        LinearLayout l=add(parent,new LinearLayout(this),-1,-2,top);
        l.setOrientation(LinearLayout.VERTICAL);l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));return l;
    }
    LinearLayout pairRow(LinearLayout parent,int top){
        LinearLayout row=panel(parent,top,0);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);return row;
    }
    TextView label(LinearLayout parent,String s,int size,int color,int margin,boolean bold){
        TextView t=add(parent,new TextView(this),-1,-2,margin);
        t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setIncludeFontPadding(false);
        t.setLineSpacing(dp(3),1);if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);return t;
    }
    <T extends View>T stretch(T v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.leftMargin=dp(gap);v.setLayoutParams(p);return v;
    }
    void press(View v,int bg,int radius,View.OnClickListener listener){
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(night?0x35ffffff:0x21295be8),shape(bg,radius),shape(WHITE,radius)));
        v.setOnClickListener(listener);v.setFocusable(true);
    }
    TextView action(LinearLayout row,String name,int bg,int fg,View.OnClickListener click){
        TextView t=stretch(label(row,name,15,fg,0,true),row.getChildCount()>1?10:0);
        t.setGravity(Gravity.CENTER);t.setMinHeight(dp(49));t.setPadding(dp(8),dp(8),dp(8),dp(8));
        press(t,bg,15,click);return t;
    }
    ImageView glyph(LinearLayout row,int icon,int size,int padding,int fg,int bg){
        ImageView i=add(row,new ImageView(this),dp(size),dp(size),0);
        i.setImageResource(icon);i.setColorFilter(fg);i.setPadding(dp(padding),dp(padding),dp(padding),dp(padding));
        i.setBackground(shape(bg,Math.min(14,size/3)));i.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return i;
    }
    void divider(LinearLayout box){
        View v=add(box,new View(this),-1,Math.max(1,dp(1)),0);v.setBackgroundColor(rule());
    }
    LinearLayout strip(LinearLayout parent,int top){
        LinearLayout l=pairRow(parent,top);l.setMinimumHeight(dp(54));l.setPadding(dp(6),dp(9),dp(6),dp(9));return l;
    }
    void clipboard(String text){
        getSystemService(android.content.ClipboardManager.class).setPrimaryClip(android.content.ClipData.newPlainText(getString(R.string.app_name),text));
        if(Build.VERSION.SDK_INT<33)Toast.makeText(this,getString(R.string.msg_copied),Toast.LENGTH_SHORT).show();
    }
    private final ArrayList<Dialog> showing=new ArrayList<>();
    @Override protected void onDestroy(){
        for(Dialog d:new ArrayList<>(showing))d.dismiss();
        showing.clear();super.onDestroy();
    }
    final class Sheet {
        final Dialog dialog;
        final LinearLayout root,body,footer;
        final ScrollView scroll;
        Sheet(int title,int icon){this(getString(title),icon);}
        Sheet(String title,int icon){
            dialog=new Dialog(SheetHost.this,night?android.R.style.Theme_Material_Dialog_NoActionBar:android.R.style.Theme_Material_Light_Dialog_NoActionBar);
            dialog.setTitle(title);dialog.setCanceledOnTouchOutside(true);
            Window window=dialog.getWindow();
            window.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            window.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
            window.setDimAmount(night?.60f:.37f);
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE|WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN);
            root=new LinearLayout(SheetHost.this){
                @Override protected void onMeasure(int ws,int hs){
                    int limit=dp(getResources().getConfiguration().screenHeightDp);
                    limit-=Math.min(dp(64),limit/10);
                    if(MeasureSpec.getMode(hs)!=MeasureSpec.UNSPECIFIED)limit=Math.min(limit,MeasureSpec.getSize(hs));
                    super.onMeasure(ws,MeasureSpec.makeMeasureSpec(Math.max(1,limit),MeasureSpec.AT_MOST));
                }
            };
            root.setOrientation(LinearLayout.VERTICAL);root.setBackground(shape(back,26));root.setClipToOutline(true);
            root.setPadding(dp(16),0,dp(16),0);
            LinearLayout head=pairRow(root,0);head.setPadding(0,dp(15),0,dp(11));
            boolean warning=icon==R.drawable.ui_warning;
            glyph(head,icon,42,10,warning?danger():accent(),warning?(night?0xff522e38:0xffffe8e7):tint());
            TextView heading=stretch(label(head,title,20,INK,0,true),11);
            if(Build.VERSION.SDK_INT>=28)heading.setAccessibilityHeading(true);
            ImageView x=glyph(head,R.drawable.ui_close,48,13,GREY,Color.TRANSPARENT);
            x.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);x.setContentDescription(getString(R.string.msg_close));
            press(x,Color.TRANSPARENT,24,v->dialog.dismiss());
            scroll=new ScrollView(SheetHost.this);scroll.setVerticalScrollBarEnabled(false);
            root.addView(scroll,new LinearLayout.LayoutParams(-1,-2,1));
            body=new LinearLayout(SheetHost.this);body.setOrientation(LinearLayout.VERTICAL);scroll.addView(body);
            body.setPadding(0,dp(3),0,dp(15));
            footer=pairRow(root,0);footer.setPadding(0,dp(5),0,dp(16));footer.setVisibility(View.GONE);
            dialog.setContentView(root);dialog.setOnDismissListener(d->showing.remove(dialog));
        }
        LinearLayout group(){
            LinearLayout group=panel(body,body.getChildCount()>0?12:0,0);
            group.setPadding(dp(12),dp(7),dp(12),dp(7));group.setBackground(shape(card,18));
            return group;
        }
        TextView hint(String msg){
            TextView t=label(body,msg,13,GREY,body.getChildCount()>0?10:0,false);
            t.setPadding(dp(5),0,dp(5),0);return t;
        }
        TextView note(String msg){
            TextView t=label(group(),msg,15,INK,0,false);
            t.setPadding(dp(4),dp(8),dp(4),dp(8));t.setLineSpacing(dp(5),1);return t;
        }
        void empty(String title,String hint,int icon){
            LinearLayout p=group();p.setGravity(Gravity.CENTER_HORIZONTAL);p.setPadding(dp(14),dp(26),dp(14),dp(26));
            glyph(p,icon,54,13,accent(),tint());
            label(p,title,16,INK,13,true).setGravity(Gravity.CENTER);
            if(hint!=null)label(p,hint,14,GREY,6,false).setGravity(Gravity.CENTER);
        }
        void cancel(int text){
            footer.setVisibility(View.VISIBLE);action(footer,getString(text),card,INK,v->dismiss());
        }
        void submit(int text,boolean danger,Runnable fn){
            footer.setVisibility(View.VISIBLE);
            boolean dimStop=night&&text==R.string.msg_stop_sharing;
            action(footer,getString(text),dimStop?STOP_NIGHT_BG:danger?0xffbd3e3d:BLUE,dimStop?STOP_NIGHT_TEXT:WHITE,v->fn.run());
        }
        void show(){
            if(isFinishing()||isDestroyed())return;
            dialog.show();showing.add(dialog);
            int width=dp(getResources().getConfiguration().screenWidthDp);
            dialog.getWindow().setLayout(Math.min(dp(536),width-Math.min(dp(32),width/12)),-2);
        }
        void dismiss(){dialog.dismiss();}
    }
    void confirm(int title,String message,int cancel,int accept,boolean danger,Runnable yes){
        Sheet s=new Sheet(title,danger?R.drawable.ui_warning:R.drawable.ui_shield);
        s.note(message);s.cancel(cancel);
        s.submit(accept,danger,()->{s.dismiss();yes.run();});s.show();
    }
    void pick(int title,int icon,String[] options,int selected,IntConsumer listener){
        Sheet sheet=new Sheet(title,icon);LinearLayout box=sheet.group();
        for(int i=0;i<options.length;i++){
            final int choice=i;boolean on=i==selected;
            LinearLayout row=strip(box,i==0?0:4);row.setPadding(dp(12),dp(10),dp(10),dp(10));
            TextView text=stretch(label(row,options[i],16,on?accent():INK,0,on),0);
            text.setSelected(on);row.setSelected(on);
            if(on)glyph(row,R.drawable.ui_check,26,3,accent(),Color.TRANSPARENT);
            row.setContentDescription(options[i]+(on?"  "+getString(R.string.ui_current):""));
            press(row,on?tint():Color.TRANSPARENT,13,v->{sheet.dismiss();listener.accept(choice);});
        }
        sheet.show();
    }
    final class Choice {
        int index;
        Choice(LinearLayout parent,int title,String[] labels,int current){
            index=current;
            LinearLayout row=strip(parent,0);LinearLayout col=stretch(panel(row,0,0),0);
            label(col,getString(title),15,INK,0,true);
            TextView value=label(col,labels[index],14,accent(),5,false);
            glyph(row,R.drawable.ui_next,26,3,GREY,Color.TRANSPARENT);
            press(row,Color.TRANSPARENT,11,v->pick(title,R.drawable.ui_sliders,labels,index,i->{index=i;value.setText(labels[i]);}));
        }
    }
    private StateListDrawable switchPart(boolean thumb){
        StateListDrawable list=new StateListDrawable();
        for(boolean checked:new boolean[]{true,false}){
            int rail=checked?(night?0xff537dee:BLUE):(night?0xff576983:0xffa3b1c5);
            GradientDrawable part=shape(thumb?WHITE:rail,14);
            part.setSize(dp(thumb?25:50),dp(25));
            if(thumb)part.setStroke(dp(3),rail);
            list.addState(new int[]{checked?android.R.attr.state_checked:-android.R.attr.state_checked},part);
        }
        return list;
    }
    Switch toggle(LinearLayout group,String name,boolean initial){
        Switch control=add(group,new Switch(this),-1,-2,0);
        control.setText(name);control.setTextColor(INK);control.setTextSize(15);
        control.setSwitchPadding(dp(12));control.setMinHeight(dp(55));control.setPadding(dp(6),dp(7),dp(6),dp(7));
        control.setShowText(false);control.setSplitTrack(false);
        control.setTrackTintList(null);control.setThumbTintList(null);
        control.setTrackDrawable(switchPart(false));control.setThumbDrawable(switchPart(true));
        control.setSwitchMinWidth(dp(50));
        control.setChecked(initial);
        control.refreshDrawableState();
        control.jumpDrawablesToCurrentState();
        return control;
    }
    EditText input(LinearLayout box,int title,String hint,String value){
        TextView caption=label(box,getString(title),13,GREY,9,true);
        caption.setPadding(dp(4),0,0,0);
        EditText field=add(box,new EditText(this),-1,-2,6);field.setSingleLine(true);field.setTextSize(16);
        field.setTextColor(INK);field.setHintTextColor(GREY);field.setHint(hint);field.setText(value);
        field.setMinHeight(dp(48));field.setPadding(dp(12),dp(9),dp(12),dp(9));
        field.setId(View.generateViewId());caption.setLabelFor(field.getId());
        TextView message=label(box,"",13,danger(),5,false);message.setVisibility(View.GONE);field.setTag(message);
        field.setBackground(shape(soft(),12));
        field.setOnFocusChangeListener((v,focused)->{
            GradientDrawable d=shape(soft(),12);
            if(focused)d.setStroke(dp(1),accent());field.setBackground(d);
        });
        field.addTextChangedListener(new android.text.TextWatcher(){
            public void afterTextChanged(android.text.Editable s){message.setVisibility(View.GONE);}
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
        });
        return field;
    }
    void invalid(EditText field,int error){
        TextView hint=(TextView)field.getTag();
        hint.setText(error);hint.setVisibility(View.VISIBLE);field.requestFocus();
        hint.announceForAccessibility(getString(error));
        hint.post(()->hint.requestRectangleOnScreen(new Rect(0,-field.getHeight(),hint.getWidth(),hint.getHeight()+dp(10)),false));
    }
}
