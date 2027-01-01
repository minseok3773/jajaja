package kr.matchpilot.app;
import com.sun.net.httpserver.HttpServer;
import java.net.*;
import java.nio.file.*;
import java.util.*;
// With an argument it reads the published list instead, downloads the file and compares it.
public class UpdateCheck {
 static void ok(boolean b,String s){if(!b)throw new AssertionError(s);}
 static String list(int code,String file,int size,String sha){return "code="+code+"\nname=9.9.9\nfile="+file+"\nsize="+size+"\nsha256="+sha+"\nnote=a=b\n";}
 public static void main(String[] a)throws Exception{
  if(a.length>0){UpdateInfo i=UpdateInfo.newest(UpdateInfo.PLACES);System.out.println("published "+i.name+" code "+i.code+", "+i.download().length+" bytes verified");return;}
  byte[] apk=new byte[50000];new Random(3).nextBytes(apk);
  StringBuilder s=new StringBuilder();for(byte b:java.security.MessageDigest.getInstance("SHA-256").digest(apk))s.append(String.format("%02x",b));String sha=s.toString();
  for(String bad:new String[]{"","code=x",list(0,"MatchPilot-9.9.9.apk",5,sha),list(5,"../other.apk",5,sha),list(5,"MatchPilot-9.apk?x=1",5,sha),list(5,"MatchPilot-9.apk",5,"00"),list(5,"MatchPilot-9.apk",99999999,sha)})ok(UpdateInfo.parse("",bad)==null,bad);
  Map<String,byte[]> files=new HashMap<>();
  files.put("/a/latest.txt",list(7,"MatchPilot-9.9.9.apk",apk.length,sha).getBytes("UTF-8"));files.put("/a/MatchPilot-9.9.9.apk",apk);
  files.put("/b/latest.txt",list(8,"MatchPilot-9.9.9.apk",apk.length,sha).getBytes("UTF-8"));byte[] broken=apk.clone();broken[100]++;files.put("/b/MatchPilot-9.9.9.apk",broken);
  HttpServer h=HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
  h.createContext("/",e->{byte[] d=files.get(e.getRequestURI().getPath());e.sendResponseHeaders(d==null?404:200,d==null?-1:d.length);if(d!=null)e.getResponseBody().write(d);e.close();});h.start();
  try{
   String base="http://127.0.0.1:"+h.getAddress().getPort()+"/";
   UpdateInfo i=UpdateInfo.newest(new String[]{base+"none/",base+"a/"});ok(i.code==7&&i.note.equals("a=b")&&Arrays.equals(i.download(),apk),"download");
   i=UpdateInfo.newest(new String[]{base+"a/",base+"b/"});ok(i.code==8,"newest");
   try{i.download();throw new AssertionError("broken file accepted");}catch(java.io.IOException e){ok("damaged".equals(e.getMessage()),"reason");}
   try{UpdateInfo.newest(new String[]{base+"none/"});throw new AssertionError("missing list");}catch(java.io.IOException expected){}
  }finally{h.stop(0);}
  System.out.println("PASS update list, newest version, damaged and missing files");
 }
}
