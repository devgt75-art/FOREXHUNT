package com.voicefx.app;
import android.app.*;
import android.os.*;
import android.content.*;
import android.media.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public class MainActivity extends Activity {
 static final int RATE=44100;
 volatile boolean recording=false;
 AudioRecord recorder;
 byte[] raw=new byte[0], processed=new byte[0];
 AudioTrack track;
 Spinner effects;
 TextView status;
 Button rec;
 File output;
 final String[] names={"Normal","Robot","Space","Deep","High","Echo"};
 public void onCreate(Bundle b){super.onCreate(b);
 LinearLayout root=new LinearLayout(this); root.setOrientation(1); root.setPadding(32,40,32,24); root.setBackgroundColor(0xff101322); setContentView(root);
 TextView title=new TextView(this); title.setText("VoiceFX"); title.setTextSize(34); title.setTextColor(0xff75eaff); root.addView(title);
 status=new TextView(this); status.setTextColor(-1); status.setText("Ready"); root.addView(status);
 effects=new Spinner(this); effects.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,names)); root.addView(effects);
 rec=button(root,"Record / Stop",()->record());
 button(root,"Preview effect",()->preview());
 button(root,"Stop playback",()->stopPlay());
 button(root,"Save WAV",()->save());
 button(root,"Share WAV",()->share());
 }
 Button button(LinearLayout root,String label,Runnable action){Button b=new Button(this);b.setText(label);root.addView(b);b.setOnClickListener(v->action.run());return b;}
 void record(){
 if(recording){recording=false;rec.setEnabled(false);return;}
 if(checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=android.content.pm.PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},1);return;}
 stopPlay(); int n=AudioRecord.getMinBufferSize(RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT);
 if(n<=0){status.setText("Microphone unavailable");return;}
 try{recorder=new AudioRecord(MediaRecorder.AudioSource.MIC,RATE,AudioFormat.CHANNEL_IN_MONO,AudioFormat.ENCODING_PCM_16BIT,Math.max(n,8192));recorder.startRecording();}
 catch(Exception e){status.setText("Recording failed");return;}
 recording=true;status.setText("Recording...");
 new Thread(()->{ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[4096];
 try{while(recording && out.size()<RATE*2*120){int k=recorder.read(buf,0,buf.length);if(k>0)out.write(buf,0,k);else break;}}finally{recording=false;try{recorder.stop();}catch(Exception ignored){}recorder.release();raw=out.toByteArray();processed=new byte[0];runOnUiThread(()->{rec.setEnabled(true);status.setText("Recorded "+(raw.length/(RATE*2))+" sec");});}}).start();
 }
 byte[] effect(){int mode=effects.getSelectedItemPosition();int count=raw.length/2;short[] s=new short[count];for(int i=0;i<count;i++)s[i]=(short)((raw[2*i]&255)|(raw[2*i+1]<<8));
 double speed=mode==3?0.75:mode==4?1.35:1;int len=(int)(count/speed);byte[] a=new byte[len*2];
 for(int i=0;i<len;i++){int j=Math.min(count-1,(int)(i*speed));double v=s[j];
 if(mode==1)v*=Math.sin(2*Math.PI*85*i/RATE);
 if(mode==2)v=0.7*v+0.3*s[Math.max(0,j-1100)];
 if(mode==5)v=0.75*v+0.35*s[Math.max(0,j-8000)];
 int x=(int)Math.max(-32768,Math.min(32767,v));a[2*i]=(byte)x;a[2*i+1]=(byte)(x>>8);}
 return a;}
 void stopPlay(){if(track!=null){try{track.stop();}catch(Exception ignored){}track.release();track=null;}}
 void preview(){if(recording||raw.length==0){status.setText("Record first");return;}stopPlay();processed=effect();track=new AudioTrack(AudioManager.STREAM_MUSIC,RATE,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT,processed.length,AudioTrack.MODE_STATIC);track.write(processed,0,processed.length);track.play();status.setText("Playing "+names[effects.getSelectedItemPosition()]);}
 void le(DataOutputStream d,int x,int n)throws IOException{for(int i=0;i<n;i++)d.writeByte(x>>(8*i));}
 void save(){if(recording||raw.length==0){status.setText("Record first");return;}try{processed=effect();File dir=new File(getFilesDir(),"audio");dir.mkdirs();output=new File(dir,"VoiceFX-"+System.currentTimeMillis()+".wav");try(DataOutputStream d=new DataOutputStream(new FileOutputStream(output))){d.writeBytes("RIFF");le(d,36+processed.length,4);d.writeBytes("WAVEfmt ");le(d,16,4);le(d,1,2);le(d,1,2);le(d,RATE,4);le(d,RATE*2,4);le(d,2,2);le(d,16,2);d.writeBytes("data");le(d,processed.length,4);d.write(processed);}status.setText("Saved: "+output.getName());}catch(Exception e){status.setText("Save failed");}}
 void share(){save();if(output==null||recording)return;android.net.Uri uri=android.net.Uri.parse("content://com.voicefx.app.audio/"+output.getName());Intent i=new Intent(Intent.ACTION_SEND);i.setType("audio/wav");i.putExtra(Intent.EXTRA_STREAM,uri);i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(Intent.createChooser(i,"Share audio"));}
 protected void onDestroy(){recording=false;stopPlay();super.onDestroy();}
}
