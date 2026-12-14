package com.starmaen.multiproxy;

import org.json.JSONException;
import org.json.JSONObject;

/** One browser profile: a name, a proxy and a slot. */
public class Profile {

    public long id;
    public String name = "";
    public String type = "direct"; // direct, http, https, socks5
    public String host = "";
    public int port = 0;
    public String username = "";
    public String password = "";
    public String homePage = "https://www.google.com";
    public int slot = 0;

    public boolean usesProxy() {
        return type != null && !"direct".equals(type);
    }

    public String proxyLabel() {
        if (!usesProxy()) {
            return "No proxy (direct connection)";
        }
        String user = (username == null || username.isEmpty()) ? "" : username + "@";
        return type.toUpperCase() + " " + user + host + ":" + port + " - window " + (slot + 1);
    }

    public JSONObject toJson() throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("name", name);
        o.put("type", type);
        o.put("host", host);
        o.put("port", port);
        o.put("username", username);
        o.put("password", password);
        o.put("homePage", homePage);
        o.put("slot", slot);
        return o;
    }

    public static Profile fromJson(JSONObject o) {
        Profile p = new Profile();
        p.id = o.optLong("id", 0);
        p.name = o.optString("name", "");
        p.type = o.optString("type", "direct");
        p.host = o.optString("host", "");
        p.port = o.optInt("port", 0);
        p.username = o.optString("username", "");
        p.password = o.optString("password", "");
        p.homePage = o.optString("homePage", "https://www.google.com");
        p.slot = o.optInt("slot", 0);
        return p;
    }
}
