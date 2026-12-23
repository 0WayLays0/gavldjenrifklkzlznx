package com.waylays.arcanes.entity.eclipse;

/** When each thing happens as the Eclipse Frame is put on, in ticks since it was called; the same for what is heard and for what is seen. */
public final class EclipseTimes {
    /** The sun lights on the breast; the mask shuts; its line lights; it is whole; how long it takes to come off. */
    public static final int SUN = 4, SHUT = 74, EYES = 80, WHOLE = 86, OFF = 26;
    /** When pieces lock, from the boots to the helmet. */
    public static final int[] LOCKS = {23, 27, 32, 36, 42, 47, 50, 55, 58, 62, 65, 68, 72};

    private EclipseTimes() {}
}
