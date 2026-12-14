package com.starmaen.multiproxy;

/** Maps a profile slot to its activity, its process and its WebView data directory. */
public class Slots {

    public static final int COUNT = 8;

    private Slots() {
    }

    public static Class<?> activity(int slot) {
        switch (slot) {
            case 1:
                return Slot1Activity.class;
            case 2:
                return Slot2Activity.class;
            case 3:
                return Slot3Activity.class;
            case 4:
                return Slot4Activity.class;
            case 5:
                return Slot5Activity.class;
            case 6:
                return Slot6Activity.class;
            case 7:
                return Slot7Activity.class;
            default:
                return BrowserActivity.class;
        }
    }

    /** Returns the slot for a process name, or -1 for the main process. */
    public static int slotOfProcess(String processName) {
        if (processName == null) {
            return -1;
        }
        int i = processName.lastIndexOf(":s");
        if (i < 0) {
            return -1;
        }
        try {
            int slot = Integer.parseInt(processName.substring(i + 2));
            return (slot >= 0 && slot < COUNT) ? slot : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String dataSuffix(int slot) {
        return "mpb_slot_" + slot;
    }
}
