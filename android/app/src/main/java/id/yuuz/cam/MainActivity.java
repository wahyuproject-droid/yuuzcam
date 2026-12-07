package id.yuuz.cam;

import android.Manifest;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.camera.core.*;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.video.*;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;

public class MainActivity extends ComponentActivity {
 private PreviewView preview;
 private ProcessCameraProvider provider;
 private Camera camera;
 private ImageCapture photo;
 private VideoCapture<Recorder> video;
 private Recording recording;
 private TextView status, mode, shutter, flip, torch, gallery;
 private FrameLayout root, intro;
 private boolean movie, front, light, busy, starting;
 private Uri latest;
 private final int mint=Color.rgb(185,247,222);
 private final int dark=Color.rgb(8,13,21);
 private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
 private TextView text(String s,int size){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(Color.WHITE);t.setGravity(Gravity.CENTER);return t;}
 private GradientDrawable pill(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));d.setStroke(dp(1),0x55FFFFFF);return d;}
 private TextView button(String s){TextView t=text(s,14);t.setPadding(dp(15),dp(12),dp(15),dp(12));t.setBackground(pill(0xC522303B,24));t.setClickable(true);return t;}
 private void msg(String s){status.setText(s);}
 private boolean granted(String p){return ContextCompat.checkSelfPermission(this,p)==PackageManager.PERMISSION_GRANTED;}
 @Override public void onCreate(Bundle b){super.onCreate(b);root=new FrameLayout(this);root.setBackgroundColor(dark);setContentView(root);
  root.setOnApplyWindowInsetsListener((v,i)->{if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets x=i.getInsets(android.view.WindowInsets.Type.systemBars());v.setPadding(x.left,x.top,x.right,x.bottom);}else{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());}return i;});
  preview=new PreviewView(this);preview.setImplementationMode(PreviewView.ImplementationMode.PERFORMANCE);preview.setScaleType(PreviewView.ScaleType.FILL_CENTER);root.addView(preview,new FrameLayout.LayoutParams(-1,-1));
  LinearLayout top=new LinearLayout(this);top.setOrientation(1);top.setPadding(dp(16),dp(10),dp(16),0);
  TextView brand=text("YuuzCam  •  STUDIO",17);brand.setTypeface(null,Typeface.BOLD);brand.setTextColor(mint);brand.setBackground(pill(0xCB121C26,22));brand.setPadding(0,dp(12),0,dp(12));top.addView(brand,new LinearLayout.LayoutParams(-1,-2));status=text("Menyiapkan kamera…",13);status.setPadding(0,dp(8),0,dp(8));status.setBackground(pill(0xA8121C26,16));top.addView(status);FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);root.addView(top,tp);
  LinearLayout bottom=new LinearLayout(this);bottom.setOrientation(1);bottom.setGravity(Gravity.CENTER);bottom.setPadding(dp(12),dp(12),dp(12),dp(18));bottom.setBackground(pill(0xD9121C26,30));
  mode=button("FOTO  /  VIDEO");bottom.addView(mode);mode.setOnClickListener(v->{if(busy||recording!=null||starting||provider==null)return;movie=!movie;bind();});
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER);gallery=button("Galeri");torch=button("Flash");flip=button("Balik");shutter=text("●",42);shutter.setTextColor(dark);shutter.setBackground(pill(mint,100));
  row.addView(gallery);row.addView(torch);LinearLayout.LayoutParams sp=new LinearLayout.LayoutParams(dp(72),dp(72));sp.setMargins(dp(8),dp(8),dp(8),dp(8));row.addView(shutter,sp);row.addView(flip);bottom.addView(row);root.addView(bottom,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
  flip.setOnClickListener(v->{if(busy||recording!=null||starting||provider==null)return;front=!front;bind();});torch.setOnClickListener(v->{if(camera!=null&&camera.getCameraInfo().hasFlashUnit()){light=!light;camera.getCameraControl().enableTorch(light);torch.setText(light?"Flash ✓":"Flash");}});gallery.setOnClickListener(v->{Intent in=new Intent(Intent.ACTION_VIEW);if(latest!=null){in.setData(latest);in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);}else in.setData(MediaStore.Images.Media.EXTERNAL_CONTENT_URI);try{startActivity(in);}catch(Exception e){msg("Galeri tidak tersedia");}});shutter.setOnClickListener(v->capture());
  ScaleGestureDetector scale=new ScaleGestureDetector(this,new ScaleGestureDetector.SimpleOnScaleGestureListener(){@Override public boolean onScale(ScaleGestureDetector d){if(camera!=null){ZoomState z=camera.getCameraInfo().getZoomState().getValue();if(z!=null)camera.getCameraControl().setZoomRatio(Math.max(z.getMinZoomRatio(),Math.min(z.getMaxZoomRatio(),z.getZoomRatio()*d.getScaleFactor())));}return true;}});
  preview.setOnTouchListener(new View.OnTouchListener(){float x,y;boolean multi;public boolean onTouch(View v,MotionEvent e){scale.onTouchEvent(e);if(e.getActionMasked()==MotionEvent.ACTION_DOWN){x=e.getX();y=e.getY();multi=false;}if(e.getPointerCount()>1)multi=true;if(e.getActionMasked()==MotionEvent.ACTION_UP&&!multi&&Math.abs(x-e.getX())<dp(12)&&Math.abs(y-e.getY())<dp(12)&&camera!=null){camera.getCameraControl().startFocusAndMetering(new FocusMeteringAction.Builder(preview.getMeteringPointFactory().createPoint(x,y)).build());v.performClick();}return true;}});
  showIntro();if(granted(Manifest.permission.CAMERA))startCamera();else requestPermissions(new String[]{Manifest.permission.CAMERA},10);
 }
 private void showIntro(){intro=new FrameLayout(this);intro.setBackgroundColor(dark);LinearLayout col=new LinearLayout(this);col.setOrientation(1);col.setGravity(Gravity.CENTER);ImageView logo=new ImageView(this);logo.setImageResource(id.yuuz.cam.R.drawable.ic_lens);col.addView(logo,new LinearLayout.LayoutParams(dp(100),dp(100)));TextView title=text("YuuzCam",37);title.setTypeface(null,Typeface.BOLD);col.addView(title);TextView sub=text("SEE MORE. FEEL MORE.",12);sub.setTextColor(mint);col.addView(sub);intro.addView(col,new FrameLayout.LayoutParams(-1,-1));root.addView(intro,new FrameLayout.LayoutParams(-1,-1));col.setAlpha(0f);col.animate().alpha(1f).setDuration(330).start();intro.postDelayed(()->intro.animate().alpha(0f).setDuration(220).withEndAction(()->root.removeView(intro)).start(),650);}
 @Override public void onRequestPermissionsResult(int r,String[] p,int[] g){super.onRequestPermissionsResult(r,p,g);if(r==10){if(granted(Manifest.permission.CAMERA))startCamera();else msg("Izinkan kamera lewat Pengaturan Android");}else if(r==11&&movie&&!busy&&!starting&&recording==null){startVideo();}}
 private void startCamera(){ListenableFuture<ProcessCameraProvider> f=ProcessCameraProvider.getInstance(this);f.addListener(()->{try{provider=f.get();if(!isDestroyed())bind();}catch(Exception e){msg("Kamera gagal dibuka");}},ContextCompat.getMainExecutor(this));}
 private void bind(){camera=null;photo=null;video=null;light=false;torch.setText("Flash");try{CameraSelector sel=front?CameraSelector.DEFAULT_FRONT_CAMERA:CameraSelector.DEFAULT_BACK_CAMERA;if(!provider.hasCamera(sel)){front=!front;sel=front?CameraSelector.DEFAULT_FRONT_CAMERA:CameraSelector.DEFAULT_BACK_CAMERA;}provider.unbindAll();Preview p=new Preview.Builder().build();p.setSurfaceProvider(preview.getSurfaceProvider());if(movie){Recorder rec=new Recorder.Builder().setQualitySelector(QualitySelector.fromOrderedList(java.util.Arrays.asList(Quality.HD,Quality.SD),FallbackStrategy.lowerQualityOrHigherThan(Quality.SD))).build();video=VideoCapture.withOutput(rec);camera=provider.bindToLifecycle(this,sel,p,video);}else{photo=new ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build();camera=provider.bindToLifecycle(this,sel,p,photo);}mode.setText(movie?"VIDEO  •  HD adaptif":"FOTO  •  Cepat");shutter.setText(movie?"●":"◎");msg(front?"Kamera depan":"Kamera belakang");}catch(Exception e){msg("Mode kamera tidak didukung");}}
 private ContentValues values(boolean v){ContentValues c=new ContentValues();c.put(MediaStore.MediaColumns.DISPLAY_NAME,"YuuzCam_"+System.currentTimeMillis());c.put(MediaStore.MediaColumns.MIME_TYPE,v?"video/mp4":"image/jpeg");c.put(MediaStore.MediaColumns.RELATIVE_PATH,(v?"Movies":"Pictures")+"/YuuzCam");return c;}
 private void capture(){if(camera==null||busy||starting)return;if(movie){if(recording!=null){recording.stop();busy=true;msg("Menyimpan video…");return;}if(!granted(Manifest.permission.RECORD_AUDIO)){requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO},11);return;}startVideo();return;}if(photo==null)return;busy=true;msg("Mengambil foto…");photo.setTargetRotation(preview.getDisplay().getRotation());ImageCapture.OutputFileOptions o=new ImageCapture.OutputFileOptions.Builder(getContentResolver(),MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values(false)).build();photo.takePicture(o,ContextCompat.getMainExecutor(this),new ImageCapture.OnImageSavedCallback(){public void onImageSaved(ImageCapture.OutputFileResults r){latest=r.getSavedUri();busy=false;msg("Foto tersimpan ✓");}public void onError(ImageCaptureException e){busy=false;msg("Foto gagal disimpan");}});}
 @SuppressWarnings("MissingPermission") private void startVideo(){if(video==null)return;starting=true;try{video.setTargetRotation(preview.getDisplay().getRotation());PendingRecording p=video.getOutput().prepareRecording(this,new MediaStoreOutputOptions.Builder(getContentResolver(),MediaStore.Video.Media.EXTERNAL_CONTENT_URI).setContentValues(values(true)).build());if(granted(Manifest.permission.RECORD_AUDIO))p=p.withAudioEnabled();recording=p.start(ContextCompat.getMainExecutor(this),e->{if(e instanceof VideoRecordEvent.Start){starting=false;shutter.setText("■");msg("● REC");}else if(e instanceof VideoRecordEvent.Finalize){VideoRecordEvent.Finalize fin=(VideoRecordEvent.Finalize)e;recording=null;starting=false;busy=false;shutter.setText("●");if(!fin.hasError()){latest=fin.getOutputResults().getOutputUri();msg("Video tersimpan ✓");}else msg("Perekaman berakhir dengan kesalahan");}});}catch(Exception e){starting=false;recording=null;msg("Video gagal dimulai");}}
 @Override protected void onStop(){if(recording!=null&&!busy){recording.stop();busy=true;}super.onStop();}
}
