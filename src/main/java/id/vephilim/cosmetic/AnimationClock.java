package id.vephilim.cosmetic;
public final class AnimationClock {
    public enum State { PLAYING, PAUSED, STOPPED }
    private State state=State.STOPPED;
    private double seconds, speed=1;
    public void play(){seconds=0;state=State.PLAYING;}
    public void pause(){if(state==State.PLAYING)state=State.PAUSED;}
    public void resume(){if(state==State.PAUSED)state=State.PLAYING;}
    public void stop(){seconds=0;state=State.STOPPED;}
    public void speed(double value){if(!Double.isFinite(value)||value<=0||value>4)throw new IllegalArgumentException("Invalid speed");speed=value;}
    public double advance(double delta){if(!Double.isFinite(delta)||delta<0)throw new IllegalArgumentException("Invalid delta");if(state==State.PLAYING)seconds+=delta*speed;return seconds;}
    public State state(){return state;}
    public double seconds(){return seconds;}
}
