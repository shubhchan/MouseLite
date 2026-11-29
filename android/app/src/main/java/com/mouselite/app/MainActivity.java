package com.mouselite.app;

import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.slider.Slider;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import java.util.*;

public class MainActivity extends AppCompatActivity {
    private Link link; private TextView status; private TextInputEditText code;
    private LinearLayout root, keyboard; private RemoteInput input; private Pad pad;
    private MaterialButton kbBtn, connectBtn, disconnectBtn;
    private final Set<Integer> modifiers=new HashSet<>(); private final Map<Integer,MaterialButton> modButtons=new HashMap<>();
    private float sensitivity=1.3f, scrollSpeed=1f; private boolean ready, autoReconnect; private String mode="Wireless ADB";
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private int color(int attr){return MaterialColors.getColor(root,attr);}
    private GradientDrawable pill(int fill, int stroke, int radiusDp){
        GradientDrawable d=new GradientDrawable();
        d.setColor(fill);
        if(stroke!=0) d.setStroke(dp(1),stroke);
        d.setCornerRadius(dp(radiusDp));
        return d;
    }
    private void updateStatusUi(String s, boolean r){
        ready=r;
        status.setText((r?"● ":"○ ")+s);
        status.setBackground(pill(
            color(r?com.google.android.material.R.attr.colorPrimaryContainer:com.google.android.material.R.attr.colorSurfaceContainerHigh),
            0, 50));
        status.setTextColor(color(r?com.google.android.material.R.attr.colorOnPrimaryContainer:com.google.android.material.R.attr.colorOnSurfaceVariant));
        if(pad!=null) pad.invalidate();
        if(!r) clearModifiers(false);
    }
    @Override public void onCreate(Bundle state){super.onCreate(state);DynamicColors.applyToActivityIfAvailable(this);androidx.core.view.WindowCompat.setDecorFitsSystemWindows(getWindow(),false);
        SharedPreferences prefs=getPreferences(0);
        mode=prefs.getString("last_mode","Wireless ADB");
        autoReconnect=prefs.getBoolean("auto_reconnect",false);
        root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(dp(16),dp(12),dp(16),dp(12));setContentView(root);
        ViewCompat.setOnApplyWindowInsetsListener(root,(v,in)->{androidx.core.graphics.Insets bars=in.getInsets(WindowInsetsCompat.Type.systemBars()|WindowInsetsCompat.Type.ime());v.setPadding(dp(16)+bars.left,dp(12)+bars.top,dp(16)+bars.right,dp(12)+bars.bottom);return in;});
        LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.HORIZONTAL);header.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2);hp.bottomMargin=dp(10);root.addView(header,hp);
        TextView title=new TextView(this);title.setText("Mouse Lite");title.setTextSize(22);title.setTypeface(null,android.graphics.Typeface.BOLD);
        header.addView(title,new LinearLayout.LayoutParams(0,-2,1));
        status=new TextView(this);status.setText("○ Disconnected");status.setTextSize(12);status.setPadding(dp(12),dp(6),dp(12),dp(6));
        status.setSingleLine(true);status.setEllipsize(android.text.TextUtils.TruncateAt.END);
        header.addView(status,new LinearLayout.LayoutParams(-2,-2));
        link=new Link((s,r)->runOnUiThread(()->updateStatusUi(s,r)));
        updateStatusUi("Disconnected",false);
        LinearLayout actions=row(root,dp(8));
        connectBtn=button(actions,"Connect",()->showConnect(),true,1f);
        disconnectBtn=button(actions,"Disconnect",()->{
            autoReconnect=false;
            getPreferences(0).edit().putBoolean("auto_reconnect",false).apply();
            release();link.disconnect();
        },false,1f);
        pad=new Pad();
        LinearLayout.LayoutParams padLp=new LinearLayout.LayoutParams(-1,0,1);
        padLp.topMargin=dp(4);padLp.bottomMargin=dp(10);
        pad.setMinimumHeight(dp(160));
        root.addView(pad,padLp);
        LinearLayout mouse=row(root,dp(8));
        button(mouse,"Left click",()->click(1),true,1.2f);
        button(mouse,"Middle",()->click(3),false,0.75f);
        button(mouse,"Right click",()->click(2),false,1.2f);
        LinearLayout modes=row(root,dp(8));
        kbBtn=button(modes,"Keyboard",()->toggleKeyboard(),false,1f);
        button(modes,"Sensitivity",()->showSensitivity(),false,1f);
        keyboard=new LinearLayout(this);keyboard.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams kbLp=new LinearLayout.LayoutParams(-1,-2);kbLp.topMargin=dp(4);
        root.addView(keyboard,kbLp);keyboard.setVisibility(View.GONE);
        HorizontalScrollView special=new HorizontalScrollView(this);special.setFillViewport(false);special.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams spLp=new LinearLayout.LayoutParams(-1,-2);spLp.bottomMargin=dp(6);
        keyboard.addView(special,spLp);LinearLayout sr=new LinearLayout(this);special.addView(sr);
        mod(sr,"Ctrl",0x11);mod(sr,"Alt",0x12);mod(sr,"Shift",0x10);mod(sr,"Win",0x5B);
        for(int i=0;i<12;i++){final int key=0x70+i;small(sr,"F"+(i+1),()->tapKey(key));}
        HorizontalScrollView nav=new HorizontalScrollView(this);nav.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams nvLp=new LinearLayout.LayoutParams(-1,-2);nvLp.bottomMargin=dp(6);
        keyboard.addView(nav,nvLp);LinearLayout nr=new LinearLayout(this);nav.addView(nr);
        String[] names={"Esc","Tab","Home","End","PgUp","PgDn","Ins","Del","←","↑","↓","→","Enter","Backspace"};int[] keys={0x1B,9,0x24,0x23,0x21,0x22,0x2D,0x2E,0x25,0x26,0x28,0x27,13,8};
        for(int i=0;i<keys.length;i++){final int k=keys[i];small(nr,names[i],()->tapKey(k));}
        LinearLayout shortcuts=row(keyboard,dp(6));
        button(shortcuts,"Copy",()->shortcut(0x11,0x43),false,1f);
        button(shortcuts,"Paste",()->shortcut(0x11,0x56),false,1f);
        button(shortcuts,"Alt+Tab",()->shortcut(0x12,9),false,1f);
        button(shortcuts,"123",()->showNumpad(),false,0.8f);
        input=new RemoteInput();
        input.setBackground(pill(color(com.google.android.material.R.attr.colorSurfaceContainerHigh),color(com.google.android.material.R.attr.colorOutlineVariant),14));
        input.setPadding(dp(14),dp(8),dp(14),dp(8));
        LinearLayout.LayoutParams inLp=new LinearLayout.LayoutParams(-1,dp(48));inLp.topMargin=dp(2);
        keyboard.addView(input,inLp);
        handleAutoConnectIntent(getIntent());
    }
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleAutoConnectIntent(intent);}
    private void handleAutoConnectIntent(Intent intent){
        if(intent==null) return;
        int p=intent.getIntExtra("pin",0);
        if(p>=10000000&&p<=99999999){
            String m=intent.getStringExtra("mode");
            if(m!=null&&!m.isEmpty()) mode=m;
            autoReconnect=true;
            getPreferences(0).edit().putInt("last_pin",p).putString("last_mode",mode).putBoolean("auto_reconnect",true).apply();
            intent.removeExtra("pin");
            release();link.disconnect();
            link.connect(null,p,mode);
        }
    }
    private LinearLayout row(LinearLayout parent,int bottomMargin){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=bottomMargin;parent.addView(r,lp);return r;}
    private LinearLayout row(LinearLayout parent){return row(parent,dp(6));}
    private MaterialButton make(String label,Runnable run,boolean filled){
        MaterialButton b=new MaterialButton(this,null,filled?com.google.android.material.R.attr.materialButtonTonalStyle:com.google.android.material.R.attr.materialButtonOutlinedStyle);
        b.setText(label);b.setAllCaps(false);b.setMinWidth(0);b.setMinimumWidth(0);b.setCornerRadius(dp(16));b.setPadding(dp(10),0,dp(10),0);b.setOnClickListener(v->run.run());return b;
    }
    private MaterialButton button(LinearLayout r,String s,Runnable run,boolean filled,float weight){
        MaterialButton b=make(s,run,filled);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),weight);
        p.setMargins(dp(4),0,dp(4),0);
        r.addView(b,p);
        return b;
    }
    private void button(LinearLayout r,String s,Runnable run){button(r,s,run,false,1f);}
    private MaterialButton small(LinearLayout r,String s,Runnable run){
        MaterialButton b=make(s,run,false);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,dp(42));
        lp.setMargins(dp(3),0,dp(3),0);
        r.addView(b,lp);return b;
    }
    private void mod(LinearLayout r,String name,int k){MaterialButton b=small(r,name,()->{if(!ready)return;if(modifiers.remove(k))link.send(Protocol.KEY,k,0);else{modifiers.add(k);link.send(Protocol.KEY,k,1);}updateMods();});modButtons.put(k,b);}
    private void updateMods(){for(Map.Entry<Integer,MaterialButton> e:modButtons.entrySet()){boolean on=modifiers.contains(e.getKey());e.getValue().setBackgroundTintList(ColorStateList.valueOf(color(on?com.google.android.material.R.attr.colorSecondaryContainer:com.google.android.material.R.attr.colorSurface)));e.getValue().setTextColor(color(on?com.google.android.material.R.attr.colorOnSecondaryContainer:com.google.android.material.R.attr.colorOnSurface));}}
    private void clearModifiers(boolean send){if(send)for(int k:modifiers)link.send(Protocol.KEY,k,0);modifiers.clear();updateMods();}
    private void release(){link.send(Protocol.RELEASE,0,0);clearModifiers(false);}
    private void click(int n){link.send(Protocol.BUTTON,n,1);link.send(Protocol.BUTTON,n,0);}
    private void tapKey(int k){link.send(Protocol.KEY,k,1);link.send(Protocol.KEY,k,0);}
    private void shortcut(int mod,int key){boolean held=modifiers.contains(mod);if(!held)link.send(Protocol.KEY,mod,1);tapKey(key);if(!held)link.send(Protocol.KEY,mod,0);}
    private void showNumpad(){LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);String[][] labels={{"7","8","9","/"},{"4","5","6","*"},{"1","2","3","-"},{"0",".","+","Enter"}};for(String[] line:labels){LinearLayout r=row(panel);for(String s:line)button(r,s,()->{int k=s.equals("Enter")?13:s.equals("/")?0x6F:s.equals("*")?0x6A:s.equals("-")?0x6D:s.equals("+")?0x6B:s.equals(".")?0x6E:0x60+Integer.parseInt(s);tapKey(k);});}new MaterialAlertDialogBuilder(this).setTitle("Numeric keypad").setView(panel).setPositiveButton("Done",null).show();}
    private void showSensitivity(){LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(20),0,dp(20),0);TextView a=new TextView(this);a.setText("Pointer sensitivity");panel.addView(a);Slider s=new Slider(this);s.setValueFrom(.5f);s.setValueTo(3);s.setValue(sensitivity);s.setStepSize(.1f);s.addOnChangeListener((slider,value,fromUser)->{sensitivity=value;getPreferences(0).edit().putFloat("sensitivity",value).apply();});panel.addView(s);TextView b=new TextView(this);b.setText("Scroll speed");panel.addView(b);Slider scroll=new Slider(this);scroll.setValueFrom(.5f);scroll.setValueTo(3);scroll.setStepSize(.1f);scroll.setValue(scrollSpeed);scroll.addOnChangeListener((slider,value,fromUser)->{scrollSpeed=value;getPreferences(0).edit().putFloat("scroll",value).apply();});panel.addView(scroll);new MaterialAlertDialogBuilder(this).setTitle("Touchpad settings").setView(panel).setPositiveButton("Done",null).show();}
    private void showConnect(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(20),dp(8),dp(20),0);TextInputLayout field=new TextInputLayout(this);field.setHint("PC session code (8 digits)");code=new TextInputEditText(field.getContext());code.setInputType(InputType.TYPE_CLASS_NUMBER);code.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(8)});int savedPin=getPreferences(0).getInt("last_pin",0);if(savedPin>=10000000&&savedPin<=99999999)code.setText(String.valueOf(savedPin));field.addView(code);p.addView(field);
        RadioGroup rg=new RadioGroup(this);String[] modes={"USB ADB","Wireless ADB","Bluetooth"};for(int i=0;i<3;i++){RadioButton rb=new RadioButton(this);rb.setId(i+100);rb.setText(modes[i]);rg.addView(rb);if(modes[i].equals(mode))rg.check(rb.getId());}p.addView(rg);
        TextView help=new TextView(this);help.setText("PC Auto-Connect sends the code automatically over ADB. For Bluetooth, pair in system settings first.");p.addView(help);
        androidx.appcompat.app.AlertDialog dlg=new MaterialAlertDialogBuilder(this).setTitle("Connect to PC").setView(p).setNegativeButton("Cancel",null).setPositiveButton("Connect",null).create();dlg.setOnShowListener(d->dlg.getButton(-1).setOnClickListener(v->{String c=code.getText()==null?"":code.getText().toString();if(!c.matches("[0-9]{8}")){field.setError("Enter all eight digits");return;}mode=modes[rg.getCheckedRadioButtonId()-100];int pin=Integer.parseInt(c);autoReconnect=true;getPreferences(0).edit().putInt("last_pin",pin).putString("last_mode",mode).putBoolean("auto_reconnect",true).apply();release();link.disconnect();dlg.dismiss();if(mode.equals("Bluetooth")){pendingPin=pin;chooseBluetooth();}else link.connect(null,pin,mode);}));dlg.show();}
    private int pendingPin;
    private void chooseBluetooth(){if(Build.VERSION.SDK_INT>=31&&checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},42);return;}
        BluetoothManager manager=getSystemService(BluetoothManager.class);BluetoothAdapter a=manager==null?null:manager.getAdapter();if(a==null||!a.isEnabled()){new MaterialAlertDialogBuilder(this).setMessage("Enable Bluetooth in settings first.").setPositiveButton("Settings",(d,w)->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))).setNegativeButton("Cancel",null).show();return;}
        List<BluetoothDevice> list=new ArrayList<>(a.getBondedDevices());String[] names=new String[list.size()];for(int i=0;i<names.length;i++)names[i]=list.get(i).getName()+" · "+list.get(i).getAddress();
        if(list.isEmpty()){new MaterialAlertDialogBuilder(this).setMessage("Pair your Windows PC in Bluetooth settings first.").setPositiveButton("Settings",(d,w)->startActivity(new Intent(Settings.ACTION_BLUETOOTH_SETTINGS))).setNegativeButton("Cancel",null).show();return;}
        new MaterialAlertDialogBuilder(this).setTitle("Paired devices").setItems(names,(d,w)->link.connect(list.get(w),pendingPin,"Bluetooth")).setNegativeButton("Cancel",null).show();}
    @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==42&&g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)chooseBluetooth();}
    private void toggleKeyboard(){InputMethodManager im=getSystemService(InputMethodManager.class);boolean open=keyboard.getVisibility()==View.VISIBLE;if(open){im.hideSoftInputFromWindow(input.getWindowToken(),0);keyboard.setVisibility(View.GONE);clearModifiers(true);}else{keyboard.setVisibility(View.VISIBLE);input.requestFocus();im.showSoftInput(input,InputMethodManager.SHOW_IMPLICIT);}if(kbBtn!=null){kbBtn.setBackgroundTintList(ColorStateList.valueOf(color(!open?com.google.android.material.R.attr.colorSecondaryContainer:com.google.android.material.R.attr.colorSurface)));kbBtn.setTextColor(color(!open?com.google.android.material.R.attr.colorOnSecondaryContainer:com.google.android.material.R.attr.colorOnSurface));}}
    @Override protected void onPause(){super.onPause();release();link.disconnect();}
    @Override protected void onDestroy(){if(link!=null)link.disconnect();super.onDestroy();}
    @Override protected void onResume(){super.onResume();SharedPreferences prefs=getPreferences(0);sensitivity=prefs.getFloat("sensitivity",1.3f);scrollSpeed=prefs.getFloat("scroll",1f);if(autoReconnect&&!ready&&!mode.equals("Bluetooth")){int savedPin=prefs.getInt("last_pin",0);if(savedPin>=10000000&&savedPin<=99999999)link.connect(null,savedPin,mode);}}
    private final class Pad extends View {
        final android.graphics.Paint paint=new android.graphics.Paint(3);final android.graphics.Paint borderPaint=new android.graphics.Paint(3);final Handler h=new Handler(Looper.getMainLooper());float x,y,sx,sy,fracX,fracY,scrollX,scrollY;boolean moved,multi,drag;long started;int pointer=-1;
        final Runnable hold=()->{if(pointer>=0&&!moved&&!multi){drag=true;link.send(Protocol.BUTTON,1,1);performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);}};
        Pad(){super(MainActivity.this);borderPaint.setStyle(android.graphics.Paint.Style.STROKE);borderPaint.setStrokeWidth(dp(1.5f));setContentDescription("Touchpad: tap to click, two fingers to scroll or right click, hold to drag");setFocusable(true);}
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);paint.setColor(color(ready?com.google.android.material.R.attr.colorSurfaceContainerHigh:com.google.android.material.R.attr.colorSurfaceContainer));c.drawRoundRect(dp(1),dp(2),getWidth()-dp(1),getHeight()-dp(2),dp(28),dp(28),paint);borderPaint.setColor(color(ready?com.google.android.material.R.attr.colorPrimary:com.google.android.material.R.attr.colorOutlineVariant));c.drawRoundRect(dp(1),dp(2),getWidth()-dp(1),getHeight()-dp(2),dp(28),dp(28),borderPaint);paint.setColor(color(ready?com.google.android.material.R.attr.colorOnSurface:com.google.android.material.R.attr.colorOnSurfaceVariant));paint.setTextAlign(android.graphics.Paint.Align.CENTER);paint.setTextSize(dp(18));c.drawText(ready?"Touchpad Active":"Touchpad",getWidth()/2f,getHeight()/2f-dp(4),paint);paint.setColor(color(com.google.android.material.R.attr.colorOnSurfaceVariant));paint.setTextSize(dp(13));if(getHeight()>dp(80))c.drawText(ready?"Tap · 2-finger scroll · hold to drag":"Tap Connect or prepare ADB on PC",getWidth()/2f,getHeight()/2f+dp(20),paint);}
        @Override public boolean performClick(){super.performClick();return true;}
        @Override public boolean onTouchEvent(MotionEvent e){int action=e.getActionMasked();switch(action){case MotionEvent.ACTION_DOWN: pointer=e.getPointerId(0);x=sx=e.getX();y=sy=e.getY();fracX=fracY=scrollX=scrollY=0;moved=multi=drag=false;started=SystemClock.uptimeMillis();h.postDelayed(hold,450);return true;
            case MotionEvent.ACTION_POINTER_DOWN:h.removeCallbacks(hold);if(drag){link.send(Protocol.BUTTON,1,0);drag=false;}multi=true;x=(e.getX(0)+e.getX(1))/2;y=(e.getY(0)+e.getY(1))/2;return true;
            case MotionEvent.ACTION_MOVE:if(multi){if(e.getPointerCount()<2)return true;float nx=(e.getX(0)+e.getX(1))/2,ny=(e.getY(0)+e.getY(1))/2;scrollX+=(nx-x)*scrollSpeed/dp(32);scrollY+=(ny-y)*scrollSpeed/dp(32);int a=(int)scrollX,b=(int)scrollY;if(a!=0||b!=0){moved=true;link.send(Protocol.WHEEL,b*120,-a*120);scrollX-=a;scrollY-=b;}x=nx;y=ny;return true;}int i=e.findPointerIndex(pointer);if(i<0)return true;float nx=e.getX(i),ny=e.getY(i);if(Math.hypot(nx-sx,ny-sy)>dp(5)){moved=true;h.removeCallbacks(hold);}if(moved||drag){fracX+=(nx-x)*sensitivity;fracY+=(ny-y)*sensitivity;int a=Math.max(-4096,Math.min(4096,(int)fracX)),b=Math.max(-4096,Math.min(4096,(int)fracY));if(a!=0||b!=0){link.send(Protocol.MOVE,a,b);fracX-=a;fracY-=b;}}x=nx;y=ny;return true;
            case MotionEvent.ACTION_POINTER_UP:return true;
            case MotionEvent.ACTION_UP:h.removeCallbacks(hold);if(drag)link.send(Protocol.BUTTON,1,0);else if(!moved&&SystemClock.uptimeMillis()-started<450){click(multi?2:1);performClick();}pointer=-1;drag=false;return true;
            case MotionEvent.ACTION_CANCEL:h.removeCallbacks(hold);if(drag)link.send(Protocol.BUTTON,1,0);pointer=-1;drag=false;return true;default:return true;}}
    }
    private void sendText(CharSequence s){for(int i=0;i<s.length();i++){char c=s.charAt(i);if(c=='\n')tapKey(13);else if(c=='\t')tapKey(9);else if(c>=32){if(!modifiers.isEmpty()&&c<128&&Character.isLetterOrDigit(c))tapKey(Character.toUpperCase(c));else link.send(Protocol.TEXT,c,0);}}}
    private int vk(int k){if(k>=KeyEvent.KEYCODE_A&&k<=KeyEvent.KEYCODE_Z)return 0x41+k-KeyEvent.KEYCODE_A;if(k>=KeyEvent.KEYCODE_0&&k<=KeyEvent.KEYCODE_9)return 0x30+k-KeyEvent.KEYCODE_0;if(k>=KeyEvent.KEYCODE_F1&&k<=KeyEvent.KEYCODE_F12)return 0x70+k-KeyEvent.KEYCODE_F1;switch(k){case KeyEvent.KEYCODE_DEL:return 8;case KeyEvent.KEYCODE_FORWARD_DEL:return 0x2e;case KeyEvent.KEYCODE_ENTER:return 13;case KeyEvent.KEYCODE_TAB:return 9;case KeyEvent.KEYCODE_SPACE:return 32;case KeyEvent.KEYCODE_ESCAPE:return 27;case KeyEvent.KEYCODE_DPAD_LEFT:return 0x25;case KeyEvent.KEYCODE_DPAD_UP:return 0x26;case KeyEvent.KEYCODE_DPAD_RIGHT:return 0x27;case KeyEvent.KEYCODE_DPAD_DOWN:return 0x28;case KeyEvent.KEYCODE_CTRL_LEFT:case KeyEvent.KEYCODE_CTRL_RIGHT:return 0x11;case KeyEvent.KEYCODE_ALT_LEFT:case KeyEvent.KEYCODE_ALT_RIGHT:return 0x12;case KeyEvent.KEYCODE_SHIFT_LEFT:case KeyEvent.KEYCODE_SHIFT_RIGHT:return 0x10;default:return 0;}}
    private final class RemoteInput extends androidx.appcompat.widget.AppCompatEditText {
        RemoteInput(){super(MainActivity.this);setSingleLine(true);setHint("Tap here to type on PC");setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);setImeOptions(EditorInfo.IME_FLAG_NO_EXTRACT_UI|EditorInfo.IME_ACTION_NONE);}
        @Override public InputConnection onCreateInputConnection(EditorInfo out){InputConnection base=super.onCreateInputConnection(out);if(base==null)return null;return new InputConnectionWrapper(base,false){private String composing="";
            @Override public boolean commitText(CharSequence s,int pos){composing="";sendText(s);return true;}
            @Override public boolean setComposingText(CharSequence s,int pos){composing=s.toString();return true;}
            @Override public boolean finishComposingText(){if(!composing.isEmpty())sendText(composing);composing="";return true;}
            @Override public boolean deleteSurroundingText(int before,int after){if(!composing.isEmpty()){composing="";return true;}for(int i=0;i<Math.min(before,100);i++)tapKey(8);for(int i=0;i<Math.min(after,100);i++)tapKey(0x2e);return true;}
            @Override public boolean deleteSurroundingTextInCodePoints(int before,int after){return deleteSurroundingText(before,after);}
            @Override public boolean sendKeyEvent(KeyEvent event){return forward(event);}
            @Override public boolean performEditorAction(int action){tapKey(13);return true;}
        };}
        private boolean forward(KeyEvent e){int k=vk(e.getKeyCode());if(k!=0){link.send(Protocol.KEY,k,e.getAction()==KeyEvent.ACTION_DOWN?1:0);return true;}if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getUnicodeChar()>0){sendText(new String(Character.toChars(e.getUnicodeChar())));return true;}return false;}
        @Override public boolean onKeyDown(int k,KeyEvent e){return forward(e)||super.onKeyDown(k,e);}
        @Override public boolean onKeyUp(int k,KeyEvent e){return forward(e)||super.onKeyUp(k,e);}
    }
}
