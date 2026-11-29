package io.github.astelev.around_planet.space;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class OrbitEntryContactTest {
  @Test void coldSafeEllipsesSurviveEveryPhaseAndStaleObservation(){
    for(double radius:new double[]{3000,20000,80000})for(double eccentricity:new double[]{0,.2,.65,.9}){
      double peri=radius+4000,mu=9.81*radius*radius;
      var initial=new SpaceState(new SpaceVector(peri,0,0),new SpaceVector(0,Math.sqrt(mu*(1+eccentricity)/peri),0));
      var path=new SpaceTrajectory("earth",0,initial,mu);double period=EllipticArc.of(initial,mu).period();
      for(int i=0;i<=96;i++){
        long now=Math.round(period*20*i/96);
        assertTrue(OrbitEntryContact.find(path,now,null,radius).isEmpty(),"Cold phase="+i+" e="+eccentricity);
        assertTrue(OrbitEntryContact.find(path,now,0L,radius).isEmpty(),"Stale phase="+i+" e="+eccentricity);
      }
    }
  }
  @Test void oldEpochChordCrossesPlanetButColdOrbitDoesNot(){
    double radius=20000,r=radius+8000,mu=9.81*radius*radius;
    var path=new SpaceTrajectory("earth",0,new SpaceState(new SpaceVector(r,0,0),new SpaceVector(0,Math.sqrt(mu/r),0)),mu);
    long half=Math.round(EllipticArc.of(path.initial(),mu).period()*10);
    assertTrue(new PlanetGeometry(Math.PI*radius,Math.PI*radius).inwardCrossing(path.initial().position(),path.at(half).position(),0).isPresent());
    assertTrue(OrbitEntryContact.find(path,half,null,radius).isEmpty());
  }
  @Test void nearGrazingCircularOrbitDoesNotIntersectByItsChord(){
    double radius=20000,r=radius+.001,mu=9.81*radius*radius;
    var path=new SpaceTrajectory("earth",0,new SpaceState(new SpaceVector(r,0,0),new SpaceVector(0,Math.sqrt(mu/r),0)),mu);
    assertTrue(new PlanetGeometry(Math.PI*radius,Math.PI*radius).inwardCrossing(path.at(0).position(),path.at(20).position(),0).isPresent());
    assertTrue(OrbitEntryContact.find(path,20,0L,radius).isEmpty());
  }
  @Test void realConicPassIsDetectedEvenWithBothEndpointsOutside(){
    for(double eccentricity:new double[]{.3,1.5}){
    double radius=1000,peri=radius-.001,mu=9.81*radius*radius;
    var atPeri=new SpaceState(new SpaceVector(peri,0,0),new SpaceVector(0,Math.sqrt(mu*(1+eccentricity)/peri),0));
    var path=new SpaceTrajectory("earth",0,KeplerMotion.at(atPeri,mu,-.5),mu);
    assertTrue(path.at(0).position().length()>radius&&path.at(20).position().length()>radius);
    var hit=OrbitEntryContact.find(path,20,0L,radius).orElseThrow();
    assertEquals(radius,hit.length(),1e-7);assertTrue(hit.y()<0,"Contact must be on inward leg");
    }
  }
  @Test void fastFreePassHitsButTangentAndOutboundDoNot(){
    var hit=new SpaceTrajectory("free",0,new SpaceState(new SpaceVector(-2000,500,0),new SpaceVector(4000,0,0)),0);
    var contact=OrbitEntryContact.find(hit,20,0L,1000).orElseThrow();assertEquals(-Math.sqrt(750000),contact.x(),1e-6);
    var tangent=new SpaceTrajectory("free",0,new SpaceState(new SpaceVector(-2000,1000,0),new SpaceVector(4000,0,0)),0);
    assertTrue(OrbitEntryContact.find(tangent,20,0L,1000).isEmpty());
    var escape=new SpaceTrajectory("free",0,new SpaceState(new SpaceVector(2000,0,0),new SpaceVector(4000,0,0)),0);
    assertTrue(OrbitEntryContact.find(escape,20,0L,1000).isEmpty());
  }
  @Test void firstLoadedDescendingObjectStillImpactsButAscendingLaunchSurvives(){
    var inward=new SpaceTrajectory("earth",100,new SpaceState(new SpaceVector(900,0,0),new SpaceVector(-30,0,0)),0);
    assertTrue(OrbitEntryContact.find(inward,100,null,1000).isPresent());
    var outward=new SpaceTrajectory("earth",100,new SpaceState(new SpaceVector(900,0,0),new SpaceVector(30,0,0)),0);
    assertTrue(OrbitEntryContact.find(outward,100,null,1000).isEmpty());
  }
}
