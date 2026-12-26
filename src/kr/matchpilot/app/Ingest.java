package kr.matchpilot.app;
import java.io.*;
import java.net.*;
import java.util.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

/** Receive one local RTMP v3 publisher. No playback, relay or audio output. Storage is up to the receiver. */
final class Ingest {
 interface Video {void config(byte[] sps,byte[] pps)throws Exception;void picture(byte[] frame,long pts,boolean key)throws Exception;}
 final Video video;
 final DataInputStream in;final DataOutputStream out;final String secret;
 boolean connected,published;
 int chunk=128,ack=1250000,read=0,nlen=4;
 long total=0;
 static final int LIMIT=3*1024*1024;
 static class Part{int len,type,time,delta,stream,used;boolean ext;byte[] buf;}
 final Map<Integer,Part> parts=new HashMap<>();
 Ingest(Socket peer,String secret,Video video)throws IOException{
  in=new DataInputStream(new BufferedInputStream(peer.getInputStream(),65536));
  out=new DataOutputStream(new BufferedOutputStream(peer.getOutputStream()));this.secret=secret;this.video=video;
 }
 static void require(boolean ok)throws IOException{if(!ok)throw new IOException("RTMP");}
 static int tri(DataInputStream d)throws IOException{return (d.readUnsignedByte()<<16)|d.readUnsignedShort();}
 static void tri(DataOutputStream d,int n)throws IOException{d.writeByte(n>>16);d.writeShort(n);}
 void receive()throws Exception{
  require(in.readUnsignedByte()==3);
  byte[] client=new byte[1536],server=new byte[1536];in.readFully(client);
  new SecureRandom().nextBytes(server);Arrays.fill(server,0,8,(byte)0);
  out.writeByte(3);out.write(server);out.write(client);out.flush();in.readFully(client);
  while(true)readPart();
 }
 void readPart()throws Exception{
  int head=in.readUnsignedByte(),fmt=head>>6,id=head&63;
  if(id==0)id=64+in.readUnsignedByte();else if(id==1)id=64+in.readUnsignedByte()+256*in.readUnsignedByte();
  Part p=parts.get(id);
  if(p==null){require(fmt==0&&parts.size()<24);p=new Part();parts.put(id,p);}
  boolean fresh=p.buf==null;require(fresh||fmt==3);
  int time=0;
  if(fmt<3){time=tri(in);p.ext=time==0xffffff;}
  if(fmt<=1){p.len=tri(in);p.type=in.readUnsignedByte();require(p.len<=LIMIT);}
  if(fmt==0)p.stream=Integer.reverseBytes(in.readInt());
  if(p.ext)time=in.readInt();
  if(fresh){
   if(fmt==0){p.time=time;p.delta=time;}else{if(fmt!=3)p.delta=time;p.time+=p.delta;}
   int capacity=p.len;for(Part other:parts.values())if(other.buf!=null)capacity+=other.len;
   require(capacity<=LIMIT*2);p.used=0;p.buf=new byte[p.len];
  }
  int n=Math.min(chunk,p.len-p.used);
  in.readFully(p.buf,p.used,n);p.used+=n;
  int bytes=n+(new int[]{12,8,4,1})[fmt]+(p.ext?4:0)+(id<64?0:id<320?1:2);
  total+=bytes;read+=bytes;
  if(read>=ack){send(3,0,integer((int)total));read=0;}
  if(p.used==p.len){
   byte[] raw=p.buf;p.buf=null;
   DataInputStream d=new DataInputStream(new ByteArrayInputStream(raw));
   switch(p.type){
    case 1:chunk=d.readInt();require(chunk>0&&chunk<=0x1000000);break;
    case 5:ack=Math.max(16384,Math.min(1250000,d.readInt()/2));break;
    case 4:if(d.readUnsignedShort()==6)send(4,0,integer(7,d.readInt()));break;
    case 17:d.readByte();command(d);break;
    case 20:command(d);break;
    case 9:require(published);avc(raw,p.time&0xffffffffL);break;
    default:break;
   }
  }
 }
 static byte[] integer(int v)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();new DataOutputStream(b).writeInt(v);return b.toByteArray();}
 static byte[] integer(int tag,int v)throws IOException{ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);o.writeShort(tag);o.writeInt(v);return b.toByteArray();}
 void send(int type,int stream,byte[] data)throws IOException{
  int cs=type<7?2:3;
  out.writeByte(cs);tri(out,0);tri(out,data.length);out.writeByte(type);out.writeInt(Integer.reverseBytes(stream));
  for(int i=0;i<data.length;i+=128){if(i!=0)out.writeByte(192|cs);out.write(data,i,Math.min(128,data.length-i));}out.flush();
 }
 static String str(DataInputStream d)throws IOException{int n=d.readUnsignedShort();require(n<=8192);byte[] s=new byte[n];d.readFully(s);return new String(s,StandardCharsets.UTF_8);}
 static Object decode(DataInputStream d,int depth)throws IOException{
  require(depth<7);
  int type=d.readUnsignedByte();
  switch(type){
   case 0:return d.readDouble();case 1:return d.readBoolean();case 2:return str(d);
   case 5:case 6:return null;
   case 8:d.readInt(); // ECMA array, same terminator as object
   case 3:{
    Map<String,Object> m=new HashMap<>();
    for(int i=0;i<128;i++){String k=str(d);if(k.length()==0){require(d.readUnsignedByte()==9);return m;}m.put(k,decode(d,depth+1));}break;
   }
   case 10:{int n=d.readInt();require(n>=0&&n<256);for(int i=0;i<n;i++)decode(d,depth+1);return null;}
  }
  throw new IOException("AMF");
 }
 static void encode(DataOutputStream o,Object a)throws IOException{
  if(a==null)o.writeByte(5);
  else if(a instanceof Number){o.writeByte(0);o.writeDouble(((Number)a).doubleValue());}
  else if(a instanceof String){o.writeByte(2);o.writeUTF((String)a);}
  else {Object[] pairs=(Object[])a;o.writeByte(3);for(int i=0;i<pairs.length;i+=2){o.writeUTF((String)pairs[i]);encode(o,pairs[i+1]);}o.writeShort(0);o.writeByte(9);}
 }
 void reply(int stream,String name,double tx,Object args,Object result)throws IOException{
  ByteArrayOutputStream b=new ByteArrayOutputStream();DataOutputStream o=new DataOutputStream(b);
  encode(o,name);encode(o,tx);encode(o,args);encode(o,result);send(20,stream,b.toByteArray());
 }
 void command(DataInputStream d)throws Exception{
  String cmd=(String)decode(d,0);double tx=(Double)decode(d,0);
  if("connect".equals(cmd)){
   require(!connected);Object opts=decode(d,0);require(opts instanceof Map);
   String app=String.valueOf(((Map<?,?>)opts).get("app"));require("live".equals(app)||"live/".equals(app));
   send(5,0,integer(2500000));byte[] win=Arrays.copyOf(integer(2500000),5);win[4]=2;send(6,0,win);
   reply(0,"_result",tx,new Object[]{"fmsVer","FMS/3,5,7,7009","capabilities",31},
     new Object[]{"level","status","code","NetConnection.Connect.Success","description","Connected","objectEncoding",0});
   connected=true;return;
  }
  require(connected);
  switch(cmd){
   case "createStream":reply(0,"_result",tx,null,1);break;
   case "releaseStream":case "FCPublish":case "_checkbw":reply(0,"_result",tx,null,null);break;
   case "publish":
    decode(d,0);Object key=decode(d,0);if(!secret.equals(key))throw new IOException("key");
    require(!published);published=true;send(4,0,integer(0,1));
    reply(1,"onStatus",0,null,new Object[]{"level","status","code","NetStream.Publish.Start","description","Receiving"});break;
   case "deleteStream":case "closeStream":case "FCUnpublish":throw new EOFException();
  }
 }
 static byte[] unit(DataInputStream d,int n)throws IOException{
  require(n>0&&n<=d.available());byte[] block=new byte[n+4];block[3]=1;d.readFully(block,4,n);return block;
 }
 void avc(byte[] raw,long dts)throws Exception{
  if(raw.length<5)return;
  if((raw[0]&15)!=7||(raw[0]&128)!=0)throw new IOException("avc");
  int cts=(raw[2]<<16)|((raw[3]&255)<<8)|(raw[4]&255);
  DataInputStream d=new DataInputStream(new ByteArrayInputStream(raw,5,raw.length-5));
  if(raw[1]==0){
   d.readInt();nlen=(d.readUnsignedByte()&3)+1;int ns=d.readUnsignedByte()&31;require(ns>0);
   byte[] sps=unit(d,d.readUnsignedShort());for(int i=1;i<ns;i++)unit(d,d.readUnsignedShort());
   require(d.readUnsignedByte()>0);byte[] pps=unit(d,d.readUnsignedShort());
   video.config(sps,pps);
  }else if(raw[1]==1){
   ByteArrayOutputStream b=new ByteArrayOutputStream(raw.length);
   int count=0;while(d.available()>0){require(++count<=2048);int n=0;for(int j=0;j<nlen;j++)n=n*256+d.readUnsignedByte();b.write(unit(d,n));}
   if(b.size()>0)video.picture(b.toByteArray(),(dts+cts)*1000,(raw[0]&0xf0)==16);
  }
 }
}
