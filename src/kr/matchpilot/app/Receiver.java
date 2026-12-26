package kr.matchpilot.app;
import android.content.Context;
import android.net.*;
import android.media.*;
import android.view.Surface;
import android.os.SystemClock;
import java.net.*;
import java.nio.*;
import java.io.*;
import java.security.SecureRandom;
import java.util.*;

final class Receiver extends Thread implements Ingest.Video {
 final Eye eye;final Inet4Address ip;final Surface surface;
 final String pin;
 static String newKey(){return String.format(Locale.US,"%08d",new SecureRandom().nextInt(100000000));}
 volatile boolean stopped,bound;
 volatile Socket client;volatile ServerSocket listener;
 ScreenSize source;
 MediaCodec codec;boolean keySeen,rendered;byte[] oldSps,oldPps;
 long firstTime=-1,clock,previous;
 final MediaCodec.BufferInfo info=new MediaCodec.BufferInfo();
 Receiver(Eye eye,Inet4Address addr,String key){super("local-screen");pin=key;this.eye=eye;ip=addr;surface=new Surface(eye.view.getSurfaceTexture());}
 String url(){return "rtmp://"+ip.getHostAddress()+":1935/live";}
 static Inet4Address address(Context context){
  ConnectivityManager cm=context.getSystemService(ConnectivityManager.class);
  for(Network net:cm.getAllNetworks()){
   NetworkCapabilities cap=cm.getNetworkCapabilities(net);LinkProperties props=cm.getLinkProperties(net);
   if(props==null||cap==null||!cap.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)||cap.hasTransport(NetworkCapabilities.TRANSPORT_VPN))continue;
   for(LinkAddress l:props.getLinkAddresses())if(l.getAddress() instanceof Inet4Address&&l.getAddress().isSiteLocalAddress())return (Inet4Address)l.getAddress();
  }
  return null;
 }
 void message(String s,boolean end){eye.post(()->{if(eye.rx==this)eye.notice(s,end);});}
 void shutdown(){
  stopped=true;try{if(listener!=null)listener.close();}catch(Exception ignored){}
  try{if(client!=null)client.close();}catch(Exception ignored){}
 }
 public void run(){
  try(ServerSocket server=new ServerSocket()){
   listener=server;if(stopped)return;
   server.setReuseAddress(true);server.bind(new InetSocketAddress(ip,1935),1);
   server.setSoTimeout(240000);bound=true;message("Wi-Fi › 주소와 키 보기를 눌러 아이폰에서 방송을 시작하세요.",false);
   int attempts=0;
   while(!stopped&&attempts++<4){
    try(Socket peer=server.accept()){
     client=peer;if(stopped)return;
     if(!peer.getInetAddress().isSiteLocalAddress())continue;
     peer.setSoTimeout(6500);peer.setTcpNoDelay(true);
     Ingest stream=new Ingest(peer,pin,this);
     try{stream.receive();}
     catch(Exception ex){
      if(stopped)return;
      if(!stream.published){message("주소와 8자리 키를 확인하고 다시 시도하세요.",false);continue;}
      if("avc".equals(ex.getMessage()))message("아이폰 영상 설정을 H.264로 변경하세요.",true);
      else if("lag".equals(ex.getMessage()))message("영상 지연으로 연결 종료 · 해상도나 비트레이트를 낮추세요.",true);
      else if("portrait".equals(ex.getMessage()))message("아이폰을 세로로 고정한 후 방송을 다시 시작하세요.",true);
      else message(rendered?"화면 공유 종료 · 다시 연결하려면 Wi-Fi를 누르세요.":"영상 수신 실패 · H.264 세로 720p로 다시 시도하세요.",true);
      return;
     }
    }
   }
   message("연결 대기 종료 · Wi-Fi를 눌러 다시 시작하세요.",true);
  }catch(Exception e){
   if(!stopped)message(bound?"대기 시간 만료 · Wi-Fi를 다시 누르세요.":"수신 주소를 열지 못했습니다. Wi-Fi 연결을 확인하세요.",true);
  }finally{release();surface.release();shutdown();}
 }
 void release(){if(codec!=null){try{codec.release();}catch(Exception ignored){}codec=null;}}
 public void config(byte[] sps,byte[] pps)throws Exception{
  if(Arrays.equals(sps,oldSps)&&Arrays.equals(pps,oldPps))return;
  if(rendered)throw new IOException("portrait");
  oldSps=sps;oldPps=pps;
  release();keySeen=false;
  source=ScreenSize.fromSps(sps);
  if(source==null)throw new IOException("avc");
  if(source.w>source.h)throw new IOException("portrait");
  MediaFormat f=MediaFormat.createVideoFormat("video/avc",source.w,source.h);
  f.setByteBuffer("csd-0",ByteBuffer.wrap(sps));f.setByteBuffer("csd-1",ByteBuffer.wrap(pps));
  f.setInteger(MediaFormat.KEY_MAX_INPUT_SIZE,2*1024*1024);
  codec=MediaCodec.createDecoderByType("video/avc");codec.configure(f,surface,null,0);codec.start();codec.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT);
  message("화면 연결 중 · 아이폰에서 게임을 여세요.",false);
 }
 public void picture(byte[] data,long pts,boolean key)throws Exception{
  if(stopped||codec==null||!key&&!keySeen)return;
  keySeen=true;
  long t=SystemClock.elapsedRealtime();
  if(firstTime<0){firstTime=pts;clock=t;}
  if(t-clock-(pts-firstTime)/1000>1600||previous>0&&t-previous>2000)throw new IOException("lag");
  previous=t;
  drain(0);
  int i=codec.dequeueInputBuffer(30000);if(i<0)throw new IOException("lag");
  ByteBuffer input=codec.getInputBuffer(i);input.clear();input.put(data);codec.queueInputBuffer(i,0,data.length,pts,0);
  eye.a.recorder.frame(oldSps,oldPps,source,data,pts,key);
  drain(3000);
 }
 static int num(MediaFormat f,String name,int fallback){return f.containsKey(name)?f.getInteger(name):fallback;}
 void drain(long delay)throws Exception{
  for(int i=0;i<12;i++){
   int idx=codec.dequeueOutputBuffer(info,delay);
   if(idx==MediaCodec.INFO_OUTPUT_FORMAT_CHANGED){
    MediaFormat f=codec.getOutputFormat();
    int w=f.getInteger("width"),h=f.getInteger("height");
    ScreenSize display=ScreenSize.display(w,h,num(f,"crop-left",0),num(f,"crop-top",0),
        num(f,"crop-right",w-1),num(f,"crop-bottom",h-1),source);
    if(display.w>display.h||display.w<=0)throw new IOException("portrait");
    codec.setVideoScalingMode(MediaCodec.VIDEO_SCALING_MODE_SCALE_TO_FIT);
    eye.post(()->{if(eye.rx==this)eye.fit(display);});
   }else if(idx>=0){
    if(SystemClock.elapsedRealtime()-clock-(info.presentationTimeUs-firstTime)/1000>1600)throw new IOException("lag");
    codec.releaseOutputBuffer(idx,true);rendered=true;
   }else return;
  }
 }
}
