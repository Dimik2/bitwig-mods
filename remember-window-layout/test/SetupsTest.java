package io.github.badwor7h.rememberwindowlayout;
import io.github.badwor7h.rememberwindowlayout.Setups.*;
import java.util.*;
public class SetupsTest {
  static void eq(Object a,Object b){ if(!Objects.equals(a,b)) throw new AssertionError(a+" != "+b); System.out.println("ok"); }
  public static void main(String[] x){
    Rect mac=new Rect(0,0,1728,1117), ext=new Rect(1728,-300,2560,1440), extLeft=new Rect(-2560,0,2560,1440);
    Rect n=new Rect(100,80,1200,800), full=new Rect(0,37,1728,1080);
    Setup one=new Setup("Single Display (Large)|;/",List.of(mac),List.of(new Window(0,'M',n,full)));
    Setup two=new Setup("p",List.of(mac,ext),List.of(new Window(1,'N',new Rect(1800,-200,900,700),new Rect(1800,-200,900,700)),new Window(0,'M',null,full)));
    List<Setup> l=List.of(one,two);
    eq(Setups.parse(Setups.format(l)),l);
    eq(Setups.parse("junk;"+Setups.format(l)+";p|1,2|0:N"),l);
    eq(Setups.parse(""),List.of());
    eq(Setups.find(l,"p",List.of(mac)),null);
    eq(Setups.find(l,one.profile(),List.of(mac)),one);
    // same monitors, other one now left and listed first
    Setup r=Setups.find(l,"p",List.of(extLeft,mac));
    eq(r.windows().get(0),new Window(0,'N',new Rect(-2488,100,900,700),new Rect(-2488,100,900,700)));
    eq(r.windows().get(1).display(),1);
    eq(Setups.find(l,"p",List.of(mac,new Rect(1728,0,1920,1080))),null);
    // maximized opens smaller, keeps its normal size
    eq(Setups.opening(one.windows().get(0),one.displays()),n);
    eq(Setups.opening(two.windows().get(1),two.displays()),new Rect(173,112,1382,893));
    eq(Setups.opening(new Window(0,'M',full,full),List.of(mac)),Setups.smaller(mac));
    eq(Setups.opening(new Window(0,'N',full,full),List.of(mac)),full);
    eq(Setups.onScreen(new Rect(1500,900,800,600),0,List.of(mac)),new Rect(928,517,800,600));
    eq(Setups.window(0,'M',full,new Window(0,'N',n,n)),new Window(0,'M',n,full));
    eq(Setups.window(1,'M',full,new Window(0,'N',n,n)).normal(),null);
    // a window for each of two monitors, one above the other
    Rect in=new Rect(0,0,3456,2234), out=new Rect(-168,-2160,3840,2160), onOut=new Rect(-168,-2100,3840,2100), onIn=new Rect(0,66,3456,2058);
    eq(Setups.displayOf(onOut,List.of(in,out),-1),1);
    eq(Setups.displayOf(onIn,List.of(in,out),-1),0);
    Setup fixed=Setups.parse("Dual|0,0,3456,2234/-168,-2160,3840,2160|1:M:-:-168,-2100,3840,2100/0:M:-:0,66,3456,2058").get(0);
    eq(fixed.windows(),List.of(new Window(1,'M',null,onOut),new Window(0,'M',null,onIn)));
    eq(out.contains(Setups.opening(fixed.windows().get(0),fixed.displays())),true);
    eq(in.contains(Setups.opening(fixed.windows().get(1),fixed.displays())),true);
    eq(Setups.displayOf(new Rect(9000,9000,10,10),List.of(in,out),-1),-1);
    eq(Setups.displayOf(new Rect(100,-300,1000,1000),List.of(in,out),-1),0);
    // the monitors listed the other way round: the windows still go to the same ones
    eq(Setups.find(List.of(fixed),"Dual",List.of(out,in)).windows().get(0),new Window(0,'M',null,onOut));
    List<Setup> w=Setups.with(l,two); eq(w.size(),2); eq(w.get(0),two);
    List<Setup> many=new ArrayList<>(); for(int i=0;i<40;i++) many=Setups.with(many,new Setup("p"+i,List.of(mac),one.windows())); eq(many.size(),30); eq(many.get(0).profile(),"p39");
  }
}
