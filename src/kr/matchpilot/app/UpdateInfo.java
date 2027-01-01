package kr.matchpilot.app;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
// The published version list and the download. Nothing about the phone or the user is sent.
final class UpdateInfo {
 static final String HOME="https://raw.githubusercontent.com/minseok3773/jajaja/refs/heads/";
 static final String[] PLACES={HOME+"claude/sleepy-edison-pr4nz4/downloads/",HOME+"main/downloads/"};
 static final int MOST=20*1024*1024;
 final String place,name,file,sha,note;final int code,size;
 private UpdateInfo(String place,int code,String name,String file,int size,String sha,String note){this.place=place;this.code=code;this.name=name;this.file=file;this.size=size;this.sha=sha;this.note=note;}
 static UpdateInfo parse(String place,String text){
  Map<String,String> m=new HashMap<>();
  for(String l:text.split("\\r?\\n")){int i=l.indexOf('=');if(i>0)m.put(l.substring(0,i).trim(),l.substring(i+1).trim());}
  try{
   int code=Integer.parseInt(m.getOrDefault("code","")),size=Integer.parseInt(m.getOrDefault("size",""));
   String name=m.getOrDefault("name",""),file=m.getOrDefault("file",""),sha=m.getOrDefault("sha256","");
   if(code<1||size<1||size>MOST||!name.matches("[0-9.]{1,20}")||!file.matches("MatchPilot-[0-9.]{1,20}\\.apk")||!sha.matches("[0-9a-f]{64}"))return null;
   return new UpdateInfo(place,code,name,file,size,sha,m.getOrDefault("note",""));
  }catch(NumberFormatException e){return null;}
 }
 static byte[] get(String address,int most)throws IOException{
  HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
  c.setConnectTimeout(8000);c.setReadTimeout(15000);c.setUseCaches(false);
  try{
   if(c.getResponseCode()!=200)throw new IOException("HTTP "+c.getResponseCode());
   try(InputStream in=c.getInputStream()){
    ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[16384];int n;
    while((n=in.read(b))>0){out.write(b,0,n);if(out.size()>most)throw new IOException("size");}
    return out.toByteArray();
   }
  }finally{c.disconnect();}
 }
 // The newest version any place offers. Fails only when no place could be read.
 static UpdateInfo newest(String[] places)throws IOException{
  UpdateInfo best=null;
  for(String p:places){
   try{UpdateInfo i=parse(p,new String(get(p+"latest.txt",8192),StandardCharsets.UTF_8));if(i!=null&&(best==null||i.code>best.code))best=i;}
   catch(IOException ignored){}
  }
  if(best==null)throw new IOException("no list");
  return best;
 }
 boolean matches(byte[] data){
  try{
   StringBuilder s=new StringBuilder();for(byte b:MessageDigest.getInstance("SHA-256").digest(data))s.append(String.format("%02x",b));
   return data.length==size&&s.toString().equals(sha);
  }catch(java.security.NoSuchAlgorithmException e){return false;}
 }
 byte[] download()throws IOException{byte[] d=get(place+file,MOST);if(!matches(d))throw new IOException("damaged");return d;}
}
