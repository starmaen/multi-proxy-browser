package com.starmaen.multiproxy;

import android.content.Context;

import org.json.JSONArray;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

/** Stores the profiles in a small JSON file in the app files folder. */
public class ProfileStore {

    private static final String FILE_NAME = "profiles.json";
    private static final Charset UTF8 = Charset.forName("UTF-8");

    private ProfileStore() {
    }

    private static File file(Context context) {
        return new File(context.getFilesDir(), FILE_NAME);
    }

    public static synchronized List<Profile> load(Context context) {
        List<Profile> list = new ArrayList<>();
        File f = file(context);
        if (!f.exists()) {
            return list;
        }
        try (FileInputStream in = new FileInputStream(f)) {
            byte[] buf = new byte[(int) f.length()];
            int n = in.read(buf);
            if (n <= 0) {
                return list;
            }
            JSONArray arr = new JSONArray(new String(buf, 0, n, UTF8));
            for (int i = 0; i < arr.length(); i++) {
                list.add(Profile.fromJson(arr.getJSONObject(i)));
            }
        } catch (Exception e) {
            // A broken file gives an empty list, not a crash.
        }
        return list;
    }

    public static synchronized void save(Context context, List<Profile> list) {
        try {
            JSONArray arr = new JSONArray();
            for (Profile p : list) {
                arr.put(p.toJson());
            }
            try (FileOutputStream out = new FileOutputStream(file(context))) {
                out.write(arr.toString().getBytes(UTF8));
            }
        } catch (Exception e) {
            // Nothing to do: the list stays as it is.
        }
    }

    public static Profile find(Context context, long id) {
        for (Profile p : load(context)) {
            if (p.id == id) {
                return p;
            }
        }
        return null;
    }

    /** The first slot that no other profile uses, or -1 when all slots are used. */
    public static int freeSlot(List<Profile> list) {
        for (int slot = 0; slot < Slots.COUNT; slot++) {
            boolean used = false;
            for (Profile p : list) {
                if (p.slot == slot) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return slot;
            }
        }
        return -1;
    }
}
