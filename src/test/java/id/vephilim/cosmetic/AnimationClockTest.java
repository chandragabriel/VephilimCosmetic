package id.vephilim.cosmetic;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
class AnimationClockTest {
    @Test void playbackControls(){
        var c=new AnimationClock();c.play();assertEquals(1,c.advance(1),.0001);
        c.pause();assertEquals(1,c.advance(1),.0001);
        c.resume();assertEquals(2,c.advance(1),.0001);
        c.stop();assertEquals(0,c.advance(1),.0001);
    }
    @Test void speedControl(){
        var c=new AnimationClock();c.speed(2);c.play();assertEquals(2,c.advance(1),.0001);
    }
    @Test void invalidInput(){
        var c=new AnimationClock();assertThrows(IllegalArgumentException.class,()->c.speed(0));
        assertThrows(IllegalArgumentException.class,()->c.advance(Double.NaN));
    }
}
