package id.vephilim.cosmetic;
public record Attachment(float x,float y,float z,float pitch,float yaw,float roll,float scale) {
    public Attachment {
        for(float v : new float[]{x,y,z,pitch,yaw,roll,scale})
            if(!Float.isFinite(v)) throw new IllegalArgumentException("Non-finite transform");
        if(scale <= 0 || scale > 8 || Math.abs(x)>4 || Math.abs(y)>4 || Math.abs(z)>4)
            throw new IllegalArgumentException("Transform outside bounds");
    }
    public static Attachment forSlot(CosmeticRegistry.Slot slot) {
        return switch(slot) {
            case HAT -> new Attachment(0,1.9f,0,0,0,0,1);
            case FACE -> new Attachment(0,1.62f,.22f,0,0,0,1);
            case BACKPACK,WINGS -> new Attachment(0,1.35f,-.25f,0,0,0,1);
            case HAND -> new Attachment(-.38f,1.05f,0,0,0,0,1);
            case BALLOON -> new Attachment(.65f,2.65f,-.35f,0,0,0,.65f);
            case PET -> new Attachment(.85f,.45f,-.75f,0,0,0,.55f);
            case SPRAY -> new Attachment(0,1,0,0,0,0,1);
            default -> throw new IllegalArgumentException("Unsupported display slot");
        };
    }
}
