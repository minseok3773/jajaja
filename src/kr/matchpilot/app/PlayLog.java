package kr.matchpilot.app;
import java.util.*;
// Board letters and chosen moves only. Kept in memory and shared only when the user asks.
final class PlayLog {
 static final int LIMIT=300;
 final ArrayDeque<String> lines=new ArrayDeque<>();
 void add(String line){lines.add(line);while(lines.size()>LIMIT)lines.remove();}
 static String board(char[] b,int cols){
  StringBuilder s=new StringBuilder();
  for(int i=0;i<b.length;i++){if(i>0&&i%cols==0)s.append('/');s.append(b[i]);}
  return s.toString();
 }
 static String cell(int i,int cols){return (i/cols+1)+","+(i%cols+1);}
 void move(char[] b,int cols,Logic.Move m){add("수 "+board(b,cols)+" "+cell(m.a,cols)+">"+cell(m.b,cols)+" "+Logic.tags[m.id]);}
 void after(char[] b,int cols){add("후 "+board(b,cols));}
 String text(String version){return "매치파일럿 "+version+" 플레이 기록\n"+String.join("\n",lines);}
}
