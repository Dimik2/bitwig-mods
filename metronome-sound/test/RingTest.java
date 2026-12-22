package io.github.badwor7h.metronomesound;
public class RingTest { public static void main(String[] a) {
  double worst = 99, maxDb = -99; int weak = 0, n = 0;
  for (int f = 100; f <= 1500; f += 20) for (int ms : new int[]{20, 60, 150, 300, 500}) {
    Ring.Bands t = Ring.tune(f, ms); double[] l = Ring.levels(t); double r = l[0] / l[1]; n++;
    worst = Math.min(worst, r); if (r < 1.15) { weak++; if (ms==150) System.out.printf("weak f=%d r=%.2f d=%.2f b=%.2f f2=%.0f%n", f, r, l[0], l[1], t.hz2()); }
    maxDb = Math.max(maxDb, Math.max(t.db1(), t.db2()));
  }
  System.out.printf("n=%d weak=%d worst accent=%.2f max gain=%.1f dB%n", n, weak, worst, maxDb);
  for (int f : new int[]{100,220,440,660,880,1200,1500}) { Ring.Bands t=Ring.tune(f,150); double[] l=Ring.levels(t); System.out.printf("%d Hz: downbeat %.2f beat %.2f  second band %.0f Hz%n", f,l[0],l[1],t.hz2()); }
}}
