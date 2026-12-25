package kr.matchpilot.app;
import java.io.*;
import java.net.*;
public class ReceiveCheck implements Ingest.Video {
 int count=0;FileOutputStream out;
 public void config(byte[] a,byte[] b)throws IOException{out.write(a);out.write(b);}
 public void picture(byte[] b,long pts,boolean key)throws IOException{out.write(b);count++;}
 public static void main(String[] args)throws Exception{
  ReceiveCheck t=new ReceiveCheck();
  try(ServerSocket s=new ServerSocket(0,1,InetAddress.getByName("127.0.0.1"));FileOutputStream f=new FileOutputStream("out/check.h264")){
   t.out=f;s.setSoTimeout(8000);
   for(boolean valid:new boolean[]{false,true}){
    String url="rtmp://127.0.0.1:"+s.getLocalPort()+"/live/"+(valid?"12345678":"badkey");
    Process p=new ProcessBuilder("ffmpeg","-v","error","-f","lavfi","-i","testsrc2=size=720x1280:rate=30","-f","lavfi","-i","anullsrc","-c:a","aac","-t","3","-c:v","libx264","-preset","ultrafast","-g","30","-b:v","5000k","-pix_fmt","yuv420p","-f","flv",url).redirectError(ProcessBuilder.Redirect.INHERIT).start();
    try(Socket c=s.accept()){
     c.setSoTimeout(5000);
     new Ingest(c,"12345678",t).receive();
    }catch(EOFException e){if(!valid)throw e;}
    catch(IOException e){if(valid||!"key".equals(e.getMessage()))throw e;}
    int result=p.waitFor();if(valid?(t.count!=90||result!=0):t.count!=0)throw new AssertionError();
    System.out.println(valid?"received 90 frames":"rejected wrong key");
   }
  }
 }
}
