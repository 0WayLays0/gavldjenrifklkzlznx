package com.waylays.arcanes.rp;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The role-play settings of the server (config/serverconfig, sent to the players): how far each way of speaking carries. */
public final class RpConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue CHAT_IS_SPEECH;
    public static final ModConfigSpec.IntValue LOCAL_RANGE;
    public static final ModConfigSpec.IntValue SAY_RANGE, ACTION_RANGE, WHISPER_RANGE, SHOUT_RANGE, HIDE_PERMISSION, HORROR_PERMISSION, VOICE_PERMISSION;
    public static final ModConfigSpec.IntValue ME_RANGE, MAX_RANGE, WARP_PERMISSION, SETWARP_PERMISSION, INVSEE_PERMISSION, REPAIR_PERMISSION,
            BACK_PERMISSION, SCREEN_PERMISSION, MUSIC_PERMISSION, MUSIC_RATE, EC_PERMISSION, EC_OTHERS_PERMISSION, FLY_SPEED_PERMISSION;
    public static final ModConfigSpec.BooleanValue NAMEPLATES, BUBBLES;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        // The section's own comment: given before it is opened
        b.comment("The staff's commands and tools need an operator (/op, permission level 2); each ...Permission below can only raise",
                "that to 3 or 4 (a lower value is put back to 2). The role-play commands (/me, /roll, /try...) are for everyone.").push("roleplay");
        CHAT_IS_SPEECH = b.comment("Whether the plain chat is speech in character (heard around the one who speaks, under their character's name),",
                        "as before 1.16.4. Off (the usual): the plain chat is out of character (HRP), to everyone or, after /local, around the one",
                        "who writes; speech in character is /me or /crier.")
                .define("chatIsSpeech", false);
        LOCAL_RANGE = b.comment("How far /local (out of character, around the one who writes) carries (blocks)").defineInRange("localRange", 25, 2, 400);
        SAY_RANGE = b.comment("How far the plain chat carries when it is speech in character (blocks)").defineInRange("sayRange", 20, 2, 200);
        ACTION_RANGE = b.comment("How far /roll and /try are seen (blocks)").defineInRange("actionRange", 20, 2, 200);
        ME_RANGE = b.comment("How far /me is seen (blocks)").defineInRange("meRange", 25, 2, 200);
        MAX_RANGE = b.comment("The furthest a player may carry /me, /try, /roll, /chuchoter, /crier or /hrp by giving a range (blocks)")
                .defineInRange("maxRange", 200, 2, 10000);
        WHISPER_RANGE = b.comment("How far a whisper is heard (blocks)").defineInRange("whisperRange", 4, 1, 20);
        SHOUT_RANGE = b.comment("How far a shout carries (blocks)").defineInRange("shoutRange", 48, 10, 400);
        HIDE_PERMISSION = b.comment("The permission level needed for /arcanes voir").defineInRange("voirPermission", 2, 2, 4);
        NAMEPLATES = b.comment("Whether the character's name shows over their head").define("nameplates", true);
        BUBBLES = b.comment("Whether what is said and done also shows in a bubble over the head (off: in the chat only)").define("bubbles", false);
        HORROR_PERMISSION = b.comment("The permission level needed for /arcanes horreur (sounds, visions, fog, fear...)").defineInRange("horreurPermission", 2, 2, 4);
        WARP_PERMISSION = b.comment("The permission level needed for /arcanes warp and /arcanes warplist").defineInRange("warpPermission", 2, 2, 4);
        SETWARP_PERMISSION = b.comment("The permission level needed for /arcanes setwarp and /arcanes delwarp").defineInRange("setwarpPermission", 2, 2, 4);
        BACK_PERMISSION = b.comment("The permission level needed for /arcanes back").defineInRange("backPermission", 2, 2, 4);
        INVSEE_PERMISSION = b.comment("The permission level needed for /arcanes invsee").defineInRange("invseePermission", 2, 2, 4);
        REPAIR_PERMISSION = b.comment("The permission level needed for /arcanes repair").defineInRange("repairPermission", 2, 2, 4);
        EC_PERMISSION = b.comment("The permission level needed for /arcanes ec (one's own ender chest, anywhere); 0 lets every player use it")
                .defineInRange("ecPermission", 2, 0, 4);
        EC_OTHERS_PERMISSION = b.comment("The permission level needed for /arcanes ec <player> (another player's ender chest)")
                .defineInRange("ecOthersPermission", 2, 2, 4);
        FLY_SPEED_PERMISSION = b.comment("The permission level needed for /arcanes vitessefly (how fast one flies)").defineInRange("vitesseflyPermission", 2, 0, 4);
        VOICE_PERMISSION = b.comment("The permission level needed for /arcanes voix (with Simple Voice Chat: a changed voice)").defineInRange("voixPermission", 2, 2, 4);
        SCREEN_PERMISSION = b.comment("The permission level needed for /arcanes ecran (a colour filter over players' screens: black and white, sepia...)")
                .defineInRange("ecranPermission", 2, 2, 4);
        MUSIC_PERMISSION = b.comment("The permission level needed for the music player (key M): to open it, and to play music to the players around")
                .defineInRange("musiquePermission", 2, 2, 4);
        MUSIC_RATE = b.comment("How fast the music player's files go, at most (KiB a second): sent up by the one playing, and passed on by the",
                        "server to all the players around together. Each piece also waits for the one before to arrive, so that the music",
                        "never holds the game's own packets back; lower it if the server's connection is slow")
                .defineInRange("musiqueDebit", 2048, 64, 65536);
        b.pop();
        SPEC = b.build();
    }

    private RpConfig() {}

    public static int get(ModConfigSpec.IntValue v, int fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }

    public static boolean get(ModConfigSpec.BooleanValue v, boolean fallback) {
        try {
            return v.get();
        } catch (IllegalStateException e) {
            return fallback;
        }
    }
}
