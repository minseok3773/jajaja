package kr.matchpilot.app;
import java.util.*;

// User-registered block examples. Each example is only a 7x7 colour grid, never a screenshot.
final class Shapes {
 static final int SIZE=147,LIMIT=4;
 static final double MATCH=24,SAME=12;
 private static final String HEADER="1";
 // Ready-made examples measured on received frames: rocket across, rocket down, propeller, TNT, light ball, lotus pot,
 // wooden log, the four common colours and the diving helmet,
 // then the six cells of the closed 3x2 shop,
 // the carved horse, the half-carved log, and the brown room wall (only to keep it apart from logs),
 // the green chest, the grey safe, the blue sack (not a blue block) and the four cells of the tube box,
 // the emptied chest, its pink floor, the bear, the purple globe, the snow globe and the opened safe.
 // The middle of some was hidden by the app's own marker, so "--" leaves those points out.
 private static final String READY=
  "1;R7585b7d3b254dca1158f8fb6ae7f51e6b41e6e7ab74b56a3e4c846c7920cd42e30c34e1ee8cd13545ca37883cce5c92ebf7b09d42b34c8452de8d305717ac58b91cfe6ca28bf6c07e6555ac0462be8d9058088d3525ca1de981ec1670a9f0a0db4321bde9b03444c9428356cd48228c95f0a950708b13613e8810828307053628aa9612bb759067e89ae7d4f38cb620846517b"+
  ";R7b88bd5a659c7e87bf646caa5e68aa495596445583a57951ac8856ac9159a99a4fab9058b09558b08b56af6b2fdc8012e3910fe3af12e5b01fddab19c988228698c3cb262bc32626e35e66ad0e10ac090a9495bacc7b3ada6225c54a1fcf592bbf4214ce5722ce8227a66430de8a14e69d0ee7c00ce5ba0ce5bc1bbf85215e6a962830602f376a5e669d4a5588424d847884af"+
  ";P9398a8bc7c13e8ac1c8b422f42529829357e8798c8981717a71222e2be1b35408743529e263672ca903aeacd3bebda33eadb2a4c569a213070222f6bb66c328a3d07e8d7349b1e26e9dd42d8c75ae1d572d7b12c80787feae13ac52f48d88060e6b21d942c1eae3221737fa2c3870de9e14bd1902cad6503e6b71acb68408495c2553f2e935207a86902c4860f975303a65f02"+
  ";Tb30e09fff8a7f4df7b9f5224f1b170c55a33a30a03c2170df7d292a6642ee95b4eea3f39cf312cbb1710bc14099e261e------------------a4221bb3130ff39218a78221------------------83651cf39115ff8c1cd38d1d------------------50302efd8d1cb02b07ed8b2a9974454644239d8046f59b2da42705d62214ba312dde2013ee2c17d71e1abf2e2ec51e1b"+
  ";L4797cbb7322ab70a0cfadc3ef9ec17ea9923d16428a41d1ae05c21cb453cc19837deb518f5be2fc96950a41817b33018------------------b4191ef6a66972b52040942e------------------46171e980507837a2f2c960c------------------70905b891606d7495cac1423a60c19710d1d766d6c1e8ced922c345b364d95190f9b1407920a128d100884212e961616"+
  ";X412597432a945639ad6646b4593ba84229933e27935a3fb57088625f79465e554fa1757b4f5e595541a05a3eb75e8239------------------61991b53408e7a759b2e5912------------------2d56114e41716f52c53e5432------------------54791e6b58b2432c96573cb3694dc2403680674cbe5b3eb647309bd59f5865466f49295f46276246255d674979cc9e5e"+
  ";Xcb6a44be754caf5c2db16a41af6131b75d32b4553198421e974220ae5328703825ad552ba84c24903b1b95411f9b4523------------------a44c24903b1b98401e783e27------------------8b4124903c1d9b4421a74d22------------------9f431b923b1d9d4220a74b22b95426a0512ab757279f401a963d1b9b411da94a20b85327b75324b854278f3210903918"+
  ";r844d69e12f2ede6667e35d5ee15a5ada2f2ec8292ae42f30e34544e46c6de46563e36261dc4241e52d2cb70b08c2312dbc3b39be3b3ac53f3ebc2c28bc1110a31514c82620c81410c61410c61410b5100caf0c098288b1af0c08c0120ec4120ec1130fb10c08ad626e859bc77e2633c82826bf100bc01310a3242a879ac8849bc68698c89b191ac10e0bb70c098d97c2889ac8"+
  ";b076ae90352d21279e91f7de60b7ae60b4ec80c69d50761f40b70e90876fe1382fc0478f9186aed0163f00b5de9016cfc------------------026bfa025ff21551bf12439b------------------0c367c1052d50c5cdf0569ec------------------0661d4025ceb0c5ceb016af90771eb04336c076cdf006bfb055cec0753de0065f80071fe0077fe0171ff0066f60255e7"+
  ";g94a8db8fa7d527c92d58e44d21d81f10c4136ca99c8ca8d022963110c71527b5321ed7250cc61303a10212bb1a1acd24------------------0abd1400960107b80e0a7c1d------------------08691517ce2004b41008c111------------------0ac81601b609078c1300a50b22c02a118b1d04c70d01c20700ac058ca1d0487d6b21c72709931504ad0e06ad11018b06"+
  ";y95a8d8fdc730ffc80fffc50bffb40ced9c239da6c3e7c265fdd911f2c309c0831bf09a0efeb518e89e21ea9f0cfabf1b------------------e58a08e38509feb510b39921------------------efa30bf99c07ffae0ffdd10a------------------ffaa01f79c03fea20dfec703ffdc11ccb626fdb404fca402ec8e02f79211fab600f9bd04f9c31df3b808f6ac01ec9201"+
  ";Xd9641efc8536fed942f8f05bfee147f98435dc651dcc5b15ffb0138cab7f68b8e36ab1d0fbb908d25b0ef6a31cf9b91a------------------f4c50fbd510fcf7114b1731f------------------db8d11bd4f14a04721ac4a08------------------b24301b14b257a29099339179e3b17592718973d17983813943f14844931e69f19f6c616fcee1af6cb16d7900e733e29"+
  ";Xab1d51ab1c51ae1f54e3cdb8e7d1bce7d2bbe4d4bead194fad1950ae1a51cfbeafe7d2bde9d4bfe5d6bfa61f4ea01e4c------------------d7bea78469600d1753302c61------------------362e6140326b1a2e6b5444a5------------------5f49a8604ba809225e7261ba7666be413c7b7c6abe816bc5806cc40a235b362a8335297d352a7c392a843a2b873b2c87"+
  ";Xc02862fcb7c4ead7c8ebd8c9ebd8c7954553b9285dc21c5cfcb4c8ecd9c8d4c7baecd9ca8b3949b91d5c9c1a53462c41------------------3f2440a11f5445376c362f59------------------41336348376c6d53ab6f56ab------------------6f56ab6b54aa8570c48570c6816ac2453d7d806bbf856dc7866fc9403395403295433494443596443496423296433394"+
  ";Xe6cebce5d0bbe4cfbae3cdb8b02a5ab02959ae2a5ae9d1bfe6d2bae6d1bacebcada91c50ae1b52ac19518a7174dbc1aa------------------a52053a621523f326a2a2956------------------3c32701b2a6f634da85e4aa5------------------5744a81f3c817e6ac37c69c37b6ac0403b797566bb6754ac25448b3f2e8e372c87372c86342a7f34287d3a2d81224a8b"+
  ";X122866624ec55e49c0624dc36851c86b54cb6e57cd2e3d8c795fd97d5edd8164dd8667e28a6be48c6de31228693f2a99------------------432fa64b2fa5132965413688------------------4e409a5b47b4273b847e62d9------------------906fe59473e514307da68aeda891ec35346ca18dddb499f2b59bf24b7dcd223c8e1b39891838881b398c1a3888193787"+
  ";X614ec1585db8745ed9755fda7c60dd5566b9715dd0486aaefabb1bf9da18f5db1efcd917e39e06535aa74e38a34d368c------------------4e368b523ba55f4ab93c337b------------------483b8b6249b8a37de9a181e5------------------a181e3a180e9c0a1f4bea1f4b79dec3b376ba792dfbea2f5bea0f518398c18398f15399015398f173a9016398e16388b"+
  ";X6d55cc6d53cc6950c8634bc45f49c16954cc254f988c6ee3896ae18667e17e64dc7d5fdf795edc2954a04f30a3442ea2------------------3d29982a569e5e46b63f3685------------------4f42a22f54979271e38d6fdf------------------7f63db2c559eb99bf3b399f2ad96ec35346c9a89dd9e85e62f58aa1b378d1b39891c39891c398a1d398b2c45942458ac"+
  ";X9d4323f7c18dffe5adf2d6a5fee4acfcdca5a6673ba8491ff7d19afbdca9525048ded7abdbbd8dd1a677963b14f5d19e------------------e49b48b16422a6532dddc69d------------------c8b796dfc18da84b25ffe8b4------------------c7a075b59068aa4a21f8c48ffcd99ff8e7b4fff0b7fde1a9904d21a5471fad4d23b5592ba45324ac6b3a90370e8d3918"+
  ";Xb55430f5cd9ffde2b3fae1b0f9ddacefcfa099421e96411ef5cba0ffe6b5beac8efee9b7eccc9c9c451fa14824eebf90------------------e5c2919a431ca84d26bc9b80------------------cbb28c9b4321a44620a3431a------------------b07a4fa24826a0461faa4a1fb451288b4b2fae57289a3e15933c1b9d411cab4a20b75325b65124b85423903710923b1c"+
  ";?83463384473483463381442f7d42307b422f7b422f8347318349357b46363222257141327d42307b422f8347317d4936------------------693d327b422f844732563631------------------3926277c422e844732824937------------------7643327c422e844932844a368247345836307f453381442f80432e844833844a3484473482453282453280452f80432e"
  +";X33b99718a8830878561d85640a6e4d10ab8520b58e0ba07a049a740372500b7b55046c4704a179039870068563058463598b54cc7e283e5b2004876205835e005d40376f4ad96d57f474a9be42420f5335015d3f0153380c482bbe5224d03775de7356054c3200513607916d048e6a07512fe9a0411c4c2d09916d058562047e5d05836200573a034e320b5339078261067457"
  +";Xa7c0e38497bb8496b98495b98296ba8a9cc23d527e7c8db08f969eae973a7c6044e0c3517c8cab6c7da0737f9d8f702196a8d2798cb3596e9cdfb33d697a9c6d6e6e53434b7587ae7487af6577a2d8b6706879996775907952294b546d6d7ba229304ba76d2a65789b6e7da05a5c6b74523840352e98683d7278945969863b4e745b688759668257637d5867845260834f648c"
  +";X1e2ca1697bf7879bfe5f7df0849cfe5266df1a229d4357e06c82fa91a9fc7590e893acfc6379f22f45ce1e32be556fef4d6ae04769e44d6ae64862e41a31bb1625a02640ca2241d12847d62241cf1a35c11625a51a26941c36be2642d41530b82641d41f38c5172793a5633a2a295e222b8bcab6962f2f7a453d6abc7e523e3893522925ad7034c57f18d18b19572929393ba0"
  +";X183270652e2867381e6c3b2449343770342a6937200c1f3ce28f0beab727df8d09763a13f3b422e3a20916214af43f3fee3c3aee262535282c2bc52536d22f17234bf53d3cf13c3aef252338282e2bc72536d32818234bf63d3cf53b39f2242338272f2dc72638d32817234bf73c3cf43b39f2242337272e2dc62231c9273b5373a63e48b93a42a72f364a55692d872ee9bd31"
  +";X693b236b38234d31276e302c67341c6b3b2624335ee7c62bdd8e03793508eaa121e6ac19df8806291c1b408ff11376f50a2750fcc72cfdd432f7b916212237408ff21675f60b2757fdc727fed532fab91920223a3d8ef01774f50d2959fdc926fed731f9b81821223a3b87e01774f50d2959fcc826fdd630f7b61621223af6b5331a5aa63b567fa29533b8a747947721455476"
  +";X314767465d7d4354724662843f5c7ed39634cb9e64151f43ba3132bc3130b01c1a2c1f261a6914d3962617234df13c3bf23938eb222037282f2aba262ca32419234df13b3bf23938ec232236282f2bc22334cb2b15214bed3837ec3934e9211e35252b2dbf2334cc28162445f08e60f48867f085469d592380c0368bcb3b2b4b897c561c9b761c6c49162b253591621da17016"
  +";Xc09e7baa6c0e475d7d45628437506b425d7a2b3f5eda911a134486092042bf9724c2a62dbf8f141d1e34366cb21a71e60c2b5bfac429f7d230f5b5192020393c89e61671ed0d2b5ff8c126f5d02df0b01320203a3b88e91570e70a2758f6bf24f3ce2bedad101f1f3893b2a6929c85965213edb12bedc431e29e182e1e23a07c237c52162b232a885e19a072196f480e435287"
  +";X33cda61db69017ae8812ab8413aa8513ab8514ac860eaa8205a37a0b8b6d02393a088e6e059f77019670049c750b876a------------------018f69018b6703956e065247------------------078765048664048f6a038c68------------------038663058463058a67008864048664058463028563078766068260038462028663058260058160048160068664057557"
  +";X41a4919f4f6fc4648ab55274c462878e46614c958aad3a60da4c81e06a9c442845b74c7bcd436fb22e55c6406fdc568a------------------cf4574b73059bb345ca0436d------------------be4472ab254db8355cc43863------------------b92c56b02c509c2b4cb72c55c93969c43968be305eb2284fa1234439625ca0274aa625499b1b3fa6254b971e41716f73"
  +";Xd3dcd88e643bde9005d55234df9103b8937be7dddcdcc5c3e1d4cedcd3cd393f42bfb7b2dbc9c7e1c6bf804a59d9d0cc------------------dccfc74713219b5772969296------------------d7c9c84e1c2ea8647d9f908a------------------a29088803d51ef5087d07594cfc1c1b09594d8c7c4b25d73ea52903a6258c5426af360949f5868992845cb3e7972676b"
  +";Xe59fe7e781fee58cffcb6affec74ffe970fede62f6e974fdfeb1fe735187362758944ea2e379f9df68ffde6dfea25bc2------------------c155f8a548f7bc58fb64389d------------------9d48ee8e40e09447f4b060fa------------------7238c69647e5b457b57e42ca7342cf8854dd6038b86f39b2e6a8ea863012e17e17f2b11df6d421ebac16c55e0e681b12"
  +";Xa9dbee86c9ed92cec960b9d063d0ef91d8fb419ac095d2e8b9babba4b0911333523c7ba699c0c692cffd89c4cb709183------------------99ceae6bbcd86bbefe35667c------------------6a819f578fa64e81cf5a9fe3------------------517798435b9b543e6b5a66b28e9be76f83ce6e7bc64d4c98a89cd09c3d1ceb8615f6b718fadb20edb50bce6c0c6f1b13"
  +";X1b304a21344d203d5718465c1a3c561b2b453e53792c3e5825486c10495e093b4f0f9eb11cbcce1d29422b4d672c7990------------------038f9c1d2c4b5ab9ca054f65------------------02919f1f314f11768002bdd1------------------0b9eaa1e33520e586102aebd04a1b50394a1019fae01828e21334e2a456717394e0d324108303c08303b0e3b4f48618a";
 // Accepted distance for each example above. The nearest one wins. Live frames are sampled more coarsely
 // than screenshots, so grainy pieces such as logs need room.
 private static final double[] READY_LIMIT={55,55,60,48,55,40,38,50,50,50,50,40,40,40,40,40,40,40,50,42,34,50,48,58,50,50,50,50,34,34,34,34,34,28};
 static final Shapes ready=new Shapes(99);
 static{ready.load(READY);}
 static final class Shape {
  final char kind;final float[] data;
  Shape(char kind,float[] data){this.kind=kind;this.data=data;}
 }
 final ArrayList<Shape> list=new ArrayList<>();final int max;
 Shapes(){this(LIMIT);}
 Shapes(int max){this.max=max;}
 int size(){return list.size();}
 void clear(){list.clear();}
 private Shape nearest(float[] f,double low){
  Shape best=null;
  for(Shape s:list){double d=Logic.dist(f,s.data);if(d<low){low=d;best=s;}}
  return best;
 }
 // Zero means that no registered example is close enough.
 char find(float[] f){Shape s=nearest(f,MATCH);return s==null?0:s.kind;}
 // Measured examples go first: a label saved on the wrong cell must not turn a red block into a light ball.
 static char known(float[] f){return known(f,99);}
 static char known(float[] f,double cap){
  Shape s=ready.nearest(f,cap);
  if(s!=null&&Logic.dist(f,s.data)<READY_LIMIT[ready.list.indexOf(s)])return s.kind;
  return pebbles(f)?'X':0;
 }
 // The purple pebble pile has no repeating picture. It is purple all over, with blue-violet and pink
 // pebbles side by side and dark gaps. A plain purple block has a single hue.
 // Pebbles that partly uncovered the green stone still count.
 static boolean pebbles(float[] f){
  int n=0,stone=0,purple=0,violet=0,pink=0;double sum=0,square=0;
  for(int i=0;i<f.length;i+=3){
   double r=f[i],g=f[i+1],b=f[i+2],hi=Math.max(r,Math.max(g,b)),lo=Math.min(r,Math.min(g,b)),q=hi-lo,light=(r+g+b)/3;
   n++;sum+=light;square+=light*light;
   if(g==hi&&q>=hi*.25&&hi>64&&hi<191&&b>=r&&(b-r)/q>=.25&&(b-r)/q<=1.08)stone++;
   if(hi<90||q<hi*.25||g>lo)continue;
   double hue=(b>=r?4+(r-g)/q:6-(b-g)/q)*60;
   if(hue<235||hue>335)continue;
   purple++;if(hue<268)violet++;else if(hue>=280)pink++;
  }
  if(purple>=n*.28&&stone>=n*.1&&purple+stone>=n*.72)return true;
  double mean=sum/n;
  return purple>=n*.86&&violet>=n*.1&&pink>=n*.06&&square/n-mean*mean>=400;
 }
 // The latest label wins for the same picture. Other examples of a kind stay, up to max.
 void add(char kind,float[] f){
  list.removeIf(s->Logic.dist(f,s.data)<SAME);
  int n=0;for(Shape s:list)if(s.kind==kind)n++;
  if(n>=max)for(Iterator<Shape> it=list.iterator();it.hasNext();)if(it.next().kind==kind){it.remove();break;}
  list.add(new Shape(kind,f.clone()));
 }
 // Remove every example that currently claims this cell.
 boolean forget(float[] f){return list.removeIf(s->Logic.dist(f,s.data)<MATCH);}
 String save(){
  StringBuilder out=new StringBuilder(HEADER);
  for(Shape s:list){
   out.append(';').append(s.kind);
   for(float v:s.data){int n=Math.max(0,Math.min(255,Math.round(v)));out.append(Character.forDigit(n>>4,16)).append(Character.forDigit(n&15,16));}
  }
  return out.toString();
 }
 // Damaged entries are skipped so that a bad preference can never stop the app from opening.
 void load(String text){
  list.clear();if(text==null)return;
  String[] parts=text.split(";",-1);if(!parts[0].equals(HEADER))return;
  for(int i=1;i<parts.length;i++){
   String p=parts[i];if(p.length()!=1+SIZE*2||Logic.codes.indexOf(p.charAt(0))<0)continue;
   float[] f=new float[SIZE];boolean ok=true;
   for(int n=0;n<SIZE&&ok;n++){
    if(p.startsWith("--",1+n*2)){f[n]=Float.NaN;continue;}
    int a=Character.digit(p.charAt(1+n*2),16),b=Character.digit(p.charAt(2+n*2),16);
    ok=a>=0&&b>=0;f[n]=a*16+b;
   }
   if(ok)add(p.charAt(0),f);
  }
 }
 char[] read(float[][] samples,char[] base){
  char[] board=new char[samples.length];boolean[] fixed=new boolean[board.length];
  for(int i=0;i<board.length;i++){
   char k=known(samples[i]);
   // Night sky beside the board has the colour of a blue block. A real one was also found as a blob.
   if(k=='b'&&base!=null&&base[i]=='?')k=0;
   if(k==0)k=find(samples[i]);
   if(k!=0){board[i]=k;fixed[i]=true;continue;}
   if(base!=null)board[i]=base[i];
   else{int c=Logic.color(samples[i]);board[i]=c<0?'?':Logic.codes.charAt(c);}
  }
  if(base!=null)genuine(samples,board,fixed);
  exclude(samples,board,fixed);
  return board;
 }
 // The game's hint makes power pieces wobble and glow until they match nothing. Keep the last reading then.
 static void keepPower(char[] board,char[] was,float[][] samples){
  if(was==null||was.length!=board.length)return;
  for(int i=0;i<board.length;i++)if(Logic.power(was[i])&&(board[i]=='X'||board[i]=='?')&&known(samples[i])==0)board[i]=was[i];
 }
 // True when the cell shows the block picture of that colour. Real blocks stay below 47 on received
 // frames, and obstacles of the same colour start at 57.
 static boolean block(float[] f,char color){
  for(Shape s:ready.list)if(s.kind==color)return Logic.dist(f,s.data)<50;
  return false;
 }
 // Once enough real blocks are on the board, a coloured cell with another picture is an obstacle.
 static void genuine(float[][] samples,char[] board,boolean[] fixed){
  int real=0;for(int i=0;i<board.length;i++)if(Logic.basic(board[i])&&block(samples[i],board[i]))real++;
  if(real<8)return;
  for(int i=0;i<board.length;i++)if(!fixed[i]&&Logic.basic(board[i])&&!block(samples[i],board[i])){board[i]='X';fixed[i]=true;}
 }
 // Ordinary blocks of one colour share one picture. A cell far from that picture is probably
 // a power piece or a covered block, so leave it out until the user registers it.
 static void exclude(float[][] samples,char[] board,boolean[] fixed){
  for(int c=0;c<5;c++){
   char color=Logic.codes.charAt(c);int n=0;
   int[] cells=new int[board.length];
   for(int i=0;i<board.length;i++)if(board[i]==color&&!fixed[i])cells[n++]=i;
   if(n<5)continue;
   float[] middle=new float[SIZE],column=new float[n];
   for(int k=0;k<SIZE;k++){
    for(int i=0;i<n;i++)column[i]=samples[cells[i]][k];
    Arrays.sort(column);middle[k]=column[n/2];
   }
   double[] far=new double[n];for(int i=0;i<n;i++)far[i]=Logic.dist(samples[cells[i]],middle);
   double[] sorted=far.clone();Arrays.sort(sorted);
   double limit=Math.max(40,sorted[n/2]*2.5);
   for(int i=0;i<n;i++)if(far[i]>limit)board[cells[i]]='?';
  }
 }
}
