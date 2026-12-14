package com.starmaen.multiproxy;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.List;

/** Shows the profile list. Each profile opens in its own window and its own process. */
public class MainActivity extends AppCompatActivity {

    private static final String[] TYPES = {"direct", "http", "https", "socks5"};
    private static final String[] TYPE_LABELS = {"No proxy (direct)", "HTTP", "HTTPS", "SOCKS5"};

    private final List<Profile> profiles = new ArrayList<>();
    private Adapter adapter;
    private TextView empty;
    private ListView list;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        list = findViewById(R.id.list);
        empty = findViewById(R.id.empty);
        adapter = new Adapter(this, profiles);
        list.setAdapter(adapter);

        list.setOnItemClickListener((parent, view, position, id) -> open(profiles.get(position)));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            profileMenu(profiles.get(position));
            return true;
        });

        findViewById(R.id.add).setOnClickListener(v -> editProfile(null));
        reload();
    }

    @Override
    protected void onResume() {
        super.onResume();
        reload();
    }

    private void reload() {
        profiles.clear();
        profiles.addAll(ProfileStore.load(this));
        adapter.notifyDataSetChanged();
        boolean noProfiles = profiles.isEmpty();
        empty.setVisibility(noProfiles ? View.VISIBLE : View.GONE);
        list.setVisibility(noProfiles ? View.GONE : View.VISIBLE);
    }

    private void open(Profile profile) {
        Intent intent = new Intent(this, Slots.activity(profile.slot));
        intent.putExtra("profileId", profile.id);
        startActivity(intent);
    }

    private void profileMenu(Profile profile) {
        new AlertDialog.Builder(this)
                .setTitle(profile.name)
                .setItems(new String[]{"Open", "Edit", "Delete"}, (dialog, which) -> {
                    if (which == 0) {
                        open(profile);
                    } else if (which == 1) {
                        editProfile(profile);
                    } else {
                        confirmDelete(profile);
                    }
                })
                .show();
    }

    private void confirmDelete(Profile profile) {
        new AlertDialog.Builder(this)
                .setTitle("Delete " + profile.name + "?")
                .setMessage("The profile is removed from the list. Its window data stays on the phone "
                        + "until you clear the app data in the phone settings.")
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    List<Profile> kept = new ArrayList<>();
                    for (Profile p : ProfileStore.load(this)) {
                        if (p.id != profile.id) {
                            kept.add(p);
                        }
                    }
                    ProfileStore.save(this, kept);
                    reload();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void editProfile(Profile profile) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_profile, null);
        EditText name = view.findViewById(R.id.name);
        Spinner type = view.findViewById(R.id.type);
        EditText host = view.findViewById(R.id.host);
        EditText port = view.findViewById(R.id.port);
        EditText user = view.findViewById(R.id.user);
        EditText pass = view.findViewById(R.id.pass);
        EditText home = view.findViewById(R.id.home);

        ArrayAdapter<String> types =
                new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, TYPE_LABELS);
        types.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        type.setAdapter(types);

        if (profile != null) {
            name.setText(profile.name);
            host.setText(profile.host);
            port.setText(profile.port > 0 ? String.valueOf(profile.port) : "");
            user.setText(profile.username);
            pass.setText(profile.password);
            home.setText(profile.homePage);
            for (int i = 0; i < TYPES.length; i++) {
                if (TYPES[i].equals(profile.type)) {
                    type.setSelection(i);
                    break;
                }
            }
        }

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(profile == null ? "New profile" : "Edit profile")
                .setView(view)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(R.string.cancel, null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> {
                    String newName = name.getText().toString().trim();
                    String newType = TYPES[type.getSelectedItemPosition()];
                    String proxyHost = host.getText().toString().trim();
                    int proxyPort = parsePort(port.getText().toString().trim());

                    if (newName.isEmpty()) {
                        toast("Give the profile a name.");
                        return;
                    }
                    if (!"direct".equals(newType)
                            && (proxyHost.isEmpty() || proxyPort <= 0 || proxyPort > 65535)) {
                        toast("Enter the proxy host and a port from 1 to 65535.");
                        return;
                    }

                    List<Profile> all = ProfileStore.load(this);
                    Profile target = null;
                    if (profile != null) {
                        for (Profile p : all) {
                            if (p.id == profile.id) {
                                target = p;
                            }
                        }
                    }
                    if (target == null) {
                        int slot = ProfileStore.freeSlot(all);
                        if (slot < 0) {
                            toast("All " + Slots.COUNT + " windows are used. Delete a profile first.");
                            return;
                        }
                        target = new Profile();
                        target.id = System.currentTimeMillis();
                        target.slot = slot;
                        all.add(target);
                    }

                    target.name = newName;
                    target.type = newType;
                    target.host = proxyHost;
                    target.port = proxyPort;
                    target.username = user.getText().toString().trim();
                    target.password = pass.getText().toString();
                    String homePage = home.getText().toString().trim();
                    target.homePage = homePage.isEmpty() ? "https://www.google.com" : homePage;

                    ProfileStore.save(this, all);
                    dialog.dismiss();
                    reload();
                }));

        dialog.show();
    }

    private static int parsePort(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }

    private static class Adapter extends BaseAdapter {

        private final LayoutInflater inflater;
        private final List<Profile> data;

        Adapter(Context context, List<Profile> data) {
            this.inflater = LayoutInflater.from(context);
            this.data = data;
        }

        @Override
        public int getCount() {
            return data.size();
        }

        @Override
        public Object getItem(int position) {
            return data.get(position);
        }

        @Override
        public long getItemId(int position) {
            return data.get(position).id;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View view = convertView;
            if (view == null) {
                view = inflater.inflate(R.layout.item_profile, parent, false);
            }
            Profile profile = data.get(position);
            ((TextView) view.findViewById(R.id.row_name)).setText(profile.name);
            ((TextView) view.findViewById(R.id.row_proxy)).setText(profile.proxyLabel());
            return view;
        }
    }
}
