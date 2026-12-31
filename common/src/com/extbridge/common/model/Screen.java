package com.extbridge.common.model;

/** Observed Android logical display. A name, flag or logical mode is not hardware proof. */
public final class Screen {
    public final int id, width, height, rotation, densityDpi, legacyType, state, flags;
    public final float refreshHz;
    public final boolean presentation, valid, owned, quarantined;
    public final String name, identity;
    public final long generation;

    public Screen(int id, String name, String identity, boolean valid, boolean presentation,
                  int legacyType, boolean owned, boolean quarantined, int width, int height,
                  int rotation, int densityDpi, float refreshHz, long generation) {
        this(id,name,identity,valid,presentation,legacyType,owned,quarantined,width,height,
                rotation,densityDpi,refreshHz,generation,0,0);
    }

    public Screen(int id, String name, String identity, boolean valid, boolean presentation,
                  int legacyType, boolean owned, boolean quarantined, int width, int height,
                  int rotation, int densityDpi, float refreshHz, long generation, int state, int flags) {
        this.id = id;
        this.state=state;this.flags=flags;
        this.name = name == null ? "" : name;
        this.identity = identity == null ? "" : identity;
        this.valid = valid;
        this.presentation = presentation;
        this.legacyType = legacyType;
        this.owned = owned;
        this.quarantined = quarantined;
        this.width = width;
        this.height = height;
        this.rotation = rotation;
        this.densityDpi = densityDpi;
        this.refreshHz = refreshHz;
        this.generation = generation;
    }

    public Screen withGeneration(long value) {
        return new Screen(id, name, identity, valid, presentation, legacyType, owned, quarantined,
                width, height, rotation, densityDpi, refreshHz, value,state,flags);
    }

    public boolean candidate() {
        return id > 0 && valid && !owned && !quarantined && (presentation || legacyType == 2);
    }

    /** Only the existing privileged path, not all Presentation displays. */
    public boolean legacyEligible() {
        return candidate() && legacyType == 2 && outputAvailable();
    }

    /** Android logical state: UNKNOWN (0) or ON (2); OFF/DOZE/suspend cannot route input. */
    public boolean outputAvailable(){return valid&&(state==0||state==2);}
    public boolean sameGeometry(Screen other) {
        return other != null && width == other.width && height == other.height
                && rotation == other.rotation && densityDpi == other.densityDpi;
    }

    public boolean sameInstance(Screen other) {
        return other != null && id == other.id && identity.equals(other.identity);
    }
}
