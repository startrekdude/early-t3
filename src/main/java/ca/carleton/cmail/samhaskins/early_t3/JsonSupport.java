package ca.carleton.cmail.samhaskins.early_t3;

import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/* package-private */ final class JsonSupport {
    /// Gets a {@code YYYY-MM-DD}-formatted date from {@code json} at key {@code key}.
    static public LocalDate getDate(JSONObject json, String key) throws DateTimeParseException, JSONException {
        return LocalDate.parse(json.getString(key));
    }

    private JsonSupport() {} // static class
}
