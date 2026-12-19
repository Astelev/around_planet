package io.github.astelev.around_planet.space;

import java.util.Optional;

/** Actual inward motion during the recent observation interval, never a chord from an old epoch. */
public final class OrbitEntryContact {
  public static Optional<SpaceVector> find(SpaceTrajectory path,long now,Long observed,double radius){
    if(!(radius>0)||!Double.isFinite(radius))throw new IllegalArgumentException("Entry radius");
    var current=path.at(now);double tolerance=Math.max(1e-6,radius*1e-10);
    if(insideDescending(current,radius,tolerance))return Optional.of(onShell(current.position(),radius));
    // A cold load, chart transition or long observation gap does not describe a straight flight
    // from the original state. Only inspect at most one second on the CURRENT conic.
    long from=Math.max(now-20,observed==null?now-20:Math.min(now,observed));
    from=Math.max(from,Math.min(now,path.epochTick()));
    if(from>=now)return Optional.empty();
    var start=path.at(from);double duration=(now-from)/20.0;
    if(insideDescending(start,radius,tolerance))return Optional.of(onShell(start.position(),radius));
    var arc=EllipticArc.of(start,path.mu());
    if(arc!=null){
      if(arc.periapsis().length()>=radius-tolerance)return Optional.empty();
      double hit=arc.inwardCrossing(radius);
      if(!Double.isFinite(hit)||hit>duration+1e-9)return Optional.empty();
      return Optional.of(onShell(propagate(start,path.mu(),hit).position(),radius));
    }
    // Open/radial/free flight has at most one periapsis in this interval. Bracket it
    // when both endpoints are outside, so a fast complete passage is still detected.
    if(start.position().dot(start.velocity())>=0)return Optional.empty();
    double end=duration;
    if(current.position().length()>=radius-tolerance){
      if(current.position().dot(current.velocity())<=0)return Optional.empty();
      double lo=0,hi=duration;
      for(int i=0;i<48;i++){double mid=(lo+hi)/2;var s=propagate(start,path.mu(),mid);if(s.position().dot(s.velocity())<0)lo=mid;else hi=mid;}
      end=(lo+hi)/2;
      if(propagate(start,path.mu(),end).position().length()>=radius-tolerance)return Optional.empty();
    }
    if(start.position().length()<radius-tolerance)return Optional.empty();
    double lo=0,hi=end;
    for(int i=0;i<48;i++){double mid=(lo+hi)/2;if(propagate(start,path.mu(),mid).position().length()>radius)lo=mid;else hi=mid;}
    return Optional.of(onShell(propagate(start,path.mu(),(lo+hi)/2).position(),radius));
  }
  private static SpaceState propagate(SpaceState start,double mu,double seconds){return mu==0?new SpaceState(start.position().add(start.velocity().scale(seconds)),start.velocity()):KeplerMotion.at(start,mu,seconds);}
  private static boolean insideDescending(SpaceState s,double radius,double tolerance){return s.position().length()<radius-tolerance&&s.position().length()>0&&s.position().dot(s.velocity())<0;}
  private static SpaceVector onShell(SpaceVector p,double radius){return p.scale(radius/p.length());}
  private OrbitEntryContact(){}
}
